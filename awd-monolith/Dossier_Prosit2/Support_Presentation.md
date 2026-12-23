# Support de presentation - Prosit 2

---

## 1. Contexte

- TalentConnect utilise un backend JobBoard monolithique.
- Quatre equipes de developpement.
- Trois clients : Web, Mobile, Desktop.
- Deux nouvelles fonctions : entretiens et notifications.
- Objectif : concevoir une architecture avant implementation.

---

## 2. Pourquoi le monolithe pose problème

- une seule base `awd_db` ;
- un seul processus sur le port 8080 ;
- une seule transaction couvrant candidat, job et candidature ;
- repercussion globale des changements de schema ;
- mise a l'echelle globale ;
- redemarrage complet en cas de correction.

Preuves principales :

- trois packages Java partagent des repositories ;
- `Application` possede des relations JPA vers `Candidate` et `Job` ;
- les suppressions candidate/job lisent directement la table application ;
- la recherche d'offres declenche une copie complete de l'application.

---

## 3. Domaines identifies

**Coeur**

- Offres
- Candidatures
- Entretiens

**Support**

- Candidats
- Recruteurs

**Generique**

- Notifications
- Identite

---

## 4. Microservices proposes

1. MS-Candidate
2. MS-Job
3. MS-Candidature
4. MS-Meeting
5. MS-Notification

Chaque service possède sa base et ses responsabilités métier.

---

## 5. Architecture cible

```mermaid
flowchart LR
    Clients[Web / Mobile / Desktop] --> Gateway[API Gateway]
    Gateway --> Candidate[MS-Candidate]
    Gateway --> Job[MS-Job]
    Gateway --> Application[MS-Candidature]
    Gateway --> Meeting[MS-Meeting]
    Gateway --> Notification[MS-Notification]

    Candidate --> CDB[(candidate_db)]
    Job --> JDB[(job_db)]
    Application --> ADB[(candidature_db)]
    Meeting --> MDB[(meeting_db)]
    Notification --> NDB[(notification_db)]

    Application -->|HTTP Feign| Candidate
    Application -->|HTTP Feign| Job

    Application -->|ApplicationSubmitted| Broker[RabbitMQ]
    Application -->|ApplicationStatusChanged| Broker
    Meeting -->|InterviewScheduled| Broker
    Broker --> Meeting
    Broker --> Notification
```

---

## 6. Synchrone ou asynchrone

**Synchrone**

- candidature -> candidat : existe-t-il ?
- candidature -> job : disponible ?

**Asynchrone**

- candidature soumise ;
- statut modifie ;
- entretien planifie ;
- notification envoyée.

Justification : aucun serveur de messagerie ne doit bloquer une candidature.

---

## 7. Context Map

- Candidate / Candidature : Customer-Supplier.
- Job / Candidature : Customer-Supplier.
- Candidature / Notification : evenements publies vers Consumer.
- Meeting / Notification : evenements publies vers Consumer.
- Identite : sous-domaine transverse.

---

## 8. Consequences

- scalabilité independante ;
- choix technologiques differencies ;
- bases autonomes ;
- coherence eventuale ;
- besoin d'observabilité ;
- gestion des pannes dans chaque service ;
- evolution par contrats.

---

## 9. Strategie de migration

1. Extraire Job.
2. Extraire Candidate.
3. Extraire Candidature.
4. Ajouter Eureka et Gateway.
5. Introduire RabbitMQ.
6. Ajouter Meeting.
7. Ajouter Notification.
8. Retirer le monolithe.

---

## 10. Conclusion

Le decoupage retenu est organise autour des domaines,
pas autour des tables.

Il evite :

- les appels HTTP excessifs ;
- les bases partagees ;
- les transactions globales ;
- les notifications bloquantes ;
- un monolithe distribue.
