package com.epam.training.application.port.out;

import com.epam.training.application.dto.UserCredentials;
import java.util.Optional;

public interface UserDao {
    boolean existsByUsername(String username);

    boolean existsByUsernameAndUserIdNot(String username, Long userId);

    Optional<UserCredentials> selectByUsername(String username);

    void updatePassword(Long userId, String encodedPassword);


    boolean updateActiveStatus(Long userId, boolean active);
}
