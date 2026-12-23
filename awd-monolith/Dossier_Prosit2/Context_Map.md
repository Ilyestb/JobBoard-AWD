# Context Map - JobBoard

## Relations

```mermaid
flowchart LR
    Candidate[Candidate]
    Job[Job]
    Application[Candidature]
    Meeting[Meeting]
    Notification[Notification]
    Identity[Identite]

    Application -->|Customer/Supplier - soumettre et verifier| Candidate
    Application -->|Customer/Supplier - verifier disponibilite| Job
    Meeting -->|Customer/Supplier - creer un entretien| Application
    Meeting -->|Published Language - ApplicationSubmitted| Application
    Notification -->|Conformist - consomme les evenements| Application
    Notification -->|Conformist - consomme les evenements| Meeting
    Identity -->|Shared Identity| Candidate
    Identity -->|Shared Identity| Application
```

## Lecture

- **Customer/Supplier** : Application est consommateur des API Candidate et Job.
- **Published Language** : les evenements publiés ont un format stable et versionnable.
- **Conformist** : Notification adopte les evenements de ses producteurs.
- **Anti-Corruption Layer** : si un service externe utilise un vocabulaire different,
  il faut ajouter une traduction dans le consommateur.

Les relations ne doivent pas être bidirectionnelles en HTTP.
Les evenements evitent les appels bidirectionnels entre Candidature, Meeting et Notification.

## Inventaire detaille des relations

| Contexte amont | Contexte aval | Relation | Contrat | Sens |
|---|---|---|---|---|
| Candidature | Candidat | Customer/Supplier | `GET /api/candidates/{id}` | Synchrone |
| Candidature | Job | Customer/Supplier | `GET /api/jobs/{id}` | Synchrone |
| Candidature | Notification | Published Language | `ApplicationSubmitted`, `ApplicationStatusChanged` | Asynchrone |
| Candidature | Meeting | Published Language | `ApplicationStatusChanged` | Asynchrone |
| Meeting | Candidature | Customer/Supplier | `ApplicationStatusChanged` | Consommation asynchrone |
| Meeting | Notification | Published Language | `InterviewScheduled`, `InterviewCancelled` | Asynchrone |
| Identite | Candidat | Shared Kernel a eviter | JWT et sujet utilisateur | Transversal |
| Identite | Candidature | Conformist | JWT et autorisations | Synchrone a la Gateway |

## Proprietaires des donnees

| Context | Donnees possedees | Identifiants externes conservés |
|---|---|---|
| Candidat | prénom, nom, email, adresse | aucun identifiant métier transverse |
| Job | nom, description, disponibilité, date, catégorie | categoryId interne |
| Candidature | motivation, date, statut | candidateId, jobId |
| Meeting | candidat, recruteur, créneau, statut | applicationId, candidateId, recruiterId |
| Notification | destinataire, canal, template, statut d'envoi | applicationId ou interviewId |

## Règles DDD

- Chaque contexte publie son propre langage.
- Aucun autre contexte ne manipule directement les entites JPA du contexte propriétaire.
- Les identifiants externes sont tolérés en tant que références, pas en tant que jointures.
- Les erreurs HTTP ne sont utilisées que pour des consultations synchrones fiables.
- Les evenements sont immuables ou enregistrees avec une version.
- Les clients ne communiquent pas directement avec les bases des microservices.
