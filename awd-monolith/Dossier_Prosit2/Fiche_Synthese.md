# Fiche synthese du Prosit 2

## Problematique

Comment découper JobBoard en microservices autonomes et cohérents avec les domaines métier, sans créer un monolithe distribué ?

## Contraintes

- Quatre équipes de développement.
- Mise à l'échelle indépendante des offres.
- Changements de schema sans impact sur les autres domaines.
- Java, Node.js et Python peuvent coexister.
- Les notifications ne doivent pas bloquer une candidature.
- Les clients doivent conserver un point d'entrée unique.
- Les bases doivent être isolées.

## Diagnostic retenu

Le monolithe est cohérent fonctionnellement mais présente un couplage de déploiement, de données et d'évolutions.
Les preuves principales sont le port unique, la base unique, les relations JPA transverses, les appels Java en mémoire
et les lectures croisées des repositories.

## Domaines retenus

| Sous-domaine | Type | Justification |
|---|---|---|
| Offres | Coeur | Différenciateur central de la plateforme |
| Candidatures | Coeur | Processus métier essentiel |
| Entretiens | Coeur | Nouvelle fonctionnalité métier attendue |
| Candidats | Support | Nécessaire mais pas directement différenciant |
| Recruteurs | Support | Gestion des acteurs du recrutement |
| Notifications | Generique | Transport standard, variable par canal |
| Identite | Generique | Fonction transverse standard |

## Microservices

| Microservice | Responsabilite | Base |
|---|---|---|
| MS-Candidate | Candidats et adresses | candidate_db |
| MS-Job | Offres et categories | job_db |
| MS-Candidature | Candidatures et statuts | candidature_db |
| MS-Meeting | Entretien et creneaux | meeting_db |
| MS-Notification | E-mail, SMS, push | notification_db |

## Communications

### Synchrone

- Candidature -> Candidate : existence du candidat.
- Candidature -> Job : existence et disponibilité de l'offre.

### Asynchrone

- Candidature -> Broker : `ApplicationSubmitted`.
- Candidature -> Broker : `ApplicationStatusChanged`.
- Candidature -> Broker : `ApplicationWithdrawn`.
- Meeting -> Broker : `InterviewScheduled`.
- Notification <- Broker : tous les evenements qui déclenchent une notification.

## Risques de la solution

- Cohérence éventuelle.
- Retransmission des événements.
- Ordonnancement des notifications.
- Disponibilité d'Eureka, Gateway, Config Server et RabbitMQ.
- Gestion des identifiants distribués.
- Sécurité entre les services.

## Regles de qualité

- Une base par service.
- Pas d' appels DB transverses.
- Pas de notification synchrone dans la candidature.
- Timeouts, retries et circuit breaker.
- Événements versionnés.
- Observabilité centralisée.
- Déploiement indépendant.

## Choix rejetés

Le decoupage `candidate`, `address`, `job`, `category`, `application` est rejeté :

- trop de services ;
- trop d'appels réseau ;
- aucune autonomie métier suffisante ;
- risque de monolithe distribue ;
- difficulté à garantir une cohérence stable.
