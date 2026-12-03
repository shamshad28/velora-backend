package com.velora.comment;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CommentRepository extends JpaRepository<Comment, String> {

    List<Comment> findAllByProjectIdAndTenantIdOrderByCreatedAtAsc(String projectId, String tenantId);

    Optional<Comment> findByIdAndProjectIdAndTenantId(String id, String projectId, String tenantId);
}
