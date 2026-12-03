package com.velora.task;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TaskRepository extends JpaRepository<Task, String> {

    List<Task> findAllByProjectIdAndTenantIdOrderByCreatedAtAsc(String projectId, String tenantId);

    Optional<Task> findByIdAndProjectIdAndTenantId(String id, String projectId, String tenantId);
}
