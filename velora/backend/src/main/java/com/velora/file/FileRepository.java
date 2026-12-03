package com.velora.file;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FileRepository extends JpaRepository<FileRecord, String> {

    List<FileRecord> findAllByProjectIdAndTenantIdOrderByCreatedAtDesc(String projectId, String tenantId);

    Optional<FileRecord> findByIdAndProjectIdAndTenantId(String id, String projectId, String tenantId);
}
