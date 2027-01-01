package com.epam.training.infrastructure.security;

import com.epam.training.application.dto.AuthenticatedUser;
import com.epam.training.application.dto.UserCredentials;
import com.epam.training.application.port.out.TraineeDao;
import com.epam.training.application.port.out.TrainerDao;
import com.epam.training.application.port.out.UserDao;
import com.epam.training.domain.model.UserRole;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GymUserDetailsService implements UserDetailsService {

    private final UserDao userDao;
    private final TrainerDao trainerDao;
    private final TraineeDao traineeDao;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        return loadUser(username, false);
    }

    public UserDetails loadUserForStatusChange(String username) {
        return loadUser(username, true);
    }

    private UserDetails loadUser(String username, boolean allowInactive) {
        UserCredentials user = userDao.selectByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));

        UserRole role = resolveRole(user.userName());

        AuthenticatedUser authenticatedUser = new AuthenticatedUser(
                user.userId(),
                user.userName(),
                role,
                user.active(),
                user.tokenVersion()
        );

        return new GymPrincipal(authenticatedUser, user.password(), allowInactive || user.active());
    }

    private UserRole resolveRole(String username) {
        boolean trainer = trainerDao.existsByUsername(username);
        boolean trainee = traineeDao.existsByUsername(username);

        if (trainer && !trainee) return UserRole.TRAINER;
        if (trainee && !trainer) return UserRole.TRAINEE;

        throw new IllegalStateException("User must have exactly one role");
    }
}