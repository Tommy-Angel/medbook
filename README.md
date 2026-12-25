# MedBook

API REST de gestion des rendez-vous médicaux (Projet 5, module DevOps, Info5 UPF 2026-2027, Pr. Boukil).

MedBook gère les spécialités, les médecins, les patients et les rendez-vous. L'API refuse les doubles réservations (côté médecin et côté patient), les créneaux hors horaires d'ouverture et les dates passées. Toute la chaîne est automatisée : tests unitaires, tests d'intégration sur un vrai PostgreSQL, collection Newman, image Docker scannée par Trivy, déploiement Docker Compose puis Minikube.

**Groupe 1 :** Bourass Ahmed, Lekbach Sohaib, Tarchoun Sami, Namir Adam, HIMMI Mohamed

## Stack

| Domaine | Outils |
|---|---|
| API | Java 21, Spring Boot 3.3, Spring Data JPA, Bean Validation |
| Base | PostgreSQL 16 |
| Tests | JUnit 5, Mockito, AssertJ, MockMvc, Testcontainers, Postman/Newman |
| Qualité | JaCoCo (seuil 70 % sur `service`), Checkstyle |
| Conteneurs | Docker multi-stage, Docker Compose |
| Orchestration | Minikube, kubectl |
| CI/CD | GitHub Actions, Trivy, Docker Hub |
| Supervision | Actuator, Prometheus, Grafana |

## Modèle de données

```mermaid
erDiagram
    SPECIALITE ||--o{ MEDECIN : regroupe
    MEDECIN ||--o{ RENDEZ_VOUS : consulte
    PATIENT ||--o{ RENDEZ_VOUS : reserve

    SPECIALITE {
        bigint id PK
        varchar code UK
        varchar libelle
    }
    MEDECIN {
        bigint id PK
        varchar nom
        varchar prenom
        varchar email UK
        varchar telephone
        bigint specialite_id FK
    }
    PATIENT {
        bigint id PK
        varchar nom
        varchar prenom
        varchar cin UK
        varchar email UK
        date date_naissance
    }
    RENDEZ_VOUS {
        bigint id PK
        bigint medecin_id FK
        bigint patient_id FK
        timestamp date_heure
        int duree_minutes
        varchar statut
        varchar motif_annulation
    }
```

## Règles métier

- Le cabinet ouvre de 08:00 à 18:00 et ferme le dimanche (modifiable dans `application.yml`, `medbook.horaires`).
- Un rendez-vous commence sur un multiple de 15 minutes et dure de 15 à 120 minutes, par pas de 15.
- Un médecin ne peut pas avoir deux rendez-vous planifiés qui se chevauchent. Un patient non plus, même chez deux médecins différents.
- On ne réserve pas dans le passé. Seul un rendez-vous `PLANIFIE` peut être reporté, annulé ou terminé. L'annulation demande un motif.
- Un rendez-vous annulé libère son créneau.
- Email et CIN uniques pour les patients, email unique pour les médecins, code unique pour les spécialités.

## Interface web

Deux côtés, servis par Spring Boot depuis `src/main/resources/static`, en HTML, CSS et JavaScript sans framework :

- http://localhost:8080/ : site des patients. Spécialité, horaire libre, coordonnées, puis suivi et annulation de ses rendez-vous.
- http://localhost:8080/cabinet.html : agenda du cabinet, médecins, patients. Il se met à jour toutes les 5 secondes, une réservation faite par un patient y apparaît toute seule.

L'interface n'a aucune règle métier à elle, elle appelle la même API que Swagger et affiche ses refus. Limite connue : il n'y a pas de connexion, le patient est reconnu par son CIN et sa date de naissance.

- Un clic sur un espace libre réserve, un glisser-déposer reporte le rendez-vous.
- La frise du haut a une colonne par quart d'heure : une étoile s'allume, dans la couleur de la spécialité, pour chaque médecin occupé.
- Couleurs et motif repris des émaux et du zellige de Fès.
- `MEDBOOK_DEMO=true` remplit un cabinet fictif pour les démonstrations (`DonneesDemo`).

Polices Reem Kufi et Hanken Grotesk, licence OFL, copiées dans `static/fonts`.

## Endpoints principaux

Documentation interactive : http://localhost:8080/swagger-ui.html

| Méthode | URL | Rôle |
|---|---|---|
| GET/POST | `/api/specialites` | lister / créer |
| GET/POST | `/api/medecins?nom=&specialite=` | filtrer / créer |
| GET | `/api/medecins/{id}/planning?date=2031-03-03` | planning journalier |
| GET/POST | `/api/patients?q=` | rechercher (nom, prénom, CIN) / créer |
| POST | `/api/rendez-vous` | réserver |
| GET | `/api/rendez-vous?medecinId=&patientId=&specialite=&date=&statut=` | filtres combinés |
| PATCH | `/api/rendez-vous/{id}/report` | reporter |
| PATCH | `/api/rendez-vous/{id}/annulation` | annuler avec motif |
| PATCH | `/api/rendez-vous/{id}/terminer` | clôturer |
| PUT/DELETE | `/api/{ressource}/{id}` | modifier / supprimer |

Codes renvoyés par `GlobalExceptionHandler` : 400 (validation, règle métier), 404, 409 (conflit, doublon), 500.

```json
{
  "timestamp": "2026-12-22T10:12:03",
  "status": 409,
  "error": "Conflict",
  "message": "Le medecin a deja un rendez-vous de 09:00 a 09:30",
  "path": "/api/rendez-vous"
}
```

## Lancer en local

Prérequis : JDK 21, Maven 3.9, Docker.

```bash
cp .env.example .env          # puis changer le mot de passe
docker compose up -d --build
curl http://localhost:8080/actuator/health
```

Sans Docker pour l'API (PostgreSQL local sur 5432) :

```bash
mvn spring-boot:run
```

## Tests

```bash
mvn test        # checkstyle + tests unitaires + rapport et seuil JaCoCo
mvn verify      # + tests d'integration (*IT) avec Testcontainers, Docker doit tourner
```

Rapport de couverture : `target/site/jacoco/index.html`.

| Niveau | Classes | Ce qui est vérifié |
|---|---|---|
| Unitaires | `CreneauPolicyTest`, `RendezVousServiceTest`, `MedecinServiceTest`, `PatientServiceTest`, `SpecialiteServiceTest` | horaires, chevauchements, cycle de vie, unicité, mocks Mockito |
| Intégration | `RepositoryIT`, `RendezVousApiIT` | requêtes JPQL et Specifications, contraintes SQL, codes HTTP et JSON sur PostgreSQL 16 |
| API (E2E) | `postman/medbook.postman_collection.json` | création, lecture, double réservation, report, recherche, annulation, suppression |
| Fumée | job CI `compose-smoke` et `k8s-smoke` | `/actuator/health` + collection Newman après déploiement |

Newman à la main :

```bash
npx newman run postman/medbook.postman_collection.json -e postman/local.postman_environment.json
```

## Docker

- `Dockerfile` multi-stage : `maven:3.9-eclipse-temurin-21` compile et lance les tests unitaires, puis `eclipse-temurin:21-jre-alpine` exécute le jar avec l'utilisateur non-root `medbook`.
- `compose.yaml` : l'API attend que PostgreSQL soit `healthy`, les données sont dans le volume nommé `medbook-data`.

Persistance :

```bash
docker compose down        # sans -v
docker compose up -d
curl http://localhost:8080/api/patients   # les patients sont toujours la
```

Sous Windows, `demo_compose.bat` rejoue cette démo de persistance puis deux pannes (mauvais mot de passe, port 8080 pris).

Supervision : `docker compose --profile monitoring up -d`, Prometheus sur :9090. Grafana est sur http://localhost:3000/d/medbook, la source de donnees et le tableau de bord sont charges automatiquement depuis `monitoring/grafana`.

## Kubernetes (Minikube)

```bash
minikube start --cpus=2 --memory=4096
docker build -t medbook-api:v1 .
minikube image load medbook-api:v1     # minikube recent = containerd, docker-env ne marche plus

kubectl apply -f kubernetes/namespace.yaml
kubectl apply -f kubernetes/
kubectl -n medbook-ns get all
minikube service medbook-api -n medbook-ns --url
```

| Manifeste | Contenu |
|---|---|
| `namespace.yaml` | namespace `medbook-ns` |
| `configmap.yaml` | profil Spring, URL JDBC, nom de base, logs |
| `secret.yaml` | utilisateur et mot de passe PostgreSQL en Base64 |
| `postgres-statefulset.yaml` / `postgres-service.yaml` | PostgreSQL + PVC 1 Gi, service headless |
| `deployment.yaml` | 2 réplicas, limites CPU/RAM, probes sur `/actuator/health/*` |
| `service.yaml` | NodePort 30080 |

Sous Windows, `demo_k8s.bat` enchaîne toutes les démos ci-dessous et garde la sortie dans `logs_demo/`.

Démos :

```bash
kubectl -n medbook-ns scale deployment medbook-api --replicas=3
kubectl -n medbook-ns delete pod postgres-0          # les donnees restent grace au PVC
docker build --build-arg APP_VERSION=2.0.0 -t medbook-api:v2 . && minikube image load medbook-api:v2
kubectl -n medbook-ns set image deployment/medbook-api api=medbook-api:v2
kubectl -n medbook-ns rollout status deployment/medbook-api
kubectl -n medbook-ns rollout undo deployment/medbook-api
```

Base64 n'est pas du chiffrement : n'importe qui avec `kubectl get secret -o yaml` relit le mot de passe. Le chiffrement au repos se configure côté etcd (`EncryptionConfiguration`), ou on passe par Sealed Secrets / Vault.

## Pipeline CI/CD

`.github/workflows/ci.yml`, lancé à chaque push et pull request :

1. `unit-tests` : `mvn clean test`, Checkstyle, JUnit, JaCoCo (échec sous 70 %)
2. `integration-tests` : tests `*IT` avec Testcontainers
3. `docker` : build, scan Trivy (bloque sur CRITICAL, exceptions justifiees dans `.trivyignore`), push Docker Hub (tag du commit sur `develop` et `main`, tag de version et `latest` sur `main` seulement)
4. `compose-smoke` : `docker compose up`, attente du health, collection Newman
5. `k8s-smoke` : Minikube dans le runner, `minikube image load`, `kubectl apply`, Newman contre le NodePort

Secrets GitHub à créer : `DOCKERHUB_USERNAME`, `DOCKERHUB_TOKEN`.

## Workflow Git

- `main` = production, `develop` = intégration, une branche `feature/MED-xx-...` ou `fix/MED-xx-...` par ticket.
- Commits au format Conventional Commits (`feat:`, `fix:`, `test:`, `ci:`, `docs:`).
- Merge dans `develop` uniquement par Pull Request relue par un autre membre, checks CI verts.

Le backlog et le suivi des incidents sont dans `docs/`.
