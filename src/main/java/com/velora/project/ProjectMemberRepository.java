package com.velora.project;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjectMemberRepository extends JpaRepository<ProjectMember, String> {

    boolean existsByProjectIdAndUserIdAndTenantId(String projectId, String userId, String tenantId);

    List<ProjectMember> findAllByProjectIdAndTenantId(String projectId, String tenantId);

    long deleteByProjectIdAndUserIdAndTenantId(String projectId, String userId, String tenantId);
}
