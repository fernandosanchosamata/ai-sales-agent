package com.saas.aiagent.whatsappgateway.domain;

public record IncomingWhatsAppMessage(
        String phoneNumberId,
        String waMessageId,
        String from,
        String messageText,
        String timestamp
) {
}
