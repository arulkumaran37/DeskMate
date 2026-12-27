package com.deskmate.security;

import com.deskmate.entity.Role;
import com.deskmate.entity.User;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.Collection;
import java.util.List;

public record AuthenticatedUser(
    Long userId,
    Long companyId,
    String companyName,
    String widgetKey,
    String name,
    String email,
    Role role
) {
    public static AuthenticatedUser from(User user) {
        return new AuthenticatedUser(
            user.getId(),
            user.getCompany().getId(),
            user.getCompany().getName(),
            user.getCompany().getWidgetKey(),
            user.getName(),
            user.getEmail(),
            user.getRole()
        );
    }

    public Collection<? extends GrantedAuthority> authorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }
}
