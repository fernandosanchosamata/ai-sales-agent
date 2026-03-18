package com.saas.aiagent.orchestrator.infrastructure.persistence.repository;

import com.saas.aiagent.orchestrator.infrastructure.persistence.entity.ConversationEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConversationJpaRepository extends JpaRepository<ConversationEntity, UUID> {

    Optional<ConversationEntity> findTopByTenantIdAndWhatsappUserIdOrderByCreatedAtDesc(UUID tenantId, String whatsappUserId);
}
