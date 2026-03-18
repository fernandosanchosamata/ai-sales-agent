package com.saas.aiagent.whatsappgateway.application;

public interface WhatsAppIngestUseCase {

    void handleIncoming(
            String tenantId,
            String phoneNumberId,
            String from,
            String waMessageId,
            String messageText,
            String timestamp
    );
}
