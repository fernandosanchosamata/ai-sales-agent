package com.saas.aiagent.whatsappgateway.application;

import com.saas.aiagent.whatsappgateway.domain.WhatsAppSendPort;
import org.springframework.stereotype.Service;

@Service
public class WhatsAppSendService {

    private final WhatsAppSendPort whatsAppSendPort;

    public WhatsAppSendService(WhatsAppSendPort whatsAppSendPort) {
        this.whatsAppSendPort = whatsAppSendPort;
    }

    public String sendText(String phoneNumberId, String to, String text) {
        return whatsAppSendPort.sendText(phoneNumberId, to, text);
    }
}
