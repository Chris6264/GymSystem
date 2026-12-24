package com.epam.training.infrastructure.security;

import com.epam.training.application.security.AuthenticationResult;
import com.epam.training.application.port.in.LoginAttemptUseCase;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import java.util.Objects;

public class BruteForceAuthenticationManager implements AuthenticationManager {

    private final AuthenticationManager delegate;
    private final LoginAttemptUseCase loginAttemptUseCase;
    private final TransactionTemplate transaction;

    public BruteForceAuthenticationManager(AuthenticationManager delegate, LoginAttemptUseCase loginAttemptUseCase, PlatformTransactionManager transactionManager) {
        this.delegate = delegate;
        this.loginAttemptUseCase = loginAttemptUseCase;

        this.transaction = new TransactionTemplate(transactionManager);
        this.transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @Override
    public Authentication authenticate(Authentication authentication) {
        AuthenticationResult result = Objects.requireNonNull(transaction.execute(status -> {
            var userId = loginAttemptUseCase.lockUserByUsername(authentication.getName());

            if (userId.isEmpty()) {
                status.setRollbackOnly();

                return authenticateUnknownUser(authentication);
            }

            return authenticateKnownUser(authentication, userId.orElseThrow());
        }));

        if (result.failure() != null) throw result.failure();

        return result.authentication();
    }

    private AuthenticationResult authenticateKnownUser(Authentication authentication, Long userId) {
        if (loginAttemptUseCase.isLocked(userId))
            return new AuthenticationResult(null, new LockedException("Account temporarily locked"));

        Authentication authenticated;

        try {
            authenticated = delegate.authenticate(authentication);
        } catch (BadCredentialsException exception) {
            loginAttemptUseCase.recordFailure(userId);

            return new AuthenticationResult(null, exception);
        }

        loginAttemptUseCase.recordSuccess(userId);

        return new AuthenticationResult(authenticated, null);
    }

    private AuthenticationResult authenticateUnknownUser(Authentication authentication) {
        try {
            delegate.authenticate(authentication);
        } catch (BadCredentialsException exception) {
            return new AuthenticationResult(null, exception);
        }

        return new AuthenticationResult(null, new BadCredentialsException("Invalid credentials"));
    }
}