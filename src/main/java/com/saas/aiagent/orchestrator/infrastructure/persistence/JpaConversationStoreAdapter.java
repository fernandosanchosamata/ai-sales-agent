package com.saas.aiagent.orchestrator.infrastructure.persistence;

import com.saas.aiagent.orchestrator.domain.ConversationState;
import com.saas.aiagent.orchestrator.domain.ConversationStorePort;
import com.saas.aiagent.orchestrator.infrastructure.persistence.entity.ConversationEntity;
import com.saas.aiagent.orchestrator.infrastructure.persistence.repository.ConversationJpaRepository;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class JpaConversationStoreAdapter implements ConversationStorePort {

    private final ConversationJpaRepository conversationJpaRepository;

    public JpaConversationStoreAdapter(ConversationJpaRepository conversationJpaRepository) {
        this.conversationJpaRepository = conversationJpaRepository;
    }

    @Override
    public UUID getOrCreateConversation(UUID tenantId, String whatsappUserId) {
        return conversationJpaRepository
                .findTopByTenantIdAndWhatsappUserIdOrderByCreatedAtDesc(tenantId, whatsappUserId)
                .map(ConversationEntity::getId)
                .orElseGet(() -> createConversation(tenantId, whatsappUserId));
    }

    @Override
    public void updateConversation(UUID conversationId, ConversationState state, Instant lastMessageAt) {
        ConversationEntity conversation = conversationJpaRepository.findById(conversationId)
                .orElseThrow(() -> new IllegalStateException("Conversation not found: " + conversationId));

        conversation.setState(state.name());
        conversation.setLastMessageAt(toOffset(lastMessageAt));
        conversation.setUpdatedAt(toOffset(Instant.now()));
        conversationJpaRepository.save(conversation);
    }

    private UUID createConversation(UUID tenantId, String whatsappUserId) {
        Instant now = Instant.now();
        ConversationEntity entity = new ConversationEntity();
        entity.setId(UUID.randomUUID());
        entity.setTenantId(tenantId);
        entity.setWhatsappUserId(whatsappUserId);
        entity.setState(ConversationState.MENU.name());
        entity.setLastMessageAt(toOffset(now));
        entity.setCreatedAt(toOffset(now));
        entity.setUpdatedAt(toOffset(now));
        conversationJpaRepository.save(entity);
        return entity.getId();
    }

    private static OffsetDateTime toOffset(Instant instant) {
        return instant.atOffset(ZoneOffset.UTC);
    }
}
