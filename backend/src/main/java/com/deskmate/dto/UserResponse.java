package com.deskmate.dto;

import com.deskmate.entity.Role;
import com.deskmate.entity.User;
import com.deskmate.security.AuthenticatedUser;

public record UserResponse(
    Long id,
    Long companyId,
    String companyName,
    String widgetKey,
    String name,
    String email,
    Role role
) {
    public static UserResponse from(User user) {
        return new UserResponse(
            user.getId(),
            user.getCompany().getId(),
            user.getCompany().getName(),
            user.getCompany().getWidgetKey(),
            user.getName(),
            user.getEmail(),
            user.getRole()
        );
    }

    public static UserResponse from(AuthenticatedUser user) {
        return new UserResponse(
            user.userId(),
            user.companyId(),
            user.companyName(),
            user.widgetKey(),
            user.name(),
            user.email(),
            user.role()
        );
    }
}
