package com.saas.aiagent.orchestrator.application;

import org.springframework.stereotype.Service;

@Service
public class TemplateService {

    public static final String servicesText = """
            ¡Hola! 👋
            Soy el asistente de la clínica.

            Puedo ayudarte con:

            1️⃣ Ver precios
            2️⃣ Agendar cita
            3️⃣ Dirección y horario
            4️⃣ Hablar con una persona
            """;

    public static final String addressHoursText = """
            📍 Dirección:
            Av. Principal 123, Santiago.

            🕒 Horario:
            Lunes a Viernes 09:00 - 19:00
            Sábado 09:00 - 14:00
            """;

    public String menuText() {
        return servicesText;
    }

    public String pricingText() {
        return servicesText;
    }

    public String addressHoursText() {
        return addressHoursText;
    }
}
