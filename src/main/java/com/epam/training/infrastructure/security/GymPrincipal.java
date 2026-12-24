package com.epam.training.infrastructure.security;

import com.epam.training.application.dto.AuthenticatedUser;
import lombok.Getter;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import java.io.Serial;
import java.util.List;

@Getter
public final class GymPrincipal extends User {

    @Serial
    private static final long serialVersionUID = 1L;

    private final AuthenticatedUser authenticatedUser;

    public GymPrincipal(AuthenticatedUser authenticatedUser, String password, boolean enabled) {
        super(authenticatedUser.username(), password, enabled, true, true, true, List.of(new SimpleGrantedAuthority("ROLE_" + authenticatedUser.role().name())));

        this.authenticatedUser = authenticatedUser;
    }
}