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
Correction : `eval $(minikube docker-env)` puis rebuild, ou `minikube image load medbook-api:v1`. `imagePullPolicy: IfNotPresent` evite d'aller chercher l'image sur Docker Hub.

## INC-4 : CrashLoopBackOff si le secret manque

Reproduction : `kubectl -n medbook-ns delete secret medbook-secret` puis `kubectl -n medbook-ns rollout restart deployment/medbook-api`.
Symptome : `CreateContainerConfigError` puis redemarrages.
Diagnostic : `kubectl -n medbook-ns describe pod` : `secret "medbook-secret" not found`.
Correction : `kubectl apply -f kubernetes/secret.yaml`.

## INC-5 : couverture sous le seuil

Symptome : le job `unit-tests` echoue avec `Rule violated for package ma.upf.info5.medbook.service: lines covered ratio is 0.6x, but expected minimum is 0.70`.
Correction : ajouter les tests manquants avant de rouvrir la Pull Request. La regle JaCoCo bloque le merge.
