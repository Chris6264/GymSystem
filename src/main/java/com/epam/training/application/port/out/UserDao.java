package com.epam.training.application.port.out;

import com.epam.training.domain.model.UserCredentials;
import java.util.Optional;

public interface UserDao {
    boolean existsByUsername(String username);

    Optional<UserCredentials> selectByUsername(String username);

    void updatePassword(Long userId, String encodedPassword);
}
