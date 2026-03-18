# AI Sales Agent - Estructura y Justificacion Arquitectonica

## Arquitectura por versiones

La arquitectura de este proyecto se documenta por versiones para reflejar su evolucion en el tiempo.

### Version 1 - Arquitectura actual

Esta primera version describe la estructura actual del sistema tal como esta implementada hoy en el repositorio:

- un solo servicio Spring Boot desplegable
- organizacion interna por capacidades (`whatsappgateway`, `orchestrator`, `tenantmgmt`, `shared`)
- separacion por capas con enfoque hexagonal (`presentation`, `application`, `domain`, `infrastructure`)
- dependencias externas para persistencia e integraciones (`PostgreSQL`, `Redis`, `WhatsApp Cloud API`)

Las siguientes secciones corresponden a esta `Version 1` y sirven como baseline para agregar futuras versiones de arquitectura mas adelante sin perder contexto historico.

## 1. Que es este proyecto hoy

Este repositorio es **un solo servicio Spring Boot** empaquetado y desplegado como una sola aplicacion.  
No son modulos Gradle independientes ni microservicios separados.

La evidencia en el codigo:

- Hay un solo `build.gradle`.
- Hay un solo `settings.gradle`.
- El entrypoint es unico: `src/main/java/com/saas/aiagent/AiSalesAgentApplication.java`.

Por eso, `orchestrator`, `shared`, `tenantmgmt` y `whatsappgateway` hoy deben entenderse como **bounded contexts internos o paquetes de organizacion**, no como deployments separados.

## 2. Por que esta dividido en `orchestrator`, `shared`, `tenantmgmt`, `whatsappgateway`

La estructura responde a separar responsabilidades de negocio y de integracion:

### `whatsappgateway`

Responsabilidad: hablar con WhatsApp como canal externo.

Incluye:

- recepcion del webhook de Meta
- parseo del payload entrante
- envio de mensajes hacia WhatsApp Cloud API
- contrato de entrada para procesar un mensaje de WhatsApp

En este paquete, WhatsApp es tratado como un adaptador de entrada y salida del sistema.

### `orchestrator`

Responsabilidad: coordinar el flujo principal de negocio una vez que llega un mensaje.

Incluye:

- decidir como responder
- manejar estado de conversacion
- persistir conversaciones y mensajes
- coordinar envio de respuesta

Se llama `orchestrator` porque no representa un canal tecnico, sino la capa que **orquesta** el caso de uso end-to-end.

### `tenantmgmt`

Responsabilidad: resolver a que tenant pertenece un `phone_number_id`.

En este proyecto es pequeño, pero conceptualmente separa la preocupacion multi-tenant del flujo de WhatsApp y del orquestador de conversaciones.

### `shared`

Responsabilidad: piezas transversales reutilizables.

Incluye hoy:

- resolucion de tenant por puerto compartido
- idempotencia via Redis

`shared` debe mantenerse pequeño. Si empieza a crecer demasiado, se convierte facilmente en un "cajon de sastre".

## 3. Por que `WhatsAppIngestUseCase` esta en `whatsappgateway.application` y `DefaultWhatsAppIngestUseCase` en `orchestrator.application`

Eso tiene sentido si se interpreta asi:

- `WhatsAppWebhookController` pertenece al canal WhatsApp.
- El controlador necesita un contrato para entregar el mensaje al nucleo de la aplicacion.
- Ese contrato es `WhatsAppIngestUseCase`, por eso vive cerca del punto de entrada del canal.
- La implementacion real del caso de uso no es solo "ingestar WhatsApp", sino **orquestar** persistencia, ruteo, estado y respuesta.
- Esa implementacion vive en `DefaultWhatsAppIngestUseCase`, dentro de `orchestrator.application`.

En otras palabras:

- `whatsappgateway` define **que necesita del nucleo**
- `orchestrator` define **como se ejecuta esa necesidad**

Esto es coherente con inversion de dependencias.

### Lectura arquitectonica

`WhatsAppWebhookController` depende de la abstraccion `WhatsAppIngestUseCase`, no de `DefaultWhatsAppIngestUseCase`.

Eso permite que el canal WhatsApp no conozca los detalles internos de negocio.

### Posible mejora de nomenclatura

Aunque es valido, puede generar confusion porque el nombre `WhatsAppIngestUseCase` suena muy especifico del gateway, pero la implementacion hace bastante mas que ingestar.

Alternativas mas claras:

- mover la interfaz al paquete `orchestrator.application`
- o renombrarla a algo como `InboundMessageOrchestrator`

No es un error estructural, pero si una decision discutible de naming.

## 4. Por que `ConversationStorePort` y `MessageStorePort` estan en `domain`

En arquitectura hexagonal, los **puertos** suelen vivir del lado interno del sistema, porque expresan necesidades del negocio.

Ejemplo:

- el dominio o la aplicacion necesita guardar conversaciones
- el dominio o la aplicacion necesita guardar mensajes
- esa necesidad se expresa como una interfaz
- la tecnologia concreta que la implementa vive afuera

Por eso tiene sentido que:

- `ConversationStorePort`
- `MessageStorePort`

esten en la zona interna del modulo `orchestrator`.

Lo importante no es el nombre "port", sino **quien define la interfaz**:

- si la interfaz la necesita el negocio, debe vivir adentro
- si la implementacion usa JPA, Redis, HTTP o SQL, debe vivir en `infrastructure`

## 5. Por que las entidades JPA estan en `orchestrator.infrastructure.persistence.entity`

Si, en general **las entidades de base de datos deben vivir en `infrastructure`** cuando representan el modelo de persistencia y no el modelo puro de negocio.

En este proyecto:

- `ConversationEntity`
- `MessageEntity`
- `TenantEntity`

son clases anotadas con JPA (`@Entity`, `@Table`, `@Column`), por lo tanto estan acopladas a una tecnologia concreta de persistencia.

Eso significa que **no son entidades de dominio**, sino entidades de infraestructura/persistencia.

La lectura correcta seria:

- `orchestrator.domain.ConversationState` y `RouteResult` representan conceptos del negocio
- `orchestrator.infrastructure.persistence.entity.*` representa como esos conceptos se guardan en BD

### Regla practica

Si una clase:

- tiene anotaciones JPA
- refleja tablas/columnas
- existe principalmente para persistir/leer datos

entonces su lugar natural es `infrastructure.persistence`.

## 6. Se respeta hexagonal dentro de cada area

## `whatsappgateway`

Se respeta **bastante bien**:

- `presentation`: controlador webhook e endpoint interno
- `application`: casos de uso/servicios
- `domain`: contratos y modelos del canal
- `infrastructure`: adaptador HTTP contra WhatsApp Cloud API

Punto fuerte:

- `WhatsAppSendPort` esta adentro
- `WhatsAppCloudApiClientAdapter` implementa el puerto afuera

Eso es hexagonal clasico.

## `orchestrator`

Tambien se respeta **razonablemente bien**:

- `application`: coordinacion del caso de uso
- `domain`: estados, resultados y puertos de persistencia
- `infrastructure.persistence`: adaptadores JPA y entidades

Punto fuerte:

- la logica de orquestacion no depende directamente de JPA

Punto mejorable:

- no hay entidades o agregados de dominio ricos; hoy el dominio es bastante liviano
- gran parte de la logica esta en servicios de aplicacion

Esto no rompe hexagonal, pero indica que el proyecto esta en una etapa simple, con dominio anemico.

## `tenantmgmt`

Se respeta **de manera parcial**:

- implementa un puerto (`TenantResolverPort`)
- la implementacion concreta esta en `infrastructure`

Pero hoy falta una capa propia de `application` o `domain` dentro de `tenantmgmt`.  
Eso no necesariamente esta mal: puede ser deliberado porque el caso de uso es pequeno.

## `shared`

Aqui la hexagonal es **mas debil** por nomenclatura y mezcla de niveles.

Ejemplo:

- `IdempotencyService` es una interfaz interna
- `RedisIdempotencyService` es la implementacion externa

Conceptualmente funciona como puerto + adaptador, pero el nombre `Service` disimula eso.  
Si quisieran hacerla mas consistente con el resto, podria renombrarse a `IdempotencyPort`.

## 7. Conclusiones sobre la estructura actual

La arquitectura del proyecto se puede describir asi:

- un solo deployable Spring Boot
- paquetes organizados por capacidad de negocio/integracion
- intencion hexagonal clara
- aplicacion orientada a puertos y adaptadores
- con algunas simplificaciones practicas y detalles de naming mejorables

No veo una contradiccion grave en la estructura.  
Lo que si veo es una mezcla entre:

- organizacion por dominio/capacidad
- y organizacion por capas internas (`application`, `domain`, `infrastructure`, `presentation`)

Esa combinacion suele ser una buena decision para proyectos pequenos o medianos.

## 8. Como leer el flujo end-to-end

El flujo principal hoy es este:

1. Meta llama al webhook en `whatsappgateway.presentation.WhatsAppWebhookController`.
2. El controlador parsea el mensaje entrante.
3. `TenantResolverPort` resuelve el tenant usando `phone_number_id`.
4. `IdempotencyService` evita reprocesar el mismo mensaje.
5. El controlador invoca `WhatsAppIngestUseCase`.
6. `DefaultWhatsAppIngestUseCase` guarda mensaje entrante, obtiene/crea conversacion, decide respuesta y envia mensaje saliente.
7. Los puertos de persistencia se implementan con adaptadores JPA.
8. El puerto de envio a WhatsApp se implementa con el adaptador HTTP hacia Meta.

## 9. Despliegue en produccion

## Lo que representa hoy el proyecto

Hoy todo el proyecto representa **un solo deployment ejecutable**.

Si usas Kubernetes, lo normal seria:

- 1 imagen Docker para esta aplicacion
- 1 `Deployment`
- 1 o varias replicas del mismo pod segun carga

En ese caso:

- `orchestrator`, `shared`, `tenantmgmt` y `whatsappgateway` corren dentro del mismo proceso JVM
- por lo tanto corren dentro del mismo contenedor
- y por lo tanto dentro del mismo pod si el pod tiene un solo contenedor

## Recomendacion de produccion

Desplegar esta aplicacion como un servicio stateless y externalizar los estados tecnicos:

- PostgreSQL como base de datos
- Redis para idempotencia
- variables de entorno para secretos y configuracion

## Topologia recomendada en Kubernetes

- 1 `Deployment` para la app Spring Boot
- 1 `Service` interno o `LoadBalancer/Ingress` segun como expongas el webhook
- PostgreSQL fuera del pod de aplicacion
- Redis fuera del pod de aplicacion

No deberias poner PostgreSQL ni Redis dentro del mismo pod que la app.

## Escalado

Puedes tener multiples replicas del mismo deployment si:

- Redis se mantiene compartido entre replicas
- PostgreSQL es compartido
- la idempotencia se resuelve globalmente por clave, como ya intenta hacerlo Redis

Eso permite escalar horizontalmente sin perder consistencia basica del webhook.

## 10. Cuando tendria sentido separarlo en deployments distintos

No ahora, salvo que aparezca una necesidad real como:

- volumen muy alto de webhooks
- necesidad de escalar el canal WhatsApp distinto del orquestador
- equipos distintos manteniendo capacidades separadas
- requerimientos de seguridad o compliance diferentes

Si en el futuro creciera, una posible evolucion seria:

- servicio `whatsapp-gateway`
- servicio `conversation-orchestrator`
- servicio `tenant-management`

Pero hoy seria sobrearquitectura para el estado actual del codigo.

## 11. Recomendaciones concretas de mejora

Sin cambiar la idea general, haria estas mejoras:

1. Aclarar en documentacion que son paquetes funcionales, no modulos fisicos.
2. Renombrar `IdempotencyService` a `IdempotencyPort` para mayor consistencia.
3. Evaluar si `WhatsAppIngestUseCase` deberia vivir en `orchestrator.application` o cambiar de nombre.
4. Evitar que `shared` acumule logica de negocio heterogenea.
5. Si el dominio crece, introducir modelos de dominio mas expresivos y mapeos explicitos hacia entidades JPA.

## 12. Respuesta corta a tus preguntas

### "¿Por que `DefaultWhatsAppIngestUseCase` esta en `orchestrator.application`?"

Porque la implementacion hace orquestacion de negocio, no solo integracion con WhatsApp.

### "¿Por que `WhatsAppIngestUseCase` esta en `whatsappgateway.application`?"

Porque el canal WhatsApp necesita un contrato de entrada hacia el nucleo. La interfaz se define del lado que la consume.

### "¿Por que `ConversationStorePort` y `MessageStorePort` estan en `domain`?"

Porque son necesidades del nucleo de negocio; la persistencia concreta se implementa afuera.

### "¿Las entidades de BD deben ir siempre en `infrastructure`?"

Cuando son entidades JPA o modelos de persistencia, casi siempre si.  
No son dominio puro; son detalle tecnologico.

### "¿Todo el proyecto seria el mismo pod en Kubernetes?"

Si. Con la estructura actual, lo natural es desplegarlo como una sola aplicacion en un mismo pod por replica.
