package com.velora.project;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProjectRepository extends JpaRepository<Project, String> {

    Optional<Project> findByIdAndTenantId(String id, String tenantId);

    List<Project> findAllByTenantIdOrderByCreatedAtDesc(String tenantId);

    /** Projects a client was added to (still restricted to their tenant). */
    @Query("""
            select p from Project p
            where p.tenantId = :tenantId
              and p.id in (select m.projectId from ProjectMember m where m.tenantId = :tenantId and m.userId = :userId)
            order by p.createdAt desc
            """)
    List<Project> findForMember(@Param("tenantId") String tenantId, @Param("userId") String userId);
}
