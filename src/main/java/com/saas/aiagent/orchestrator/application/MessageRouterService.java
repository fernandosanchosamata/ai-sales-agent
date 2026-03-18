package com.saas.aiagent.orchestrator.application;

import com.saas.aiagent.orchestrator.domain.ConversationState;
import com.saas.aiagent.orchestrator.domain.RouteResult;
import org.springframework.stereotype.Service;

@Service
public class MessageRouterService {

    private final TemplateService templateService;

    public MessageRouterService(TemplateService templateService) {
        this.templateService = templateService;
    }

    public RouteResult route(String messageText) {
        String normalized = normalize(messageText);
        if (normalized.isEmpty()) {
            return menuRoute();
        }

        if (containsAny(normalized, "hola", "buenas")) {
            return menuRoute();
        }

        if (containsAny(normalized, "precio", "precios", "costo")) {
            return new RouteResult(templateService.pricingText(), ConversationState.PRICING);
        }

        if (containsAny(normalized, "direccion", "dirección", "ubicacion", "ubicación", "donde", "horario")) {
            return new RouteResult(templateService.addressHoursText(), ConversationState.ADDRESS_HOURS);
        }

        if (containsAny(normalized, "cita", "agendar", "reservar")) {
            return new RouteResult(
                    """
                    Perfecto ✅
                    ¿Qué servicio deseas agendar y qué día prefieres (mañana o tarde)?
                    """,
                    ConversationState.SCHEDULING_INTENT
            );
        }

        if (containsAny(normalized, "persona", "asesor")) {
            return new RouteResult(
                    """
                    Claro 😊
                    Enseguida te derivamos con una persona.
                    """,
                    ConversationState.HUMAN_HANDOFF
            );
        }

        return menuRoute();
    }

    private RouteResult menuRoute() {
        return new RouteResult(templateService.menuText(), ConversationState.MENU);
    }

    private static String normalize(String messageText) {
        if (messageText == null) {
            return "";
        }
        return messageText.trim().toLowerCase();
    }

    private static boolean containsAny(String text, String... tokens) {
        for (String token : tokens) {
            if (text.contains(token)) {
                return true;
            }
        }
        return false;
    }
}
