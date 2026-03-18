package com.saas.aiagent.orchestrator.infrastructure.persistence;

import com.saas.aiagent.orchestrator.domain.MessageStorePort;
import com.saas.aiagent.orchestrator.infrastructure.persistence.entity.MessageEntity;
import com.saas.aiagent.orchestrator.infrastructure.persistence.repository.MessageJpaRepository;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class JpaMessageStoreAdapter implements MessageStorePort {

    private static final String CHANNEL_WHATSAPP = "WHATSAPP";
    private static final String DIRECTION_IN = "IN";
    private static final String DIRECTION_OUT = "OUT";

    private final MessageJpaRepository messageJpaRepository;

    public JpaMessageStoreAdapter(MessageJpaRepository messageJpaRepository) {
        this.messageJpaRepository = messageJpaRepository;
    }

    @Override
    public void saveIncoming(UUID tenantId, String externalId, String body, Instant createdAt) {
        MessageEntity entity = baseEntity(tenantId, externalId, body, createdAt);
        entity.setDirection(DIRECTION_IN);
        entity.setConversationId(null);
        messageJpaRepository.save(entity);
    }

    @Override
    public void saveOutgoing(UUID tenantId, UUID conversationId, String externalId, String body, Instant createdAt) {
        MessageEntity entity = baseEntity(tenantId, externalId, body, createdAt);
        entity.setDirection(DIRECTION_OUT);
        entity.setConversationId(conversationId);
        messageJpaRepository.save(entity);
    }

    private MessageEntity baseEntity(UUID tenantId, String externalId, String body, Instant createdAt) {
        MessageEntity entity = new MessageEntity();
        entity.setId(UUID.randomUUID());
        entity.setTenantId(tenantId);
        entity.setChannel(CHANNEL_WHATSAPP);
        entity.setExternalId(externalId);
        entity.setBody(body);
        entity.setCreatedAt(toOffset(createdAt));
        return entity;
    }

    private static OffsetDateTime toOffset(Instant instant) {
        return instant.atOffset(ZoneOffset.UTC);
    }
}
