# Prosit 2 - JobBoard vers les microservices

**Module :** Applications Web Distribuees - Annee universitaire 2026-2027

**Contexte :** conception de la migration du backend JobBoard monolithique vers une architecture de microservices.

**Livrable :** dossier collectif de conception, presentation et journal d'equipe.

**Etat :** aucune implementation n'est demandee ni realisee.

## Equipe

Les identifiants suivants sont des roles a remplacer par les noms du groupe avant le depot :

| Nom | Role dans le prosit |
|---|---|
| Membre A | Diagnostic du monolithe |
| Membre B | Domain-Driven Design et sous-domaines |
| Membre C | Contextes bornes et Context Map |
| Membre D | Decoupage des microservices |
| Membre E | Communications, resilence et infrastructure |

## Documents

1. [Dossier de conception](Dossier_Conception.md) - preuve, diagnostic, DDD, services, architecture et migration.
2. [Carte de contextes](Context_Map.md) - relations entre les contextes bornes.
3. [Journal d'equipe](Journal_Equipe.md) - repartition, arbitrages et decisions collectives.
4. [Support de presentation Markdown](Support_Presentation.md) - sequence de soutenance.
5. [Support de presentation PowerPoint](Support_Presentation_Prosit2.pptx) - support pret pour la soutenance.
6. [Preuves de l'audit](Preuves_Audit.md) - observations du backend et liens avec les limites identifiees.
7. [Fiche finale](Fiche_Synthese.md) - reponses courtes aux exigences du livrable.

## Validation du dossier

- Tous les mots-cles demandes sont definis.
- Une problematique est formulee.
- Les contraintes des acteurs sont explicitees.
- Les limites du monolithe sont prouvees par le code et le comportement observe.
- Les sous-domaines sont classes et justifies.
- Les microservices disposent d'une responsabilite, d'une base, d'un contrat REST et d'evenements.
- Les choix synchrones et asynchrones sont argumentes.
- Une architecture cible complete est presentee.
- Aucun decoupage arbitraire par table n'est retenu.

## Sources analysees

- Enonce du Prosit 2.
- Backend monolithique Spring Boot 3.5.6.
- Base `awd_db` du script SQL fourni.
- Swagger UI et OpenAPI.
- Contrat REST teste lors du Prosit 1.
- Archive du code source fournie par l'enseignante.
