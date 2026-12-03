package com.velora.task;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public final class TaskDtos {

    private TaskDtos() {}

    public record CreateTaskRequest(@NotBlank @Size(max = 200) String title) {}

    public record UpdateTaskRequest(@NotBlank @Size(max = 200) String title, @NotNull TaskStatus status) {}

    public record TaskResponse(String id, String projectId, String title, TaskStatus status, Instant createdAt) {
        public static TaskResponse from(Task t) {
            return new TaskResponse(t.getId(), t.getProjectId(), t.getTitle(), t.getStatus(), t.getCreatedAt());
        }
    }
}
