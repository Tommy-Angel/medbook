# Incidents simules

Chaque incident est rejoue pendant la demo. On note le symptome, ce que disent les logs et la correction.

## INC-1 : mauvais mot de passe PostgreSQL (Docker Compose)

Reproduction : on relance l'API avec un mot de passe different de celui de la base.

```bash
docker compose up -d
docker compose stop api
docker compose run --rm --no-deps -e SPRING_DATASOURCE_PASSWORD=faux api
docker compose logs postgres | tail
```

Logs attendus :

```
medbook-db   | FATAL:  password authentication failed for user "medbook"
medbook-api  | org.postgresql.util.PSQLException: FATAL: password authentication failed for user "medbook"
```

Cause : identifiants differents entre le conteneur PostgreSQL et l'API.
Correction : une seule source de verite, le fichier `.env`, utilise par les deux services. Si le volume a ete cree avec un ancien mot de passe, il faut `docker compose down -v` (PostgreSQL ne lit `POSTGRES_PASSWORD` qu'a l'initialisation du volume).

## INC-2 : port 8080 deja occupe

Symptome : `Bind for 0.0.0.0:8080 failed: port is already allocated`.
Diagnostic : `netstat -ano | findstr :8080` (Windows) ou `lsof -i :8080`.
Correction : liberer le port ou lancer avec `API_PORT=8081 docker compose up -d`.

## INC-3 : ImagePullBackOff sur Minikube

Symptome : `kubectl -n medbook-ns get pods` affiche `ImagePullBackOff` sur `medbook-api`.
Diagnostic : `kubectl -n medbook-ns describe pod <pod>` montre `Failed to pull image "medbook-api:v1"`.
Cause : l'image a ete construite dans le Docker de Windows et non dans celui de Minikube.
Correction : `minikube image load medbook-api:v1` (minikube 1.39 tourne sous containerd, `minikube docker-env` n'est plus fiable). `imagePullPolicy: IfNotPresent` evite d'aller chercher l'image sur Docker Hub.

## INC-4 : CrashLoopBackOff si le secret manque

Reproduction : `kubectl -n medbook-ns delete secret medbook-secret` puis `kubectl -n medbook-ns rollout restart deployment/medbook-api`.
Symptome : `CreateContainerConfigError` puis redemarrages.
Diagnostic : `kubectl -n medbook-ns describe pod` : `secret "medbook-secret" not found`.
Correction : `kubectl apply -f kubernetes/secret.yaml`.

## INC-5 : couverture sous le seuil

Symptome : le job `unit-tests` echoue avec `Rule violated for package ma.upf.info5.medbook.service: lines covered ratio is 0.6x, but expected minimum is 0.70`.
Correction : ajouter les tests manquants avant de rouvrir la Pull Request. La regle JaCoCo bloque le merge.

## Incidents reels rencontres pendant la mise en place de la CI

### INC-6 : Testcontainers ne trouve pas Docker sur le runner

Symptome (job `integration-tests`) :

```
UnixSocketClientProviderStrategy: failed with exception BadRequestException (Status 400:
{"message":"client version 1.32 is too old. Minimum supported API version is 1.40"})
```

Cause : Spring Boot 3.3 embarque Testcontainers 1.19, qui parle une API Docker trop ancienne pour Docker Engine 29 installe sur les runners.
Correction : `testcontainers.version` force a 1.21.4 dans le `pom.xml` et `api.version=1.44` dans `src/test/resources/docker-java.properties`.

### INC-7 : Trivy bloque l'image (9 CVE CRITICAL)

Symptome : le job `docker` echoue, Trivy liste 8 CVE critiques sur `tomcat-embed-core 10.1.31` (dont CVE-2025-24813) et une sur `spring-webmvc 6.1.14`.
Correction : `tomcat.version` force a 10.1.63 (la 10.1.58 indiquee par Trivy n'existe pas sur Maven Central, premier essai en echec). La CVE spring-webmvc n'a de correctif qu'en Spring Framework 7 : elle est acceptee et justifiee dans `.trivyignore`.

### INC-8 : Maven Central renvoie 429

Symptome : `Could not transfer artifact ... status code: 429, reason phrase: Too Many Requests` apres plusieurs push en parallele.
Correction : relance du job (`Re-run all jobs`). Le cache Maven de `setup-java` limite le probleme.

### INC-9 : build de l'image impossible dans minikube

Symptome : `failed to inspect pulled image moby/buildkit:buildx-stable-1: 404 page not found` apres `eval $(minikube docker-env)`.
Cause : minikube 1.39 utilise containerd, `docker-env` est experimental avec ce runtime.
Correction : construire sur le runner puis `minikube image load medbook-api:v1`.


### INC-10 : Trivy bloque une image qui passait la veille

Symptome : le job `docker` echoue sur `develop` avec CVE-2026-59313 (`spring-webmvc 6.1.14`), alors que le code de l'application n'a pas change.
Cause : la base de vulnerabilites de Trivy est mise a jour en continu, la CVE y est apparue ou a change de severite entre deux executions.
Analyse : la faille touche les flux Server-Sent Events du framework fonctionnel de Spring MVC. Une recherche dans `src/main` ne trouve ni `RouterFunction` ni SSE, MedBook n'est pas concerne.
Correction : exception justifiee dans `.trivyignore`. La vraie correction serait de passer a Spring Boot 4.
