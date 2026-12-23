# Journal d'equipe

## Objectif collectif

Construire une architecture argumentee avant toute implementation.

## Informations de groupe

- Nombre de participants : équipe complete
- Date d'analyse : 11 décembre 2026
- Backend analyse : `awd-monolith`
- Atelier precedent : API REST JobBoard
- Decision finale : cinq microservices metiers, plus les composants d'infrastructure

## Trace des travaux

| Etape | Travail realise | Resultat |
|---|---|---|
| 1 | Exploration des packages candidat, job et candidature | Trois domaines separes dans le code, mais une base et des repositories communs |
| 2 | Lecture des entites JPA | Relations directes entre candidature, candidat et job |
| 3 | Lecture des services | Appels Java in-memory et lectures directes du repository application |
| 4 | Lecture du script SQL | Cinq tables partagees et contraintes FK |
| 5 | Lecture de Swagger | Ressources REST, sous-ressources, codes et schemas |
| 6 | Audit des nouvelles fonctions | Besoin d'evenements pour notifications et entretiens |
| 7 | Atelier DDD collectif | Domaines coeur, support et generique |
| 8 | Arbitrage du decoupage | Regroupement par responsabilite metier, pas par table |
| 9 | Confrontation des propositions | Refus du decoupage en cinq services par table |
| 10 | Validation finale | Architecture, communications et migration presentes |

## Repartition proposee

| Membre | Pilotage | Livrable |
|---|---|---|
| Membre 1 | Diagnostic monolithe | Limites, preuves et risques |
| Membre 2 | Domaine DDD | Sous-domaines, contextes et langage |
| Membre 3 | Services Candidate et Job | Bases, APIs et interactions |
| Membre 4 | Candidature | Etat, transactions et evenements |
| Membre 5 | Meeting et Notification | Communications asynchrones |

## Decisions prises

1. Ne pas creer un service par table.
2. Regrouper les offres et categories dans MS-Job.
3. Regrouper candidat et adresse dans MS-Candidate.
4. Creer MS-Candidature avec des identifiants et sans relation JPA transverse.
5. Extraire Meeting et Notification comme services autonomes.
6. Utiliser HTTP seulement pour les consultations bloquantes.
7. Utiliser RabbitMQ pour les evenements metier inter-domaines.
8. Ajouter Gateway, Eureka et Config Server comme composants d'infrastructure.
9. Utiliser une base de donnees distincte par service.

## Critères utilisés pour chaque decision

- Le service doit avoir une responsabilite metier identifiable.
- Le service doit pouvoir posseder ses donnees.
- Le service doit avoir une raison technique de deploiement ou d'echelle independante.
- Le service ne doit pas introduire d'appels reseau inutiles.
- Un evenement est prefere quand l'effet est destine a plusieurs consommateurs.
- Une API synchrone est retenue uniquement pour une validation necessaire immediatement.
- Les choix doivent permettre des equipes Java, Node.js et Python distinctes.

## Points de désaccord et arbitrages

| Proposition initiale | Risque | Decision finale |
|---|---|---|
| Un service par table | Appels reseau nombreux | Cinq contextes metiers autonomes |
| Candidature envoie directement les e-mails | Couplage fort et latence | Event application puis Notification |
| Candidature appelle Meeting en HTTP | Couplage opérationnel | Evenement InterviewScheduled |
| Meeting partage la base Candidature | Frontiere brouillee | Base meeting_db propre |
| Eureka seul suffit pour la securite | Mauvaise securisation des clients | Gateway et JWT |

## Risques residuels

- cohérence eventuale entre Candidature, Meeting et Notification ;
- complexité opérationnelle RabbitMQ, Eureka et Gateway ;
- duplication minimale de données de reference ;
- besoin de versionnement des evenements ;
- gestion des messages en double et des retours en erreur.
