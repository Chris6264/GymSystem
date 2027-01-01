package com.epam.training.application.port.out;

import com.epam.training.application.dto.UserCredentials;
import java.util.Optional;

public interface UserDao {

    boolean existsByUsername(String username);

    Optional<UserCredentials> selectByUsername(String username);

    boolean updatePasswordIfCurrent(Long userId, long tokenVersion, String currentEncodedPassword, String newEncodedPassword);

    boolean updateActiveStatus(Long userId, boolean active);

    boolean reactivateIfCurrent(Long userId, long tokenVersion);
}