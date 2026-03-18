package com.saas.aiagent.whatsappgateway.presentation;

import com.saas.aiagent.whatsappgateway.application.WhatsAppSendService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Profile("dev")
@RestController
@RequestMapping("/internal/whatsapp")
public class InternalWhatsAppSendController {

    private static final Logger log = LoggerFactory.getLogger(InternalWhatsAppSendController.class);

    private final WhatsAppSendService whatsAppSendService;
    private final String defaultPhoneNumberId;

    public InternalWhatsAppSendController(
            WhatsAppSendService whatsAppSendService,
            @Value("#{systemEnvironment['WHATSAPP_PHONE_NUMBER_ID'] ?: ''}") String defaultPhoneNumberId
    ) {
        this.whatsAppSendService = whatsAppSendService;
        this.defaultPhoneNumberId = defaultPhoneNumberId;
    }

    @PostMapping("/send")
    public ResponseEntity<?> send(@Valid @RequestBody InternalWhatsAppSendRequest request) {
        try {
            String externalMessageId = whatsAppSendService.sendText(defaultPhoneNumberId, request.to(), request.text());
            return ResponseEntity.ok(new InternalWhatsAppSendResponse(externalMessageId));
        } catch (RuntimeException ex) {
            log.error("Failed to send internal WhatsApp message to={}", request.to(), ex);
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).build();
        }
    }

    public record InternalWhatsAppSendRequest(@NotBlank String to, @NotBlank String text) {}

    public record InternalWhatsAppSendResponse(String externalMessageId) {}
}
