package com.saas.aiagent.orchestrator.infrastructure.persistence.repository;

import com.saas.aiagent.orchestrator.infrastructure.persistence.entity.MessageEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MessageJpaRepository extends JpaRepository<MessageEntity, UUID> {
}
