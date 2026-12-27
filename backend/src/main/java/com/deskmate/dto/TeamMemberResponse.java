package com.deskmate.dto;

import com.deskmate.entity.Role;
import com.deskmate.entity.User;

import java.time.Instant;

public record TeamMemberResponse(
    Long id,
    String name,
    String email,
    Role role,
    Instant createdAt
) {
    public static TeamMemberResponse from(User user) {
        return new TeamMemberResponse(
            user.getId(),
            user.getName(),
            user.getEmail(),
            user.getRole(),
            user.getCreatedAt()
        );
    }
}
