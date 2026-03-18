package com.saas.aiagent.shared.redis;

public interface IdempotencyService {

    boolean markAsProcessed(String tenantId, String waMessageId);
}
