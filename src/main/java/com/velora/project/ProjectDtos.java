package com.velora.project;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public final class ProjectDtos {

    private ProjectDtos() {}

    public record ProjectRequest(@NotBlank @Size(max = 200) String title, @Size(max = 5000) String description) {}

    public record ProjectResponse(String id, String title, String description, Instant createdAt) {
        public static ProjectResponse from(Project p) {
            return new ProjectResponse(p.getId(), p.getTitle(), p.getDescription(), p.getCreatedAt());
        }
    }

    public record MemberResponse(String userId, String name, String email) {}
}
