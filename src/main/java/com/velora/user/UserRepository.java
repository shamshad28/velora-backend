package com.velora.user;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, String> {

    Optional<User> findByTenantIdAndEmail(String tenantId, String email);

    Optional<User> findByIdAndTenantId(String id, String tenantId);

    List<User> findAllByTenantIdOrderByCreatedAtAsc(String tenantId);

    List<User> findAllByIdInAndTenantId(Collection<String> ids, String tenantId);
}
