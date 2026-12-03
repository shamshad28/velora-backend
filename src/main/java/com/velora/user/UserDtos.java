package com.velora.user;

import java.time.Instant;

public final class UserDtos {

    private UserDtos() {}

    public record UserResponse(String id, String name, String email, Role role, Instant createdAt) {
        public static UserResponse from(User u) {
            return new UserResponse(u.getId(), u.getName(), u.getEmail(), u.getRole(), u.getCreatedAt());
        }
    }
}
