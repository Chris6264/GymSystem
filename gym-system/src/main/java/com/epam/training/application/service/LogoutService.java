package com.epam.training.application.service;

import com.epam.training.application.exception.AuthenticationException;
import com.epam.training.application.port.in.LogoutUseCase;
import com.epam.training.application.port.out.RevokedTokenDao;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class LogoutService implements LogoutUseCase {

    private final RevokedTokenDao revokedTokenDao;

    @Override
    public void logout(String tokenId, Instant expiresAt) {
        if (tokenId == null || tokenId.isBlank() || expiresAt == null) throw new AuthenticationException("Invalid credentials");

        revokedTokenDao.revoke(tokenId,expiresAt);

        log.debug("Access token revoked successfully");
    }
}
