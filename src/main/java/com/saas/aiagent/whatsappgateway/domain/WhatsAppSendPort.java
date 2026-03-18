package com.saas.aiagent.whatsappgateway.domain;

public interface WhatsAppSendPort {

    String sendText(String phoneNumberId, String to, String text);
}
