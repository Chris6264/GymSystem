package com.epam.training.application.port.out;

import com.epam.training.domain.model.LoginAttempt;
import java.util.Optional;

public interface LoginAttemptDao {
    Optional<Long> lockUserByUsername(String username);

    Optional<LoginAttempt> findByUserId(Long userId);

    void save(LoginAttempt loginAttempt);

    void deleteByUserId(Long userId);
}