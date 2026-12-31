<div align="center">

# 🚨 CodeRed

### Event-driven emergency incident management platform

A Spring Boot microservices project for reporting incidents, generating AI-assisted classifications, and keeping an agent in control of the final decision.

![Java 21](https://img.shields.io/badge/Java-21-E76F00?style=flat-square&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-6DB33F?style=flat-square&logo=springboot&logoColor=white)
![Docker](https://img.shields.io/badge/Docker_Compose-2496ED?style=flat-square&logo=docker&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-4169E1?style=flat-square&logo=postgresql&logoColor=white)
![RabbitMQ](https://img.shields.io/badge/RabbitMQ-FF6600?style=flat-square&logo=rabbitmq&logoColor=white)
![Keycloak](https://img.shields.io/badge/Keycloak-4D4D4D?style=flat-square&logo=keycloak&logoColor=white)

**🚧 Active development** · Core incident, AI and gateway services implemented · Dispatch and notifications evolving

</div>

---

## 📌 Overview

CodeRed explores how an emergency incident platform can combine authenticated APIs, asynchronous processing, and human review. An incident is stored first, then an event triggers an AI classification. An agent can review, confirm, or edit the suggestion.

### ✨ Engineering highlights

| Capability | Implementation |
| --- | --- |
| 📨 **Event-driven communication** | RabbitMQ direct exchanges, routing keys and durable queues decouple incident intake from AI processing. |
| 🧱 **Transactional outbox** | Incident creation and its outbox record are saved in one database transaction. A scheduled relay publishes pending records and retries failed sends on subsequent polls. |
| 🤖 **Human-in-the-loop AI** | Groq via Spring AI generates severity and type suggestions with a confidence score. Agent endpoints support confirmation and manual edits. |
| 🔐 **Layered security** | Keycloak-issued JWTs, Spring Security role checks, gateway-to-incident mTLS, and TLS-configured AMQP connections for the core services. |
| 🌐 **Network segmentation** | Compose defines separate edge, identity, broker and per-database networks. |
| 📜 **Contract-first events** | Shared JSON Schemas generate Java event DTOs through jsonschema2pojo in the incident and AI services. |
| 🗃️ **Database evolution** | PostgreSQL per service, Flyway migrations and Hibernate schema validation. |
| 🔎 **Traceability** | Correlation IDs are propagated through HTTP responses, logging context and RabbitMQ message headers. |
| 🧪 **Testing** | Incident unit tests and Testcontainers-based integration and migration tests are included. |

## 🏗️ Architecture

```mermaid
flowchart LR
    Client["Client / Agent"] -->|Bearer JWT| GW["API Gateway"]
    KC["Keycloak"] -.->|JWT signing keys| GW
    KC -.->|JWT signing keys| IS["Incident Service"]
    GW -->|HTTPS / mTLS| IS
    IS --> IDB[("Incident DB")]
    IS -->|Outbox relay · classification.requested| MQ["RabbitMQ"]
    MQ -->|Classification request| AI["AI Service"]
    AI --> AIDB[("AI DB")]
    AI -->|Model request| Groq["Groq API"]
    AI -->|incident.classified| MQ
    MQ -->|Classification result| IS
    GW -.-> DS["Dispatch Service · WIP"]
    GW -.-> NS["Notification Service · WIP"]
    classDef core fill:#dbeafe,stroke:#2563eb,color:#172554
    classDef infra fill:#dcfce7,stroke:#16a34a,color:#14532d
    classDef wip fill:#fef3c7,stroke:#d97706,color:#78350f
    class GW,IS,AI core
    class KC,MQ,IDB,AIDB infra
    class DS,NS wip
```

### 📨 Classification lifecycle

1. An authenticated client submits an incident through the gateway.
2. The Incident Service persists the incident and an outbox event atomically.
3. The scheduled relay publishes a `classification.requested` message to `incident.exchange`.
4. The AI Service calls the configured model, parses the JSON response, stores its evaluation and publishes `incident.classified`.
5. The Incident Service stores a pending classification. An agent can confirm it or edit and confirm it.

The outbox relay is an **at-least-once-oriented** design. A crash between publishing and marking a row as sent can cause a duplicate. Broker publisher confirms and end-to-end deduplication need further hardening before stronger delivery guarantees can be claimed. The AI request queue also has a dead-letter exchange and queue configured for rejected messages.

## 🧩 Repository map

| Directory | Status | Responsibility |
| --- | --- | --- |
| [api-gateway](./api-gateway) | 🟢 Core implemented | Spring Cloud Gateway, JWT authentication, routing and request-size filter |
| [incident-service](./incident-service) | 🟢 Core implemented | Incident intake, classification review, outbox and event consumption |
| [ai-service](./ai-service) | 🟢 Core implemented | Asynchronous model calls, evaluation persistence and result publication |
| [dispatch-service](./dispatch-service) | 🟡 In progress | Station and unit management and dispatch domain |
| [notification-service](./notification-service) | 🟡 In progress | Notification service scaffolding |
| [schemas/events](./schemas/events) | 🟢 Shared | JSON event contracts |
| [rabbitmq](./rabbitmq) | 🟢 Infrastructure | Broker TLS listener configuration |
| [docker-compose.yml](./docker-compose.yml) | 🟢 Infrastructure | Container builds, networks, volumes and dependencies |

## 🔐 Security design

| Boundary | Current configuration |
| --- | --- |
| Client → gateway | JWT bearer authentication for `/api/**`. The health endpoint is public. The gateway currently listens on HTTP port 8000. |
| Gateway → incident | HTTPS with a gateway client certificate and incident-side `client-auth: need`. PKCS#12 key/trust stores are mounted read-only. |
| Incident / AI → RabbitMQ | TLS on port 5671 with server certificate and hostname verification configured. The broker disables plaintext AMQP and does not require client certificates in this phase. |
| Identity and authorization | Keycloak realm roles are mapped to Spring authorities. Agent review endpoints use `@PreAuthorize`. |
| Network access | Separate Compose bridge networks limit which containers share a network. Database services each have their own network. |
| Secret handling | Passwords and API credentials come from environment variables. Local `.env` and `pki/` are git-ignored. |

**Deployment boundary:** the root Compose file is a development configuration. It still publishes incident, dispatch, notification, database and broker management ports, and Keycloak runs in dev mode. Some routes and CORS settings are development-oriented. Before production, restrict host exposure and CORS, secure public ingress with HTTPS, provision least-privilege broker accounts, and validate all service connections and authorization rules in the target environment. Network segmentation alone does not secure a published port.

## 🛠️ Technology stack

- **Backend:** Java 21, Spring Boot, Spring Cloud Gateway (WebFlux), Spring MVC, Spring Security, Spring Data JPA
- **Messaging and AI:** Spring AMQP, RabbitMQ, Spring AI with Groq's OpenAI-compatible API
- **Data:** PostgreSQL, Flyway, Hibernate, MapStruct
- **Identity and transport:** Keycloak, OAuth 2.0 / JWT, TLS and mTLS, PKCS#12
- **Delivery and testing:** Docker multi-stage builds, Docker Compose, Maven, JUnit, Testcontainers, OpenAPI

## 🚀 Local development

### Prerequisites

- Docker with Compose v2
- Java 21 for running or testing services locally
- A Groq API key and model name
- A Keycloak realm named `code-red`, a client for obtaining access tokens, and users with the required realm roles (including `AGENT` for review)
- Local certificates and PKCS#12 stores as described below

### 1. Configure environment variables

Create a root `.env` file with your own values. The following names match the Compose configuration. Keep the file private and replace every placeholder.

```dotenv
DOCKER_PASSWORD=replace_me
INCIDENT_DB_PASS=replace_me
AI_DB_PASS=replace_me
DISPATCH_DB_PASS=replace_me
RABBITMQ_USER=replace_me
RABBITMQ_PASS=replace_me
RABBITMQ_INCIDENT_SERVICE_USERNAME=incident_service
RABBITMQ_INCIDENT_SERVICE_PASSWORD=replace_me
RABBITMQ_AI_SERVICE_USERNAME=ai_service
RABBITMQ_AI_SERVICE_PASSWORD=replace_me
GATEWAY_TLS_KEYSTORE_PASSWORD=replace_me
INCIDENT_TLS_KEYSTORE_PASSWORD=replace_me
INCIDENT_TLS_TRUSTSTORE_PASSWORD=replace_me
GROQ_API_KEY=replace_me
GROQ_BASE_URL=https://api.groq.com/openai
GROQ_MODEL=replace_with_available_model
MODEL_VERSION=replace_with_model_version
```

### 2. Prepare local infrastructure

- Provide a trusted local CA and the files mounted by Compose: `pki/ca/ca.crt`, `pki/ca/codered-truststore.p12`, `pki/gateway/gateway-keystore.p12`, `pki/incident-service/incident-service-keystore.p12`, `pki/rabbitmq/rabbitmq.crt` and `pki/rabbitmq/rabbitmq.key`.
- The incident certificate must be valid for `incident-service` and, for local JVM access, `localhost`. The broker certificate must be valid for `rabbitmq` and, for local JVM access, `localhost`. The gateway certificate must allow client authentication. Match store passwords to the environment variables. These private materials are intentionally excluded from Git.
- Configure Keycloak's `code-red` realm and client. The current issuer is `http://localhost:8180/realms/code-red`. Containers use the internal Keycloak address for JWK retrieval in the Docker profiles.
- Provision the two service-specific RabbitMQ users and permissions. The Compose default user is created on a fresh broker data volume. The application users must be created separately. Services declare their exchanges and queues, so permissions must allow the required declarations and publish/consume operations.

Start the supporting containers first, then configure Keycloak and RabbitMQ:

```bash
docker compose up -d keycloak rabbitmq incident-db ai-db
docker compose ps
```

Keycloak is available at `http://localhost:8180` and the RabbitMQ management UI at `http://localhost:15672`. RabbitMQ administration can also be performed with `docker compose exec rabbitmq rabbitmqctl`. Preserve existing volumes if they contain data you need.

### 3. Start the core services

```bash
docker compose up -d --build --no-deps incident-service ai-service api-gateway
docker compose logs -f incident-service ai-service api-gateway
```

The gateway is at `http://localhost:8000`. The `--no-deps` flag keeps this core-only workflow from starting the unfinished services automatically. For the complete development stack, use `docker compose up -d --build`. Startup requires the certificates, broker accounts, identity configuration and model credentials above.

### 4. Submit an incident

Obtain a Keycloak access token for a configured user and set it as `TOKEN` in your shell.

```bash
curl -X POST http://localhost:8000/api/incidents/public/create \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -H "X-Correlation-Id: demo-incident-001" \
  -d '{
    "title": "Smoke reported in a building",
    "description": "Smoke is visible in the stairwell.",
    "location": "Example building",
    "type": "FIRE"
  }'
```

The create endpoint requires authentication despite its `public` path segment. Use an agent token for the review endpoints.

| Method | Path | Access |
| --- | --- | --- |
| POST | `/api/incidents/public/create` | Authenticated |
| GET | `/api/incidents/protected/get-all-pending` | AGENT |
| GET | `/api/classification/protected/get-all-pending-classification?incidentId={uuid}` | AGENT |
| POST | `/api/classification/protected/confirm-classification?classificationId={uuid}` | AGENT |
| PUT | `/api/classification/protected/edit-confirm-classification?classificationId={uuid}` | AGENT |
| POST | `/api/classification/protected/request-classification?incidentId={uuid}` | AGENT |

For an edited classification, the request body accepts `suggestedSeverity` and `suggestedType`. Severity values are `LOW`, `MEDIUM`, `HIGH`, `CRITICAL`. Type values are `FIRE`, `CRIME`, `MEDICAL`, `ACCIDENT`, `OTHER`. The incident service exposes OpenAPI/Swagger UI through springdoc when accessed with the required transport and credentials.

## 🧪 Build and test

Each service has its own Maven wrapper. From the repository root, run the core service tests with Java 21:

```bash
(cd api-gateway && ./mvnw test)
(cd incident-service && ./mvnw test)
(cd ai-service && ./mvnw test)
```

Incident integration tests use Testcontainers and require a working Docker daemon. Container builds currently skip tests, so run them separately. The incident and AI builds generate event classes from `schemas/events`. Keep that directory alongside the service when building.

```bash
docker compose ps
docker compose logs --tail=100 incident-service ai-service api-gateway
docker compose down
```

`docker compose down` preserves named volumes. Adding `-v` deletes persisted database, broker and identity data.

## 🗺️ Project status

- 🟢 **Core workflow implemented** — authenticated incident intake, asynchronous classification, agent review, gateway routing, containerization and security configuration.
- 🟡 **Dispatch and notifications** — under development. Their presence in Compose does not imply a complete end-to-end dispatch workflow.
- 🔜 **Next steps** — finish dispatch lifecycle integration, strengthen event idempotency and delivery observability, verify broker TLS with running applications, and separate production exposure and identity configuration from development settings.

## 🤝 Contributing

Work in the relevant service directory, add tests for behavior changes, and introduce new Flyway migrations for database changes. Review both producers and consumers when changing shared event schemas. Never commit credentials, private keys or local certificate stores.
