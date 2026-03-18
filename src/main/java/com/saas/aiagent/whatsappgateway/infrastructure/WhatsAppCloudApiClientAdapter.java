package com.saas.aiagent.whatsappgateway.infrastructure;

import com.saas.aiagent.whatsappgateway.domain.WhatsAppSendPort;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@Component
public class WhatsAppCloudApiClientAdapter implements WhatsAppSendPort {

    private static final Logger log = LoggerFactory.getLogger(WhatsAppCloudApiClientAdapter.class);

    private final RestClient restClient;
    private final String whatsAppToken;
    private final String graphApiVersion;

    public WhatsAppCloudApiClientAdapter(
            RestClient.Builder restClientBuilder,
            @Value("#{systemEnvironment['WHATSAPP_TOKEN'] ?: ''}") String whatsAppToken,
            @Value("#{systemEnvironment['GRAPH_API_VERSION'] ?: 'v19.0'}") String graphApiVersion
    ) {
        this.restClient = restClientBuilder
                .baseUrl("https://graph.facebook.com")
                .build();
        this.whatsAppToken = whatsAppToken;
        this.graphApiVersion = graphApiVersion;
    }

    @Override
    public String sendText(String phoneNumberId, String to, String text) {
        SendMessageRequest request = new SendMessageRequest(
                "whatsapp",
                to,
                "text",
                new TextBody(text)
        );

        try {
            SendMessageResponse response = restClient.post()
                    .uri("/{graphApiVersion}/{phoneNumberId}/messages", graphApiVersion, phoneNumberId)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + whatsAppToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(SendMessageResponse.class);

            if (response == null || response.messages() == null || response.messages().isEmpty()) {
                log.error("Meta response did not include messages for to={} phoneNumberId={}", to, phoneNumberId);
                throw new IllegalStateException("Invalid response from WhatsApp Cloud API");
            }

            Message message = response.messages().get(0);
            if (message == null || message.id() == null || message.id().isBlank()) {
                log.error("Meta response did not include message id for to={} phoneNumberId={}", to, phoneNumberId);
                throw new IllegalStateException("Missing externalMessageId in WhatsApp Cloud API response");
            }

            return message.id();
        } catch (RestClientResponseException ex) {
            log.error(
                    "Error from WhatsApp Cloud API status={} responseBody={}",
                    ex.getStatusCode(),
                    ex.getResponseBodyAsString(),
                    ex
            );
            throw new IllegalStateException("Failed to send WhatsApp message via Cloud API", ex);
        } catch (RuntimeException ex) {
            log.error("Unexpected error sending WhatsApp message", ex);
            throw new IllegalStateException("Failed to send WhatsApp message via Cloud API", ex);
        }
    }

    private record SendMessageRequest(String messaging_product, String to, String type, TextBody text) {}

    private record TextBody(String body) {}

    private record SendMessageResponse(List<Message> messages) {}

    private record Message(String id) {}
}
