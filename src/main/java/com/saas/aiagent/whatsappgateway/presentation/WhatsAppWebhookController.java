package com.saas.aiagent.whatsappgateway.presentation;

import com.saas.aiagent.shared.redis.IdempotencyService;
import com.saas.aiagent.shared.tenant.TenantResolverPort;
import com.saas.aiagent.whatsappgateway.application.WhatsAppIngestUseCase;
import com.saas.aiagent.whatsappgateway.domain.IncomingWhatsAppMessage;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/webhooks/whatsapp")
public class WhatsAppWebhookController {

    private static final Logger log = LoggerFactory.getLogger(WhatsAppWebhookController.class);

    private final TenantResolverPort tenantResolverPort;
    private final IdempotencyService idempotencyService;
    private final WhatsAppIngestUseCase whatsAppIngestUseCase;
    private final String verifyToken;

    public WhatsAppWebhookController(
            TenantResolverPort tenantResolverPort,
            IdempotencyService idempotencyService,
            WhatsAppIngestUseCase whatsAppIngestUseCase,
            @Value("${whatsapp.verify-token:${WHATSAPP_VERIFY_TOKEN:}}") String verifyToken
    ) {
        this.tenantResolverPort = tenantResolverPort;
        this.idempotencyService = idempotencyService;
        this.whatsAppIngestUseCase = whatsAppIngestUseCase;
        this.verifyToken = verifyToken;
    }

    @GetMapping
    public ResponseEntity<String> verifyWebhook(
            @RequestParam(name = "hub.mode", required = false) String mode,
            @RequestParam(name = "hub.verify_token", required = false) String hubVerifyToken,
            @RequestParam(name = "hub.challenge", required = false) String challenge
    ) {
        if ("subscribe".equals(mode) && verifyToken.equals(hubVerifyToken)) {
            return ResponseEntity.ok(challenge == null ? "" : challenge);
        }
        return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
    }

    @PostMapping
    public ResponseEntity<Void> receiveEvent(@RequestBody JsonNode payload) {
        Optional<IncomingWhatsAppMessage> maybeMessage = parseMessage(payload);
        if (maybeMessage.isEmpty()) {
            return ResponseEntity.ok().build();
        }
        IncomingWhatsAppMessage message = maybeMessage.get();

        Optional<String> tenantId = tenantResolverPort.resolveByPhoneNumberId(message.phoneNumberId());
        if (tenantId.isEmpty()) {
            log.warn("Tenant not found for phone_number_id={}", message.phoneNumberId());
            return ResponseEntity.ok().build();
        }

        boolean accepted = idempotencyService.markAsProcessed(tenantId.get(), message.waMessageId());
        if (!accepted) {
            return ResponseEntity.ok().build();
        }

        whatsAppIngestUseCase.handleIncoming(
                tenantId.get(),
                message.phoneNumberId(),
                message.from(),
                message.waMessageId(),
                message.messageText(),
                message.timestamp()
        );

        return ResponseEntity.ok().build();
    }

    private Optional<IncomingWhatsAppMessage> parseMessage(JsonNode payload) {
        JsonNode valueNode = payload.path("entry").path(0).path("changes").path(0).path("value");
        JsonNode messageNode = valueNode.path("messages").path(0);
        if (messageNode.isMissingNode() || messageNode.isNull()) {
            return Optional.empty();
        }

        String phoneNumberId = valueNode.path("metadata").path("phone_number_id").asText(null);
        String waMessageId = messageNode.path("id").asText(null);
        String from = messageNode.path("from").asText(null);
        String messageText = messageNode.path("text").path("body").asText(null);
        String timestamp = messageNode.path("timestamp").asText(null);

        if (phoneNumberId == null || waMessageId == null || from == null || timestamp == null) {
            return Optional.empty();
        }

        return Optional.of(new IncomingWhatsAppMessage(phoneNumberId, waMessageId, from, messageText, timestamp));
    }
}
