package com.epam.training.application.security;

import com.epam.training.application.port.out.UserDao;
import com.epam.training.application.dto.UserCredentials;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@Transactional
public class UserStatusService {

    private final UserDao userDao;

    public UserStatusService(UserDao userDao) {
        this.userDao = userDao;
    }

    public void changeStatus(String username, boolean active){
        UserCredentials user = userDao.selectByUsername(username).orElseThrow(() -> new IllegalArgumentException("User not found"));

        boolean updated = userDao.updateActiveStatus(user.userId(),active);

        if (!updated) throw new IllegalStateException(active ? "Profile is already active or unavailable" : "Profile is already inactive or unavailable");

        log.debug("User status change processed. User ID: {}, active: {}", user.userId(), active);
    }
}
