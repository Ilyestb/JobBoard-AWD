# Dossier de conception - Migration JobBoard vers les microservices

## 1. Problematique

Comment decouper TalentConnect en microservices autonomes, coherents avec les domaines metier,
sans transformer le monolithe en un monolithe distribue ?

L'objectif est de permettre :

- un deploiement independant des equipes ;
- une mise a l'echelle independante des modules fortement sollicites ;
- une evolution technique distincte pour les entretiens et les notifications ;
- l'isolation des incidents ;
- une separation des donnees et des responsabilites.

## 2. Definitions

- **API REST** : interface HTTP utilisant des ressources, des URI, des methodes et des codes de statut.
- **Contrat OpenAPI** : description machine du comportement, des schemas, des URI et des reponses.
- **Couplage** : dependance forte entre composants.
- **Cohesion** : niveau de regroupement des responsabilites ayant un sens metier commun.
- **Domaine** : espace d'activite metier que l'organisation cherche a gerer.
- **Sous-domaine coeur** : avantage concurrentiel specifique a JobBoard.
- **Sous-domaine support** : necessaire au service mais moins strategique.
- **Sous-domaine generique** : fonction standard reusable.
- **Langage omnipresent** : vocabulaire partage par les metiers et le code.
- **Bounded Context** : frontiere dans laquelle un terme metier garde un sens precis.
- **Context Map** : representation des relations et dependances entre contextes bornes.
- **Microservice** : processus autonome, responsable d'un contexte, avec son domaine et ses donnees.
- **Base de donnees par service** : chaque service possede ses donnees et controle ses changements.
- **Communication synchrone** : le demandeur attend une reponse HTTP.
- **Communication asynchrone** : le demandeur publie ou recoit un evenement sans attendre de resultat immediat.
- **Evenement metier** : fait confirme, appele par le passe, comme `ApplicationSubmitted`.
- **API Gateway** : point d'entree unique qui route, securise et controle les appels externes.
- **Service Discovery** : annuaire permettant aux services de trouver leurs instances.
- **ACID** : atomicite, coherence, isolation et durabilite d'une transaction locale.
- **Monolithe distribue** : ensemble de services reseau fortement couples, deployes et choisis ensemble.

## 3. Contraintes et attentes des acteurs

| Acteur | Besoin | Consequence |
|---|---|---|
| Sami, infrastructure | Isoler la charge du catalogue des offres | Le service Job doit etre independant et scalable |
| Sami, infrastructure | Eviter les coupures globales | Deploiement sans interruption possible |
| Karim, developpement | Eviter les modifications partagees de base | Une base par service |
| Ines, mobile | Notifier rapidement le candidat | Utiliser des evenements asynchrones |
| Ines, mobile | Continuer a postuler si l'e-mail tombe en panne | Le service Candidature ne doit pas attendre le serveur de messagerie |
| Leila, produit | Permettre Node.js pour les entretiens | Service Meeting autonome |
| Leila, produit | Permettre Python pour les notifications | Service Notification autonome |
| Clients existants | Conserver une experience unique | API Gateway commune |

Contraintes techniques :

- migration progressive ;
- compatibilite ou facade REST pendant la transition ;
- aucune transaction ACID globale ;
- gestion des pannes reseau ;
- protection contre les appels circulaires ;
- authentification et autorisation centrales ;
- observabilite distribuée.

## 4. Diagnostic du monolithe

| Limite | Preuve | Risque |
|---|---|---|
| Processus unique | Le backend ecoute sur le port 8080 | Toute panne ou modification peut arreter les trois domaines |
| Base unique | Une seule base `awd_db` contient candidate, address, job, category et application | Changement de schema potentiellement global |
| Couplage JPA | `Application` possede des relations directes avec `Candidate` et `Job` | Les contrats du domaine sont liees a un stockage commun |
| Couplage en memoire | `ApplicationService` appelle `CandidateService` et `JobService` | Impossible de separer les cycles de vie sans refactoring |
| Couplage candidat-candidature | `CandidateService` lit directement `ApplicationRepository` | La suppression depend du stockage d'un autre domaine |
| Couplage job-candidature | `JobService` lit directement `ApplicationRepository` | Meme limite pour l'offre |
| Couplage de categorie | Plusieurs services partagent les tables Job et Category | Renommer une colonne peut casser candidature |
| Scale out global | Sami duplique le backend complet | Charge sur Job oblige a executer aussi les autres modules |
| Transaction monolithique | La candidature verifie candidate, job et sauvegarde dans une seule transaction | Cette atomicite devient impossible et doit etre redefine |
| Evolutions paralleles difficiles | Trois equipes Java travaillent sur le meme projet | Conflits, compilations et redemarrages communs |

## 5. Cartographie du domaine

### Sous-domaine coeur

- **Gestion des offres** : publication, categorie, disponibilite.
- **Gestion des candidatures** : soumission, retrait, date, motivation et statut.
- **Planification des entretiens** : proposition de creneaux, confirmation et compte rendu.

### Sous-domaine support

- **Gestion des candidats** : identite, coordonnees, adresse.
- **Gestion des recruteurs** : futurs proprietaires des actions de recrutement.

### Sous-domaine generique

- **Notifications** : e-mails, SMS et notifications push.
- **Identite et acces** : authentification et autorisation.

### Langage omnipresent

- Un **Candidate** appartient au contexte Candidat.
- Un **Application** appartient au contexte Candidature.
- Une **JobOffer** appartient au contexte Job.
- Une **Interview** appartient au contexte Meeting.
- Une **Notification** appartient au contexte Notification.

Les mots `Application` ou `Candidate` ne doivent pas être relies automatiquement aux memes representations
dans tous les contextes. Chaque service conserve uniquement les attributs dont il a besoin.

## 6. Microservices proposes

### MS-Candidate

- **Responsabilite** : identites candidates, adresses et profils professionnels.
- **Base** : MySQL candidate_db.
- **Responsabilite REST** : `/api/candidates/**`, `/api/addresses/**`.
- **Publication** : aucun evenement principal en premiere etape.
- **Consommation** : confirmeur optionnel des suppressions.

### MS-Job

- **Responsabilite** : offres, categories, disponibilite.
- **Base** : MySQL job_db.
- **Responsabilite REST** : `/api/jobs/**`, `/api/categories/**`.
- **Publication** : `JobOpened`, `JobClosed`, `JobDeleted`.
- **Consommation** : aucun evenement en premiere etape.

### MS-Candidature

- **Responsabilite** : candidatures et changements de statut.
- **Base** : MySQL candidature_db.
- **Contenu** : candidateId, jobId, motivation, date, statut.
- **Responsabilite REST** : `/api/applications/**`, sous-ressources candidat et job.
- **Publication** : `ApplicationSubmitted`, `ApplicationStatusChanged`, `ApplicationWithdrawn`.
- **Consommation** : evenement `InterviewScheduled` pour confirmer la preparation du candidat.

### MS-Meeting

- **Responsabilite** : entretiens et disponibilites recruteurs/candidats.
- **Base** : meeting_db.
- **Responsabilite REST** : `/api/meetings/**`.
- **Publication** : `InterviewScheduled`, `InterviewCancelled`.
- **Consommation** : `ApplicationSubmitted`, `ApplicationStatusChanged`.

### MS-Notification

- **Responsabilite** : transport des notifications e-mail, SMS et push.
- **Base** : notification_db.
- **Responsabilite REST** : `/api/notifications/**` pour les operations d'administration et d'audit.
- **Publication** : `NotificationSent`, `NotificationFailed`.
- **Consommation** : `ApplicationSubmitted`, `ApplicationStatusChanged`, `InterviewScheduled`.

## 7. Communications

### Synchrone

Le service Candidature appelera le service Candidate pour verifier l'existence du candidat
et le service Job pour verifier l'offre disponible lors de la soumission.

Justification : la reponse immediate est necessaire pour retourner 404 ou 409 au client.
OpenFeign, Eureka et des timeouts sont recommandes.

Pour les suppressions, on preferera une regle par versionnement ou une API d'interrogation
plutot qu'un verrou distribué qui recreerait un couplage fort.

### Asynchrone

RabbitMQ ou un service de messages similaire transportera les evenements metier.

- `ApplicationSubmitted` designe une candidature validee.
- `ApplicationStatusChanged` informe les notifications.
- `InterviewScheduled` informe le candidat.
- `NotificationFailed` permet une reprise ou un audit.

Le microservice Candidature ne depend pas de la disponibilite du serveur de messagerie
lors de la creation d'une candidature : l'evenement est publie apres validation locale.

## 8. Architecture cible

```mermaid
flowchart LR
    Web[Application Web] --> Gateway
    Mobile[Application Mobile] --> Gateway
    Desktop[Application Desktop] --> Gateway

    Gateway[API Gateway]

    Gateway --> Candidate[MS-Candidate]
    Gateway --> Job[MS-Job]
    Gateway --> Application[MS-Candidature]
    Gateway --> Meeting[MS-Meeting]
    Gateway --> Notification[MS-Notification]

    Candidate --> CandidateDB[(candidate_db)]
    Job --> JobDB[(job_db)]
    Application --> ApplicationDB[(candidature_db)]
    Meeting --> MeetingDB[(meeting_db)]
    Notification --> NotificationDB[(notification_db)]

    Eureka[Eureka Service Discovery]
    Config[Config Server]

    Candidate --- Eureka
    Job --- Eureka
    Application --- Eureka
    Meeting --- Eureka
    Notification --- Eureka

    Config -. configuration .-> Candidate
    Config -. configuration .-> Job
    Config -. configuration .-> Application
    Config -. configuration .-> Meeting
    Config -. configuration .-> Notification

    Application -->|HTTP Feign| Candidate
    Application -->|HTTP Feign| Job

    Broker[RabbitMQ]
    Application -->|ApplicationSubmitted| Broker
    Application -->|ApplicationStatusChanged| Broker
    Meeting -->|InterviewScheduled| Broker
    Broker --> Meeting
    Broker --> Notification
```

## 9. Frontieres a refuser

- cinq services par table candidate/address/job/category/application ;
- appels REST en cascade pour construire toutes les vues ;
- partage d'une base entre plusieurs microservices ;
- traitement synchrone des e-mails ;
- Couplage d'Interview et Notification dans Candidature ;
- dependance forte sur des identifiants d'autres domaines sans contrat stable.

## 10. Strategie de migration

1. Extraire le service Job.
2. Extraire le service Candidate.
3. Extraire Candidature et remplacer les relations JPA par des identifiants.
4. Introduire Eureka, la Gateway et le Config Server.
5. Ajouter RabbitMQ pour les evenements.
6. Ajouter Meeting et Notification.
7. Rediriger progressivement les clients via la Gateway.
8. Retirer le monolithe apres validation des contrats et des echanges.

## 11. Critères d'acceptation de la conception

- chaque service est proprietaire de ses donnees ;
- chaque service a des responsabilites metier compréhensibles ;
- les appels synchrones sont limites aux consultations immediatement nécessaires ;
- les notifications ne bloquent jamais la candidature ;
- les evenements sont nommes au passe ;
- les plateformes Node.js et Python peuvent choisir leurs propres stacks ;
- un incident local n'entraine pas l'arret total ;
- la Gateway fournit un seul point d'entree aux clients.
