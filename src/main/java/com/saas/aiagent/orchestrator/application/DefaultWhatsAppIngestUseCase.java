package com.saas.aiagent.orchestrator.application;

import com.saas.aiagent.orchestrator.domain.ConversationState;
import com.saas.aiagent.orchestrator.domain.ConversationStorePort;
import com.saas.aiagent.orchestrator.domain.MessageStorePort;
import com.saas.aiagent.orchestrator.domain.RouteResult;
import com.saas.aiagent.whatsappgateway.domain.WhatsAppSendPort;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.UUID;
import com.saas.aiagent.whatsappgateway.application.WhatsAppIngestUseCase;
import org.springframework.stereotype.Service;

@Service
public class DefaultWhatsAppIngestUseCase implements WhatsAppIngestUseCase {

    private final MessageRouterService messageRouterService;
    private final WhatsAppSendPort whatsAppSendPort;
    private final ConversationStorePort conversationStorePort;
    private final MessageStorePort messageStorePort;

    public DefaultWhatsAppIngestUseCase(
            MessageRouterService messageRouterService,
            WhatsAppSendPort whatsAppSendPort,
            ConversationStorePort conversationStorePort,
            MessageStorePort messageStorePort
    ) {
        this.messageRouterService = messageRouterService;
        this.whatsAppSendPort = whatsAppSendPort;
        this.conversationStorePort = conversationStorePort;
        this.messageStorePort = messageStorePort;
    }

    @Override
    public void handleIncoming(
            String tenantId,
            String phoneNumberId,
            String from,
            String waMessageId,
            String messageText,
            String timestamp
    ) {
        UUID tenantUuid = parseTenantId(tenantId);
        Instant incomingCreatedAt = parseTimestamp(timestamp);

        messageStorePort.saveIncoming(
                tenantUuid,
                waMessageId,
                messageText,
                incomingCreatedAt
        );

        UUID conversationId = conversationStorePort.getOrCreateConversation(tenantUuid, from);

        RouteResult routeResult = messageRouterService.route(messageText);
        String externalMessageId = whatsAppSendPort.sendText(phoneNumberId, from, routeResult.text());

        Instant now = Instant.now();
        messageStorePort.saveOutgoing(
                tenantUuid,
                conversationId,
                externalMessageId,
                routeResult.text(),
                now
        );

        conversationStorePort.updateConversation(
                conversationId,
                routeResult.nextState(),
                now
        );
    }

    private static UUID parseTenantId(String tenantId) {
        try {
            return UUID.fromString(tenantId);
        } catch (IllegalArgumentException ex) {
            throw new IllegalStateException("tenantId must be a valid UUID: " + tenantId, ex);
        }
    }

    private static Instant parseTimestamp(String timestamp) {
        if (timestamp == null || timestamp.isBlank()) {
            return Instant.now();
        }

        try {
            return Instant.ofEpochSecond(Long.parseLong(timestamp));
        } catch (NumberFormatException ignored) {
            // Fallback to ISO-8601 for non-epoch payloads.
        }

        try {
            return Instant.parse(timestamp);
        } catch (DateTimeParseException ex) {
            return Instant.now();
        }
    }
}
