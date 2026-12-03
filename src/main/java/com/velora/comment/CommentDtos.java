package com.velora.comment;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public final class CommentDtos {

    private CommentDtos() {}

    public record CreateCommentRequest(@NotBlank @Size(max = 5000) String body) {}

    public record CommentResponse(String id, String authorId, String authorName, String body, Instant createdAt) {}
}
