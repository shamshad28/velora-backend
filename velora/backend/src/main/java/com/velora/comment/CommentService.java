package com.velora.comment;

import com.velora.auth.AuthUser;
import com.velora.auth.CurrentUser;
import com.velora.comment.CommentDtos.CommentResponse;
import com.velora.comment.CommentDtos.CreateCommentRequest;
import com.velora.common.ApiException;
import com.velora.project.ProjectAccess;
import com.velora.user.User;
import com.velora.user.UserRepository;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CommentService {

    private final CommentRepository comments;
    private final UserRepository users;
    private final ProjectAccess access;

    @Transactional
    public CommentResponse create(String projectId, CreateCommentRequest req) {
        access.require(projectId);
        AuthUser me = CurrentUser.get();
        Comment c = new Comment();
        c.setTenantId(me.tenantId());
        c.setProjectId(projectId);
        c.setAuthorId(me.userId());
        c.setBody(req.body().trim());
        comments.save(c);
        String name = users.findByIdAndTenantId(me.userId(), me.tenantId()).map(User::getName).orElse("Unknown");
        return toResponse(c, name);
    }

    @Transactional(readOnly = true)
    public List<CommentResponse> list(String projectId) {
        access.require(projectId);
        String tenantId = CurrentUser.tenantId();
        List<Comment> rows = comments.findAllByProjectIdAndTenantIdOrderByCreatedAtAsc(projectId, tenantId);
        Map<String, String> names = users
                .findAllByIdInAndTenantId(rows.stream().map(Comment::getAuthorId).distinct().toList(), tenantId)
                .stream().collect(Collectors.toMap(User::getId, User::getName));
        return rows.stream().map(c -> toResponse(c, names.getOrDefault(c.getAuthorId(), "Unknown"))).toList();
    }

    /** Admin can delete any comment in their tenant; others only their own. */
    @Transactional
    public void delete(String projectId, String commentId) {
        access.require(projectId);
        Comment c = comments.findByIdAndProjectIdAndTenantId(commentId, projectId, CurrentUser.tenantId())
                .orElseThrow(() -> ApiException.notFound("Comment"));
        if (!CurrentUser.isAdmin() && !c.getAuthorId().equals(CurrentUser.get().userId())) {
            throw ApiException.forbidden("You can only delete your own comments");
        }
        comments.delete(c);
    }

    private static CommentResponse toResponse(Comment c, String authorName) {
        return new CommentResponse(c.getId(), c.getAuthorId(), authorName, c.getBody(), c.getCreatedAt());
    }
}
