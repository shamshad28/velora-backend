package com.velora.invitation;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InvitationRepository extends JpaRepository<Invitation, String> {

    Optional<Invitation> findByToken(String token);

    List<Invitation> findAllByProjectIdAndTenantIdOrderByCreatedAtDesc(String projectId, String tenantId);
}
