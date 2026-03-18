package com.saas.aiagent.whatsappgateway.presentation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.saas.aiagent.shared.redis.IdempotencyService;
import com.saas.aiagent.shared.tenant.TenantResolverPort;
import com.saas.aiagent.whatsappgateway.application.WhatsAppIngestUseCase;
import java.io.IOException;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

@ExtendWith(MockitoExtension.class)
class WhatsAppWebhookControllerTest {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final String VERIFY_TOKEN = "test-verify-token";

    @Mock
    private TenantResolverPort tenantResolverPort;
    @Mock
    private IdempotencyService idempotencyService;
    @Mock
    private WhatsAppIngestUseCase whatsAppIngestUseCase;

    private WhatsAppWebhookController controller;

    @BeforeEach
    void setUp() {
        controller = new WhatsAppWebhookController(
                tenantResolverPort,
                idempotencyService,
                whatsAppIngestUseCase,
                VERIFY_TOKEN
        );
    }

    @Test
    void verifyWebhookReturnsChallengeWhenTokenAndModeAreValid() {
        ResponseEntity<String> response = controller.verifyWebhook("subscribe", VERIFY_TOKEN, "abc123");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("abc123", response.getBody());
    }

    @Test
    void verifyWebhookReturnsEmptyBodyWhenChallengeIsNull() {
        ResponseEntity<String> response = controller.verifyWebhook("subscribe", VERIFY_TOKEN, null);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("", response.getBody());
    }

    @Test
    void verifyWebhookReturnsForbiddenWhenTokenOrModeIsInvalid() {
        ResponseEntity<String> response = controller.verifyWebhook("not-subscribe", "wrong-token", "abc123");

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        assertNull(response.getBody());
    }

    @Test
    void receiveEventSkipsWhenPayloadHasNoMessage() throws IOException {
        JsonNode payload = json(
                """
                {
                  "entry": [
                    {
                      "changes": [
                        {
                          "value": {
                            "metadata": { "phone_number_id": "pnid-1" }
                          }
                        }
                      ]
                    }
                  ]
                }
                """
        );

        ResponseEntity<Void> response = controller.receiveEvent(payload);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(tenantResolverPort, never()).resolveByPhoneNumberId(anyString());
        verify(idempotencyService, never()).markAsProcessed(anyString(), anyString());
        verify(whatsAppIngestUseCase, never()).handleIncoming(
                anyString(),
                anyString(),
                anyString(),
                anyString(),
                anyString(),
                anyString()
        );
    }

    @Test
    void receiveEventSkipsWhenTenantCannotBeResolved() throws IOException {
        JsonNode payload = validPayload();
        when(tenantResolverPort.resolveByPhoneNumberId("pnid-1")).thenReturn(Optional.empty());

        ResponseEntity<Void> response = controller.receiveEvent(payload);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(tenantResolverPort).resolveByPhoneNumberId("pnid-1");
        verify(idempotencyService, never()).markAsProcessed(anyString(), anyString());
        verify(whatsAppIngestUseCase, never()).handleIncoming(
                anyString(),
                anyString(),
                anyString(),
                anyString(),
                anyString(),
                anyString()
        );
    }

    @Test
    void receiveEventSkipsWhenMessageWasAlreadyProcessed() throws IOException {
        JsonNode payload = validPayload();
        when(tenantResolverPort.resolveByPhoneNumberId("pnid-1")).thenReturn(Optional.of("tenant-1"));
        when(idempotencyService.markAsProcessed("tenant-1", "wamid-1")).thenReturn(false);

        ResponseEntity<Void> response = controller.receiveEvent(payload);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(idempotencyService).markAsProcessed("tenant-1", "wamid-1");
        verify(whatsAppIngestUseCase, never()).handleIncoming(
                anyString(),
                anyString(),
                anyString(),
                anyString(),
                anyString(),
                anyString()
        );
    }

    @Test
    void receiveEventDelegatesToUseCaseWhenMessageIsValidAndNew() throws IOException {
        JsonNode payload = validPayload();
        when(tenantResolverPort.resolveByPhoneNumberId("pnid-1")).thenReturn(Optional.of("tenant-1"));
        when(idempotencyService.markAsProcessed("tenant-1", "wamid-1")).thenReturn(true);

        ResponseEntity<Void> response = controller.receiveEvent(payload);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(whatsAppIngestUseCase).handleIncoming(
                "tenant-1",
                "pnid-1",
                "56911111111",
                "wamid-1",
                "hola",
                "1700000000"
        );
    }

    private static JsonNode validPayload() throws IOException {
        return json(
                """
                {
                  "entry": [
                    {
                      "changes": [
                        {
                          "value": {
                            "metadata": { "phone_number_id": "pnid-1" },
                            "messages": [
                              {
                                "id": "wamid-1",
                                "from": "56911111111",
                                "timestamp": "1700000000",
                                "text": { "body": "hola" }
                              }
                            ]
                          }
                        }
                      ]
                    }
                  ]
                }
                """
        );
    }

    private static JsonNode json(String value) throws IOException {
        return OBJECT_MAPPER.readTree(value);
    }
}
