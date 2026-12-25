# API Gateway - atelier du chapitre 5

La Gateway Spring Cloud écoute sur le port `8085`. Elle expose des URL courtes et
les route vers le service découvert dans Eureka sous le nom `awd-monolith`.
Les trois domaines de l'atelier sont des modules du monolithe actuel, pas trois
instances Candidat/Job/Candidature indépendantes.

## Démarrage avec Eureka

Lancer chaque commande dans un terminal PowerShell séparé, depuis la racine du dépôt.

1. Démarrer Eureka :

   ```powershell
   Set-Location 'C:\Users\INFOKOM\matiere micro\BackEndRestFul_SpringBoot\eureka-server'
   mvn spring-boot:run
   ```

2. Démarrer le monolithe avec une URL OpenAPI qui passe par la Gateway :

   ```powershell
   Set-Location 'C:\Users\INFOKOM\matiere micro\BackEndRestFul_SpringBoot\awd-monolith'
   mvn spring-boot:run "-Dspring-boot.run.arguments=--awd.api.server-url=http://localhost:8085"
   ```

3. Démarrer la Gateway :

   ```powershell
   Set-Location 'C:\Users\INFOKOM\matiere micro\BackEndRestFul_SpringBoot\api-gateway'
   mvn spring-boot:run
   ```

Vérifier l'enregistrement de `AWD-MONOLITH` et `API-GATEWAY` sur
http://localhost:8761. La Gateway est disponible sur http://localhost:8085.

## Routes exposées

| Route Gateway | Route du monolithe |
|---|---|
| `/candidat/**` | `/api/candidates/**` |
| `/jobs/**` | `/api/jobs/**` |
| `/candidature/**` | `/api/applications/**` |
| `/addresses/**` | `/api/addresses/**` |
| `/categories/**` | `/api/categories/**` |
| `/api/**` | Même chemin transmis au monolithe (nécessaire à Swagger « Try it out ») |

Exemples : `GET http://localhost:8085/candidat`,
`GET http://localhost:8085/jobs` et `GET http://localhost:8085/candidature`.
Les paramètres de requête et les corps JSON sont transmis au contrôleur existant.

Swagger unifié : http://localhost:8085/swagger-ui.html. La liste propose les
documents Candidat, Job et Candidature, récupérés via Eureka depuis les groupes
OpenAPI du monolithe. Les routes Swagger de l'atelier sont conservées sous
`/candidat`, `/jobs` et `/candidature`, mais restent des préfixes vers une seule
application et ne constituent pas une séparation en microservices.

## Sécurité Keycloak

La Gateway et le monolithe valident les JWT émis par Keycloak. Le monolithe est
également protégé pour empêcher un accès direct non authentifié sur le port
8080. Les valeurs par défaut suivent l'atelier : realm `JobBoardKeycloack`,
client `gateway`, Keycloak sur `http://localhost:8089`.

Dans Keycloak, créer les rôles client `user` et `admin` pour `gateway`, puis
attribuer `admin` à `ahmed` et `user` à `amine`. Pour tester les utilisateurs
dans Postman, activer Direct Access Grants; pour obtenir un jeton de service,
activer l'authentification client et le compte de service. Ne pas partager ni
committer le secret du client.

Dans chaque terminal PowerShell servant à lancer un service Spring, définir les
paramètres avant son démarrage :

```powershell
$env:KEYCLOAK_ISSUER_URI = "http://localhost:8089/realms/JobBoardKeycloack"
$env:KEYCLOAK_CLIENT_ID = "gateway"
```

Le JWKS est dérivé de l'issuer par défaut. Si Keycloak est ailleurs, adapter
`KEYCLOAK_ISSUER_URI`; si son endpoint JWKS est différent, définir également
`KEYCLOAK_JWK_SET_URI`.

Les appels API sans jeton valide reçoivent `401`. Sur les routes candidat,
`GET /candidat` et `GET /candidat/{id}` sont accessibles aux rôles `user` et
`admin`; les autres opérations candidat et les écritures d'adresses sont
réservées à `admin` (`403` pour un utilisateur authentifié sans le rôle requis).
Les autres routes API
nécessitent un jeton valide. Swagger, les documents OpenAPI et les endpoints
Actuator de santé/information restent publics.

Dans Postman, récupérer un access token au token endpoint du realm, puis
envoyer `Authorization: Bearer <access_token>` à la Gateway sur le port 8085.
Le même jeton doit être envoyé si l'API est appelée directement sur le port
8080.
Swagger UI affiche le bouton **Authorize** : y coller l'access token pour
utiliser **Try it out** sur les routes protégées.

Pour les tests de rôles du cours, utiliser un token d'utilisateur :
`POST http://localhost:8089/realms/JobBoardKeycloack/protocol/openid-connect/token`
avec `grant_type=password`, `client_id=gateway`, le secret client, le nom
d'utilisateur et son mot de passe (Direct Access Grants doit être activé).
Le token Client Credentials n'a pas le rôle `user`/`admin`; il ne peut donc
pas lire ou modifier les candidats et adresses. Ce flux d'identifiants est
réservé à la démonstration pédagogique, pas à une application utilisateur en
production.

Pour tester les routes statiques sur `localhost:8080` sans découverte Eureka,
arrêter la Gateway puis la démarrer avec le profil `static` :

```powershell
mvn spring-boot:run "-Dspring-boot.run.profiles=static"
```

## Load balancing

Spring Cloud LoadBalancer utilise **Round Robin** par défaut. La configuration
`MonolithRandomLoadBalancerConfiguration` remplace ce comportement par
**Random** pour `awd-monolith` uniquement. Le niveau DEBUG du client LoadBalancer
est activé pour observer les instances retenues dans la console de la Gateway.

Avec une seule instance enregistrée, on ne peut pas démontrer une répartition.
Pour l'observer, construire le monolithe puis démarrer au moins une instance
supplémentaire sur un autre port, en gardant la même base et le même nom Eureka :

```powershell
Set-Location 'C:\Users\INFOKOM\matiere micro\BackEndRestFul_SpringBoot\awd-monolith'
mvn package
java -jar target\awd-monolith-0.0.1-SNAPSHOT.jar --server.port=8081 --awd.api.server-url=http://localhost:8085
```

Les appels candidats et jobs utilisent le même service Eureka `awd-monolith` :
le choix Random s'applique donc aux deux domaines, et non au seul domaine
Candidat comme il le ferait après une vraie extraction en microservices.

## Postman

Importer `postman\JobBoard-API-Gateway.postman_collection.json`, puis lancer
les trois requêtes GET. Elles utilisent la variable `gatewayUrl`, initialisée à
`http://localhost:8085`, et vérifient les réponses HTTP 200.

## Limite de l'architecture actuelle

Ce livrable réalise le routage, la découverte Eureka, l'interface Swagger
regroupée et la stratégie de répartition dans l'architecture disponible.
Il ne transforme pas le monolithe en services autonomes. Pour démontrer le
load balancing par service métier et avoir des routes `lb://CANDIDAT` et
`lb://JOB`, il faudra d'abord extraire ces domaines en applications Spring Boot
distinctes et les enregistrer chacun sous leur propre identifiant Eureka.
