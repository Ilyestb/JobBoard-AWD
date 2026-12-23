# Preuves de l'audit du monolithe

## P1 - Une seule application et un seul processus

**Configuration :**

- `server.port=8080`
- `spring.application.name=awd-monolith`
- Swagger unique sur `/swagger-ui.html`

**Observation :** l'arrêt du processus sur le port 8080 affecte les trois groupes candidats, jobs et candidatures.

**Limite :** un redémarrage peut rendre les trois clients indisponibles.

## P2 - Une seule base

**Script SQL :** `awd_db`

**Tables :**

- `candidate`
- `address`
- `job`
- `category`
- `application`

**Preuve :** les trois packages Java utilisent une même datasource MySQL.

**Limite :** une modification de schema peut impacter plusieurs domaines.

## P3 - Relations JPA transverses

Dans `Application` :

- `@ManyToOne Candidate candidate`
- `@ManyToOne Job job`
- `@JoinColumn(candidate_id...)`
- `@JoinColumn(job_id...)`

Dans `Candidate` :

- relation `@OneToOne` avec `Address`

Dans `Job` :

- relation `@ManyToOne` avec `Category`

**Limite :** les transactions et les jointures sont construites autour du stockage partagé.

## P4 - Couplage par appels Java

`ApplicationService` utilise directement `CandidateService` et `JobService`.

Cela démontre que la vérification du candidat, du job et la sauvegarde de la candidature sont contenues dans la même JVM.

**Dans l'architecture cible :** ces deux appels deviennent OpenFeign avec timeout, retry contrôlé, circuit breaker et Service Discovery.

## P5 - Couplage avec la table candidature

`CandidateService.delete` appelle `ApplicationRepository.existsByCandidateId`.

`JobService.delete` appelle `ApplicationRepository.existsByJobId`.

**Limite :** les services candidat et job connaissent une donnée possédée par le domaine candidature.

**Microservice :** le candidature service expose ou publie les informations nécessaires au lieu d'être lu directement par une autre base.

## P6 - Mise à l'échelle globale

Le scénario indique que la recherche d'offres reçoit cinquante fois plus de trafic que le reste.

Pour tenir, la solution actuelle lance quatre copies du backend complet.

**Limite :** le coût de mise à l'échelle inclut les candidats et candidatures inutiles sur ces instances.

**Microservice :** seules plusieurs instances de MS-Job doivent être démarrées.

## P7 - Contrat du monolithe

Swagger expose :

- `/api/candidates/**`
- `/api/addresses/**`
- `/api/jobs/**`
- `/api/categories/**`
- `/api/applications/**`

**Limite :** un contrat Swagger global ne représente pas plusieurs équipes indépendantes ni des contrats de déploiement séparés.

**Architecture cible :** chaque microservice possède son propre contrat OpenAPI et la Gateway publie une expérience client agrégée.

## P8 - Gestion des erreurs

Le GlobalExceptionHandler fournit des réponses `application/problem+json` pour :

- 400 : validation ou requête mal formée
- 404 : ressource absente
- 409 : conflit métier

Ces règles doivent être reprises dans les contrats des services.

## P9 - Règles métier qui peuvent devenir des invariants

- Une candidature unique par candidat et par job.
- Un job doit être disponible.
- L'application date ne peut pas être dans le futur.
- Une candidature est requise avant certaines suppressions.
- Email candidat unique.
- Nom de catégorie unique.

Dans le monolithe, ces règles sont locales.

Dans une architecture distribuée, les règles doivent être localisées :

- unicité candidate/job dans MS-Candidature ;
- disponibilité dans MS-Job ;
- existence candidat dans MS-Candidate ;
- notifications et réunions dans leurs propres services.

## P10 - Nouvelle fonction notifications

Ajouter directement l'envoi d'e-mail dans le `ApplicationService` lie :

- le processus métier ;
- la disponibilité d'un fournisseur externe ;
- la latence réseau ;
- la technologie de notification ;
- la même transaction que la candidature.

**Décision :** publication asynchrone d'un événement métier suivi d'une retransmission par le service Notification.

## P11 - Nouvelle fonction entretiens

La planification des entretiens est une fonctionnalité autonome qui utilise une technologie Node.js.

Elle possède ses propres entités : recruteur, candidat, créneau, statut.

**Décision :** MS-Meeting n'est pas intégré à MS-Candidature.
