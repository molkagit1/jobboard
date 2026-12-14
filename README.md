# JobBoard – Architecture Microservices (Spring Boot & Spring Cloud)

Projet réalisé dans le cadre du module **Applications Web Distribuées (AWD)** – ESPRIT.

L'application **JobBoard** permet de gérer des **candidats**, des **offres d'emploi** et des **candidatures**.
Elle est découpée en microservices indépendants qui se découvrent via **Eureka**, sont exposés derrière une
**API Gateway**, et communiquent entre eux de manière **synchrone** avec **OpenFeign**.

---

## 1. Architecture

```
                         ┌──────────────────────┐
                         │    Eureka Server     │
                         │        :8761         │
                         └──────────┬───────────┘
            register / renew / fetch registry (toutes les 30 s)
       ┌──────────────┬─────────────┼──────────────┬──────────────┐
       │              │             │              │              │
┌──────┴──────┐ ┌─────┴──────┐ ┌────┴───────┐ ┌────┴──────────┐   │
│ API Gateway │ │  candidat  │ │    job     │ │  canditature  │   │
│    :8085    │ │   :8081    │ │   :8082    │ │     :8083     │   │
└─────────────┘ │    (H2)    │ │  (MySQL)   │ │     (H2)      │   │
                └─────▲──────┘ └─────▲──────┘ └──────┬────────┘   │
                      │   OpenFeign  │               │            │
                      └──────────────┴───────────────┘            │
                     appels synchrones par nom Eureka              │
```

| Composant      | Port   | Nom Eureka    | Rôle                                                         | Stockage        |
|----------------|--------|---------------|--------------------------------------------------------------|-----------------|
| Eureka Server  | 8761   | –             | Annuaire des services (service discovery)                    | –               |
| API Gateway    | 8085   | GATEWAY       | Point d'entrée unique, routage, load balancing, Swagger unifié, Circuit Breaker | – |
| candidat       | 8081   | CANDIDAT      | Gestion des candidats et de leurs adresses                   | H2 (mémoire)    |
| job            | 8082   | JOB           | Gestion des offres d'emploi et des catégories                | MySQL (`job_db`)|
| canditature    | 8083   | CANDITATURE   | Gestion des candidatures – consomme `candidat` et `job` via OpenFeign | H2 (mémoire) |

> **Remarque :** le sujet de l'atelier 3 propose le port 8085 pour `canditature`, mais ce port est déjà
> utilisé par l'API Gateway. `canditature` utilise donc le port **8083**.

---

## 2. Technologies

| Projet                       | Spring Boot | Spring Cloud | Principales dépendances |
|------------------------------|-------------|--------------|-------------------------|
| eureka                       | –           | –            | Eureka Server |
| Gateway                      | 4.2.0       | 2026.0.0     | Gateway (WebFlux), Eureka Client, springdoc webflux 3.2.0, Resilience4j |
| candidat                     | 3.2.5       | 2023.0.4     | Web, Data JPA, H2, Validation, Eureka Client, springdoc 2.5.0, Actuator |
| job                          | 3.5.6       | 2025.0.0     | Web, Data JPA, MySQL, Validation, Eureka Client, springdoc 2.8.9, Actuator |
| canditature                  | 3.2.5       | 2023.0.4     | Web, Data JPA, H2, Validation, Eureka Client, **OpenFeign**, springdoc 2.5.0, Actuator |

- Java 17
- Maven
- Postman (tests)

---

## 3. Structure du dépôt

```
.
├── eureka/                    # Eureka Server (:8761)
├── Gateway/                   # API Gateway (:8085)
│   └── src/main/java/tn/esprit/gateway
│       ├── GatewayApplication.java
│       ├── CandidatLoadBalancerConfig.java     # Load balancing Random pour candidat
│       ├── CircuitBreakerConfiguration.java    # Réglages Resilience4j + logs des transitions
│       └── FallbackController.java             # Réponse de repli /fallback/candidat
└── microservices/
    ├── candidat/              # Microservice candidat (:8081)
    ├── job/                   # Microservice job (:8082)
    └── canditature/           # Microservice candidature (:8083)
        └── src/main/java/esprit/canditature
            ├── CanditatureApplication.java     # @EnableDiscoveryClient + @EnableFeignClients
            ├── CandidatureRestApi.java         # /hello + endpoints de démonstration Feign
            ├── controller/ApplicationController.java
            ├── dto/                            # Candidate, Address, JobDto, Application*Request/Response
            ├── entity/Application.java
            ├── exception/                      # Exceptions métier + GlobalExceptionHandler
            ├── feignClient/                    # CandidatClient, JobClient
            ├── repository/ApplicationRepository.java
            └── service/ApplicationService.java # Règles métier 1 à 5
```

---

## 4. Démarrage

### Prérequis
- JDK 17
- Maven
- MySQL démarré sur le port 3306 (utilisateur `root`, sans mot de passe) – la base `job_db` est créée
  automatiquement (`createDatabaseIfNotExist=true`)

### Ordre de démarrage
1. **MySQL**
2. **Eureka Server** → http://localhost:8761
3. **candidat** et **job**
4. **canditature**
5. **API Gateway**

Attendre que tous les services apparaissent en **UP** dans le dashboard Eureka (jusqu'à 30 s).

### URLs utiles

| Service      | Swagger UI                                   | API docs                              |
|--------------|----------------------------------------------|---------------------------------------|
| candidat     | http://localhost:8081/swagger-ui.html        | http://localhost:8081/v3/api-docs     |
| job          | http://localhost:8082/swagger-ui.html        | http://localhost:8082/v3/api-docs     |
| canditature  | http://localhost:8083/swagger-ui.html        | http://localhost:8083/v3/api-docs     |
| Gateway      | http://localhost:8085/swagger-ui.html (portail unifié Candidat + Job) | – |

---

## 5. API Gateway (atelier précédent)

- **Configuration statique** (conservée en commentaire) et **configuration dynamique** via Eureka (`lb://candidat`, `lb://job`).
- Routes :
    - `/api/candidates/**`, `/api/addresses/**` → `lb://candidat`
    - `/api/jobs/**`, `/api/categories/**` → `lb://job`
    - `/candidat/v3/api-docs`, `/job/v3/api-docs` → documentation OpenAPI (filtre `StripPrefix=1`)
- **Load balancing** : Round Robin par défaut ; algorithme **Random** appliqué uniquement au service `candidat`
  via `@LoadBalancerClient(name = "candidat", configuration = CandidatLoadBalancerConfig.class)`.
- **Swagger unifié** : http://localhost:8085/swagger-ui.html
- **Circuit Breaker** (Resilience4j) sur la route Candidat : passage `CLOSED → OPEN → HALF_OPEN → CLOSED`
  et réponse de repli `/fallback/candidat` (503, `"degraded": true`) lorsque `candidat` est indisponible.

---

## 6. Atelier 3 – Communication synchrone avec Eureka et OpenFeign

### 6.1 Principe

Une **candidature** relie un **candidat** et un **job**. Ces deux objets n'appartiennent pas à `canditature` :
ils sont stockés par leurs propres microservices, dans leurs propres bases. `canditature` les demande donc
par HTTP grâce à **OpenFeign**, en retrouvant les services **par leur nom dans Eureka** – sans aucune URL
ni port écrits en dur.

Déroulement d'un appel `candidatClient.findById(1)` :
1. **Appel Java** : le service appelle une méthode de l'interface `CandidatClient`.
2. **Feign** construit la requête HTTP avec le nom du service : `GET http://CANDIDAT/api/candidates/1`.
3. **Spring Cloud LoadBalancer** lit le cache local du registre Eureka et remplace `CANDIDAT` par l'adresse d'une instance (ex. `192.168.1.10:8081`).
4. **Appel direct** vers l'instance ; la réponse JSON est convertie en **DTO Java**.

### 6.2 Clients OpenFeign

```java
@FeignClient(name = "CANDIDAT")
public interface CandidatClient {
    @GetMapping("/api/candidates/{id}")
    Candidate findById(@PathVariable("id") Long id);
}

@FeignClient(name = "JOB")
public interface JobClient {
    @GetMapping("/api/jobs/{id}")
    JobDto findById(@PathVariable("id") Long id);
}
```

DTO distants (reprenant exactement les clés du JSON des microservices fournisseurs) :

```java
public record Candidate(Long id, String firstname, String lastname, String email, Address address) {}
public record Address(Long id, String street, String houseNumber, String zipCode, Long candidateId) {}
public record JobDto(Long id, String name, String description, Boolean available, LocalDate date) {}
```

Les appels Feign sont visibles dans la console de `canditature` :

```properties
spring.cloud.openfeign.client.config.default.logger-level=basic
logging.level.esprit.canditature.feignClient=DEBUG
```

```
[CandidatClient#findById] ---> GET http://CANDIDAT/api/candidates/1 HTTP/1.1
[CandidatClient#findById] <--- HTTP/1.1 200 (190ms)
[JobClient#findById] ---> GET http://JOB/api/jobs/1 HTTP/1.1
[JobClient#findById] <--- HTTP/1.1 200 (36ms)
```

### 6.3 Entité `Application`

| Champ             | Type        | Remarque                                                   |
|-------------------|-------------|------------------------------------------------------------|
| id                | Long        | Clé primaire                                               |
| candidateId       | Long        | Identifiant d'un candidat de CANDIDAT (pas de `@ManyToOne`) |
| jobId             | Long        | Identifiant d'un job de JOB (pas de `@ManyToOne`)          |
| motivation        | String      | Obligatoire                                                |
| applicationDate   | LocalDate   | Facultative, date du jour par défaut (`@PrePersist`)       |

Contrainte d'unicité sur le couple **(candidateId, jobId)** : `uk_candidate_job`.

### 6.4 Règles métier (création d'une candidature)

| Règle | Description                                                    | Erreur             |
|-------|----------------------------------------------------------------|--------------------|
| 1     | Le candidat doit exister (appel `CandidatClient`)              | 404 Not Found      |
| 2     | Le job doit exister (appel `JobClient`)                        | 404 Not Found      |
| 3     | Le job doit être disponible (`available = true`)               | 409 Conflict       |
| 4     | Un candidat ne peut postuler qu'une seule fois au même job     | 409 Conflict       |
| 5     | `applicationDate` ne peut pas être dans le futur               | 400 Bad Request    |

### 6.5 API REST exposée par `canditature`

Base URL : `http://localhost:8083`

| Méthode | URL                                    | Description                                                          | Succès |
|---------|----------------------------------------|----------------------------------------------------------------------|--------|
| GET     | `/mic3/candidature/applications`       | Liste des candidatures (filtres optionnels `candidateId`, `jobId`)   | 200    |
| GET     | `/mic3/candidature/applications/{id}`  | Une candidature enrichie avec le candidat et le job (2 appels Feign) | 200    |
| POST    | `/mic3/candidature/applications`       | Postuler à un job (règles 1 à 5)                                     | 201    |
| PUT     | `/mic3/candidature/applications/{id}`  | Modifier la motivation ou la date                                    | 200    |
| DELETE  | `/mic3/candidature/applications/{id}`  | Retirer une candidature                                              | 204    |

Endpoints de démonstration :

| Méthode | URL                                   | Description                                  |
|---------|---------------------------------------|----------------------------------------------|
| GET     | `/mic3/candidature/hello`             | Test du microservice                         |
| GET     | `/mic3/candidature/candidat/{id}`     | Récupère un candidat via OpenFeign           |
| GET     | `/mic3/candidature/job/{id}`          | Récupère un job via OpenFeign                |

Exemple de requête de création :

```http
POST http://localhost:8083/mic3/candidature/applications
Content-Type: application/json

{
  "candidateId": 1,
  "jobId": 1,
  "motivation": "Je suis passionnée par le développement de microservices avec Spring Boot."
}
```

Réponse `201 Created` :

```json
{
  "id": 1,
  "candidateId": 1,
  "jobId": 1,
  "motivation": "Je suis passionnée par le développement de microservices avec Spring Boot.",
  "applicationDate": "2026-12-05"
}
```

### 6.6 Gestion des erreurs distantes

Les erreurs sont centralisées dans `GlobalExceptionHandler` (`@RestControllerAdvice`) et renvoyées au
format **ProblemDetail** (RFC 7807).

| Situation                              | Exception                                  | Réponse de canditature    |
|----------------------------------------|--------------------------------------------|---------------------------|
| Candidat ou job introuvable            | `FeignException.NotFound`                  | 404 Not Found             |
| Service arrêté ou absent d'Eureka      | `RetryableException` / `FeignException`    | 503 Service Unavailable   |
| Réponse JSON illisible pour le DTO     | `DecodeException`                          | 502 Bad Gateway           |
| Job fermé / candidature en double      | `ConflictException` / `DataIntegrityViolationException` | 409 Conflict |
| Date dans le futur / champ manquant    | `BadRequestException` / `MethodArgumentNotValidException` | 400 Bad Request |

Exemple de réponse d'erreur :

```json
{
  "type": "about:blank",
  "title": "Ressource introuvable",
  "status": 404,
  "detail": "Candidat 999 introuvable",
  "instance": "/mic3/candidature/applications"
}
```

### 6.7 Tests réalisés

Ordre de démarrage : MySQL, Eureka Server, candidat et job, puis canditature.

| N° | Scénario                                                                                  | Attendu                  | Résultat |
|----|-------------------------------------------------------------------------------------------|--------------------------|----------|
| 1  | Postuler avec un candidat et un job existants                                             | 201 Created              | ✅       |
| 2  | Postuler une deuxième fois au même job                                                    | 409 Conflict             | ✅       |
| 3  | Fermer le job (`PATCH /api/jobs/{id}/availability?available=false` sur job) puis postuler | 409 Conflict             | ✅       |
| 4  | Postuler avec un `candidateId` inexistant                                                 | 404 Not Found            | ✅       |
| 5  | Arrêter candidat, attendre son retrait d'Eureka, puis postuler                            | 503 Service Unavailable  | ✅       |
| 6  | Observer dans la console de canditature les lignes `---> GET http://CANDIDAT/…`           | Appels Feign visibles    | ✅       |

Les tests Postman sont regroupés dans la collection **Atelier Communication Synchrone**.

### 6.8 Adaptations par rapport au sujet

| Élément                    | Sujet                    | Projet                 | Raison                                          |
|----------------------------|--------------------------|------------------------|-------------------------------------------------|
| Port de `canditature`      | 8085                     | **8083**               | 8085 déjà utilisé par l'API Gateway             |
| Chemin du contrôleur candidat | `/mic1/candidates/{id}` | **`/api/candidates/{id}`** | Chemin réel exposé par le microservice candidat |

---
## 7. Atelier RabbitMQ – Communication asynchrone

Lorsqu'un nouveau job est créé et sauvegardé dans MySQL, le microservice **job** publie un message texte
dans la queue **`jobQueue`** de RabbitMQ. Le microservice **candidat** consomme ce message et affiche une
notification dans sa console, **sans appel REST direct** entre les deux services.

| Rôle      | Microservice | Classe                       | Description                                             |
|-----------|--------------|------------------------------|---------------------------------------------------------|
| Producer  | job          | `producer/JobProducer`       | Publie « Nouvelle offre disponible : <nom> » via `RabbitTemplate` |
| —         | job          | `service/JobService.create()` | Sauvegarde le job en MySQL puis appelle `JobProducer`   |
| Queue     | candidat     | `config/RabbitMQConfig`      | Déclare la queue durable `jobQueue`                     |
| Consumer  | candidat     | `consumer/JobConsumer`       | `@RabbitListener(queues = "jobQueue")`, affiche la notification |

**Prérequis :** Erlang/OTP 29.2 et RabbitMQ 4.4.1 (interface web : http://localhost:15672, `guest` / `guest`, port AMQP 5672).

**Ordre de démarrage :** RabbitMQ → Eureka → candidat (déclare `jobQueue`) → job.

**Tests réalisés :**
1. **Scénario 1** : création d'un job via Swagger (`POST /api/jobs`) → message publié dans `jobQueue` → notification affichée dans la console de candidat.
2. **Scénario 2** : candidat arrêté → création d'un job → message **en attente (Ready = 1)** dans `jobQueue` → redémarrage de candidat → message consommé et **supprimé de la queue (Ready = 0)**.

## 7. Auteurs

- Molka Baccari

**Classe :** 4ème Actuariat (4actuariat)  
**Module :** Architecture Web Distribuée (AWD)  
**Année universitaire :** 2026-2027 – ESPRIT