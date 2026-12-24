package com.epam.training.infrastructure.security;

import com.epam.training.application.dto.AuthenticatedUser;
import com.epam.training.application.port.in.LoginAttemptUseCase;
import com.epam.training.application.port.out.RevokedTokenDao;
import lombok.RequiredArgsConstructor;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GymJwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private final GymUserDetailsService userDetailsService;
    private final LoginAttemptUseCase loginAttemptUseCase;
    private final RevokedTokenDao revokedTokenDao;

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        String tokenId = jwt.getId();

        if (tokenId == null || tokenId.isBlank() || revokedTokenDao.existsByTokenId(tokenId)) throw new InvalidBearerTokenException("Invalid credentials");

        String username = jwt.getClaimAsString("username");

        if (username == null || username.isBlank()) throw new InvalidBearerTokenException("Invalid credentials");

        GymPrincipal principal;

        try {
            principal = (GymPrincipal) userDetailsService.loadUserByUsername(username);
        } catch (UsernameNotFoundException exception) {
            throw new InvalidBearerTokenException("Invalid credentials");
        }

        AuthenticatedUser user = principal.getAuthenticatedUser();

        if (!user.active())
            throw new InvalidBearerTokenException("Invalid credentials");

        if (!user.userId().toString().equals(jwt.getSubject()))
            throw new InvalidBearerTokenException("Invalid credentials");

        if (!user.role().name().equals(jwt.getClaimAsString("role")))
            throw new InvalidBearerTokenException("Invalid credentials");

        Object version = jwt.getClaims().get("ver");

        if (!(version instanceof Integer || version instanceof Long)
                || ((Number) version).longValue() != user.tokenVersion())
            throw new InvalidBearerTokenException("Invalid credentials");

        if (loginAttemptUseCase.isLocked(user.userId()))
            throw new InvalidBearerTokenException("Invalid credentials");

        principal.eraseCredentials();

        return new JwtAuthenticationToken(jwt, principal, principal.getAuthorities());
    }
}