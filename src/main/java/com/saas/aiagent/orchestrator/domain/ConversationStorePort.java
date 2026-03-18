package com.saas.aiagent.orchestrator.domain;

import java.time.Instant;
import java.util.UUID;

public interface ConversationStorePort {

    UUID getOrCreateConversation(UUID tenantId, String whatsappUserId);

    void updateConversation(UUID conversationId, ConversationState state, Instant lastMessageAt);
}
