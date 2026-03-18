package com.saas.aiagent.orchestrator.domain;

import java.time.Instant;
import java.util.UUID;

public interface MessageStorePort {

    void saveIncoming(UUID tenantId, String externalId, String body, Instant createdAt);

    void saveOutgoing(UUID tenantId, UUID conversationId, String externalId, String body, Instant createdAt);
}
