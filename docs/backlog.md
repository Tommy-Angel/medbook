# Backlog MedBook

Tickets repris dans Trello (colonnes A faire / En cours / En revue / Termine). Chaque ticket a sa branche `feature/MED-xx-...`.

| Ticket | Titre | Branche | Sprint |
|---|---|---|---|
| MED-1 | Initialiser le projet Spring Boot, Git et la CI de base | `feature/MED-1-init` | S1 |
| MED-2 | Entites Specialite, Medecin, Patient, RendezVous | `feature/MED-2-modele` | S1 |
| MED-3 | CRUD specialites et medecins avec validation | `feature/MED-3-crud-medecins` | S1 |
| MED-4 | CRUD patients (CIN et email uniques) | `feature/MED-4-crud-patients` | S1 |
| MED-5 | Reservation avec controle des horaires d'ouverture | `feature/MED-5-reservation` | S1 |
| MED-6 | Detection des conflits horaires medecin et patient | `feature/MED-6-conflits` | S1 |
| MED-7 | Report et annulation (motif obligatoire) | `feature/MED-7-report-annulation` | S2 |
| MED-8 | Planning journalier et filtres par specialite / date | `feature/MED-8-planning-filtres` | S2 |
| MED-9 | Gestion centralisee des erreurs (@RestControllerAdvice) | `feature/MED-9-erreurs` | S2 |
| MED-10 | Tests d'integration Testcontainers + collection Newman | `feature/MED-10-tests-integration` | S2 |
| MED-11 | Dockerfile multi-stage, compose, scan Trivy | `feature/MED-11-docker` | S2 |
| MED-12 | Manifestes Kubernetes, probes, PVC, secrets | `feature/MED-12-kubernetes` | S3 |
| MED-13 | Supervision Actuator / Prometheus / Grafana | `feature/MED-13-supervision` | S3 |
| MED-14 | Pipeline complet (deploiement + Newman post-deploiement) | `feature/MED-14-pipeline` | S3 |
