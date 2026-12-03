package com.velora.project;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjectMemberRepository extends JpaRepository<ProjectMember, String> {

    boolean existsByProjectIdAndUserId(String projectId, String userId);

    List<ProjectMember> findAllByProjectIdAndTenantId(String projectId, String tenantId);

    long deleteByProjectIdAndUserIdAndTenantId(String projectId, String userId, String tenantId);
}
