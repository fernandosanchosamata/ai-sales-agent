package com.saas.aiagent.orchestrator.infrastructure.persistence.repository;

import com.saas.aiagent.orchestrator.infrastructure.persistence.entity.TenantEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TenantJpaRepository extends JpaRepository<TenantEntity, UUID> {
}
