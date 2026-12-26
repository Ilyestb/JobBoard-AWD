# AWD – Plateforme de recrutement (version monolithique)

Application **Spring Boot RESTful monolithique** qui regroupe les trois domaines du projet AWD :

- **Gestion candidat** : candidats et adresses
- **Gestion job** : offres d'emploi et catégories
- **Gestion candidature** : un candidat postule à un job

Une seule application, **une seule base MySQL**, une seule documentation Swagger.
C'est le **point de départ** avant la migration vers l'architecture microservices (candidat, job, candidature + Eureka).

---

## 🧩 Modèle de données

```mermaid
erDiagram
    CANDIDATE ||--o| ADDRESS : "habite"
    CANDIDATE ||--o{ APPLICATION : "postule"
    JOB ||--o{ APPLICATION : "reçoit"
    CATEGORY ||--o{ JOB : "classe"

    CANDIDATE {
        bigint id PK
        string firstname
        string lastname
        string email UK
        bigint address_id FK
    }
    ADDRESS {
        bigint id PK
        string street
        string house_number
        string zip_code
    }
    APPLICATION {
        bigint id PK
        date application_date
        string motivation
        bigint candidate_id FK
        bigint job_id FK
    }
    JOB {
        bigint id PK
        string name
        string description
        boolean available
        date date
        bigint category_id FK
    }
    CATEGORY {
        bigint id PK
        string name UK
        string description
    }
```

Une **candidature** (`application`) fait le lien entre un **candidat** et un **job** : un candidat peut avoir plusieurs candidatures, un job peut en recevoir plusieurs.

---

## ▶️ Démarrage

### Dockeriser l'application

Le projet actuel regroupe les domaines candidat, job et candidature dans un seul monolithe.
Depuis le dossier `awd-monolith`, construire l'image (Maven et les tests sont exécutés pendant
la construction) :

```powershell
docker build -t awd-monolith:1.0 .
```

MySQL et RabbitMQ doivent être accessibles depuis le conteneur. Par exemple, pour réutiliser
les services démarrés sur Windows, lancer l'image ainsi :

```powershell
docker run --name awd-monolith -p 8083:8080 `
  -e 'SPRING_DATASOURCE_URL=jdbc:mysql://host.docker.internal:3306/awd_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC' `
  -e SPRING_DATASOURCE_USERNAME=root `
  -e SPRING_DATASOURCE_PASSWORD= `
  -e SPRING_RABBITMQ_HOST=host.docker.internal `
  -e EUREKA_CLIENT_ENABLED=false `
  awd-monolith:1.0
```

Vérifier le démarrage avec `http://localhost:8083/actuator/health` ou ouvrir Swagger à
`http://localhost:8083/swagger-ui/index.html`. L'API candidats de ce projet est
`/api/candidates` (et non `/candidats`) et requiert un JWT Keycloak valide. Pour arrêter
le conteneur : `docker stop awd-monolith`, puis `docker rm awd-monolith`.

### Lancer toute l'architecture avec Docker Compose

Depuis la racine du dépôt, lancer Eureka, MySQL, RabbitMQ, Keycloak, le monolithe et la Gateway :

```powershell
docker compose up --build -d
docker compose ps
```

Le SQL d'initialisation est exécuté au premier démarrage de MySQL et le realm
`JobBoardKeycloack` (client `gateway`, rôles `user` et `admin`) est importé automatiquement.
Pour attribuer un rôle, créer un utilisateur dans l'interface d'administration Keycloak.
Les pages sont disponibles
sur [Eureka](http://localhost:8761), [Keycloak](http://localhost:8089), [Swagger via la Gateway](http://localhost:9999/swagger-ui.html)
et le [health check](http://localhost:8084/actuator/health). Les ports hôtes MySQL, RabbitMQ et
du monolithe sont configurables dans les variables `MYSQL_PORT`, `RABBITMQ_PORT` et `MONOLITH_PORT`
(par défaut `3307`, `5673` et `8084` pour éviter les ports déjà utilisés sur la machine). Le compte admin Keycloak local est
`admin` / `admin-dev-only` par défaut. Ces identifiants sont réservés au développement local.

Suivre les journaux avec `docker compose logs -f`, puis arrêter les services avec
`docker compose down`. Pour supprimer également les données persistantes MySQL et Keycloak,
utiliser `docker compose down -v`.

Pour publier sur Docker Hub, remplacer `VOTRE_UTILISATEUR` par votre identifiant :

```powershell
docker login
docker tag awd-monolith:1.0 VOTRE_UTILISATEUR/awd-monolith:1.0
docker push VOTRE_UTILISATEUR/awd-monolith:1.0
```

### 1. Créer la base de données
MySQL doit tourner sur `localhost:3306` (utilisateur `root`, mot de passe vide par défaut).

```bash
mysql -u root -p < database/awd_db.sql
```
ou importer `database/awd_db.sql` dans phpMyAdmin / MySQL Workbench.
Le script crée la base `awd_db`, les 5 tables avec leurs contraintes, et des données d'exemple
(4 candidats, 3 catégories, 5 jobs, 5 candidatures).

Autres identifiants MySQL ? Modifier `spring.datasource.username` / `password` dans `src/main/resources/application.properties`.

### 2. Démarrer Eureka
Dans un premier terminal, depuis le dossier `eureka-server` :

```bash
mvn spring-boot:run
```

Le tableau de bord Eureka est disponible sur http://localhost:8761. Le serveur ne s'enregistre pas lui-même.

### Atelier communication asynchrone RabbitMQ
RabbitMQ doit être disponible sur `127.0.0.1:5672`. La configuration par défaut utilise
`guest` / `guest`, comme le service RabbitMQ Windows installé sur la machine. N'utilise qu'un seul
broker sur ce port à la fois.

Si tu préfères Docker, arrête d'abord le service RabbitMQ Windows, puis lance :

```powershell
docker run -d --name awd-rabbitmq -p 5672:5672 -p 15672:15672 `
  -e RABBITMQ_DEFAULT_USER=awd -e RABBITMQ_DEFAULT_PASS=awd-password rabbitmq:management
```

Pour utiliser ce conteneur, définir ces variables avant de lancer Spring Boot :

```powershell
$env:SPRING_RABBITMQ_HOST = "127.0.0.1"
$env:SPRING_RABBITMQ_USERNAME = "awd"
$env:SPRING_RABBITMQ_PASSWORD = "awd-password"
```

Lorsqu'un job est créé, le module Job publie `Nouvelle offre disponible : <nom du job>` dans la
queue durable `jobQueue`. Le listener du module Candidat consomme le message et l'affiche dans la
console de l'application. Dans ce dépôt, les deux modules sont dans le même monolithe : ce flux
illustre RabbitMQ, mais ne constitue pas deux microservices déployés séparément.

### 3. Lancer l'application
Dans un second terminal, depuis `awd-monolith` :

```bash
mvn spring-boot:run
```

- Swagger UI : http://localhost:8080/swagger-ui.html
- OpenAPI JSON : http://localhost:8080/v3/api-docs/0-all
- Eureka enregistre le monolithe sous `AWD-MONOLITH` sur http://localhost:8761.
- Actuator : [santé](http://localhost:8080/actuator/health), [informations](http://localhost:8080/actuator/info), [métriques](http://localhost:8080/actuator/metrics) et [loggers](http://localhost:8080/actuator/loggers).

### Sécurité Keycloak

Les routes API exigent un JWT valide émis par Keycloak. Swagger, OpenAPI et les
endpoints Actuator `health`/`info` restent accessibles sans authentification;
les endpoints `metrics`/`loggers` exigent un JWT. Les détails du health check
ne sont affichés qu'aux utilisateurs authentifiés. Les opérations de lecture
des candidats sont autorisées aux rôles client `user` et `admin`; les écritures
candidat et d'adresses exigent `admin`. Les rôles sont lus dans
`resource_access.gateway.roles`.

Par défaut, l'issuer est
`http://localhost:8089/realms/JobBoardKeycloack` et le client est `gateway`.
Dans le terminal PowerShell utilisé pour lancer l'application, définir (si
nécessaire) :

```powershell
$env:KEYCLOAK_ISSUER_URI = "http://localhost:8089/realms/JobBoardKeycloack"
$env:KEYCLOAK_CLIENT_ID = "gateway"
mvn spring-boot:run
```

Keycloak doit être démarré et les rôles `user` et `admin` créés pour le client
`gateway`. Les accès sans jeton valide retournent `401`; un jeton valide sans
le rôle requis retourne `403`. L'API est aussi protégée lorsqu'elle est appelée
directement sur le port 8080, sans passer par la Gateway.

L'endpoint de santé comprend le contrôle de connexion à la base (`db`) et le contrôle personnalisé `jobBoardSchema`, qui vérifie la présence des cinq tables attendues. Pour observer les requêtes HTTP, appeler plusieurs routes REST puis consulter `/actuator/metrics/http.server.requests`; le filtre HTTP 200 s'utilise avec `?tag=status:200`.

Pour changer le niveau de journalisation sans redémarrer, envoyer `POST /actuator/loggers/com.awd.monolith` avec le corps JSON `{"configuredLevel":"DEBUG"}`. Pour revenir au niveau hérité, envoyer `{"configuredLevel":null}`.

Pour simuler une seconde instance du même service (avec Eureka déjà démarré), lancer dans un autre terminal :

```bash
mvn spring-boot:run "-Dspring-boot.run.arguments=--server.port=8091"
```

Les services de ce dossier restent un monolithe enregistré sous un seul nom Eureka ; cette configuration ne les sépare pas en CANDIDAT, JOB et CANDIDATURE.

Les endpoints Actuator `health`, `info`, `metrics` et `loggers` sont exposés pour cet atelier. En production, limiter les endpoints exposés et les détails de santé selon le besoin.

Dans Swagger UI, la liste déroulante **« Select a definition »** (en haut à droite) permet d'afficher
toute l'API (`0-all`) ou un seul module (`1-candidat`, `2-job`, `3-candidature`) : ce sont les futurs microservices.

`spring.jpa.hibernate.ddl-auto=none` : c'est le script SQL qui crée les tables, Hibernate n'y touche pas.

---

## 📚 Endpoints

### Gestion candidat
| Méthode | URL | Description |
|---|---|---|
| GET | /api/candidates | Liste des candidats |
| GET | /api/candidates/{id} | Un candidat (avec son adresse) |
| POST | /api/candidates | Créer un candidat (adresse optionnelle) |
| PUT | /api/candidates/{id} | Modifier un candidat |
| DELETE | /api/candidates/{id} | Supprimer un candidat (409 s'il a des candidatures) |
| PUT | /api/candidates/{id}/address/{addressId} | Associer une adresse existante |
| DELETE | /api/candidates/{id}/address | Détacher l'adresse |
| GET / POST / PUT / DELETE | /api/addresses[/{id}] | CRUD des adresses |

### Gestion job
| Méthode | URL | Description |
|---|---|---|
| GET | /api/jobs?available=&categoryId= | Liste des jobs (filtres optionnels) |
| GET | /api/jobs/{id} | Un job |
| POST | /api/jobs | Créer un job |
| PUT | /api/jobs/{id} | Modifier un job |
| PATCH | /api/jobs/{id}/availability?available=false | Ouvrir / fermer un job |
| DELETE | /api/jobs/{id} | Supprimer un job (409 s'il a des candidatures) |
| GET / POST / PUT / DELETE | /api/categories[/{id}] | CRUD des catégories |
| GET | /api/categories/{id}/jobs | Jobs d'une catégorie |

### Gestion candidature
| Méthode | URL | Description |
|---|---|---|
| GET | /api/applications?candidateId=&jobId= | Liste des candidatures (filtres optionnels) |
| GET | /api/applications/{id} | Une candidature (avec résumé du candidat et du job) |
| POST | /api/applications | Postuler à un job |
| PUT | /api/applications/{id} | Modifier la motivation / la date |
| DELETE | /api/applications/{id} | Retirer une candidature |
| GET | /api/candidates/{id}/applications | Candidatures d'un candidat |
| GET | /api/jobs/{id}/applications | Candidatures reçues pour un job |

### Règles métier
- Un candidat ne peut postuler **qu'une seule fois** au même job → `409 Conflict`
- On ne peut postuler qu'à un job **disponible** (`available = true`) → sinon `409 Conflict`
- `applicationDate` est facultative (date du jour par défaut) et ne peut pas être dans le futur
- Un candidat ou un job qui a des candidatures ne peut pas être supprimé → `409 Conflict`
- Email de candidat et nom de catégorie uniques → `409 Conflict`

Erreurs au format JSON RFC 7807 : `400` validation, `404` introuvable, `409` conflit.

### Exemple
```json
POST /api/applications
{
  "candidateId": 4,
  "jobId": 1,
  "motivation": "Je souhaite rejoindre une équipe qui travaille avec Spring Cloud.",
  "applicationDate": "2026-09-29"
}
```
Réponse `201 Created` :
```json
{
  "id": 6,
  "applicationDate": "2026-09-29",
  "motivation": "Je souhaite rejoindre une équipe qui travaille avec Spring Cloud.",
  "candidate": { "id": 4, "firstname": "Lina", "lastname": "Mansour", "email": "lina.mansour@example.com" },
  "job": { "id": 1, "name": "Java Spring Boot Developer", "available": true, "category": "Software Development" }
}
```

---

## 🗂️ Structure du projet

Le code est organisé **par domaine métier** (*package by feature*) : chaque package deviendra un microservice.

```
src/main/java/com/awd/monolith
├── AwdMonolithApplication.java
├── candidat/        → futur microservice CANDIDAT
│   ├── controller/  CandidateController, AddressController
│   ├── dto/  entity/  mapper/  repository/  service/
├── job/             → futur microservice JOB
│   ├── controller/  JobController, CategoryController
│   ├── dto/  entity/  mapper/  repository/  service/
├── candidature/     → futur microservice CANDIDATURE
│   ├── controller/  ApplicationController
│   ├── dto/  entity/  mapper/  repository/  service/
└── common/
    ├── config/      OpenApiConfig (Swagger + groupes par module)
    └── exception/   GlobalExceptionHandler, ResourceNotFoundException, ConflictException
database/awd_db.sql  script de création de la base
```

---

## 🔀 Du monolithe aux microservices

Points de couplage à casser lors de la migration (à observer dans le code) :

| Dans le monolithe | Après la migration |
|---|---|
| Une base `awd_db` partagée par les 3 modules | Une base par microservice |
| `Application` a des `@ManyToOne` vers `Candidate` et `Job` (vraies clés étrangères) | `Application` stocke seulement `candidateId` et `jobId` |
| `ApplicationService` appelle `CandidateService` et `JobService` (appel Java en mémoire) | Appels HTTP vers CANDIDAT et JOB avec **OpenFeign** + **Eureka** |
| Une seule transaction couvre la vérification du candidat, du job et l'enregistrement | Plus de transaction partagée : gérer les services indisponibles |
| `CandidateService` / `JobService` lisent la table `application` avant une suppression | Le service candidature doit être interrogé (ou on accepte des données orphelines) |
| Un seul port (8080) et un seul Swagger | Un port et un Swagger par service (8081, 8082, 8085…) |

---

## ✅ Tests
```bash
mvn test
```
Les tests d'intégration tournent sur une base H2 en mémoire (mode MySQL) : MySQL n'est pas nécessaire pour les tests.
Le client Eureka est désactivé dans la configuration des tests, donc le serveur Eureka n'a pas besoin de tourner pour `mvn test`.

---

## 🏫 Cadre pédagogique

### Enseignante : [Badia Bouhdid](https://www.linkedin.com/in/badiabouhdid)

Projet développé dans le cadre du module **Applications Web Distribuées**, à l'**École d'Ingénieurs ESPRIT**.
