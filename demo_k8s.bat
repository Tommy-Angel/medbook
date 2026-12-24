@echo off
rem Demo Kubernetes MedBook : minikube.exe est attendu dans le PATH ou dans ..\outils
title MedBook - demo Kubernetes
cd /d "%~dp0"
set "PATH=%PATH%;%~dp0..\outils;C:\Program Files\Kubernetes\Minikube;%ProgramFiles%\Docker\Docker\resources\bin;%LOCALAPPDATA%\Programs\DockerDesktop\resources\bin;%LOCALAPPDATA%\Microsoft\WinGet\Links"
set NS=medbook-ns
set LOG=%~dp0logs_demo\demo_k8s.log
echo Demo Kubernetes, le detail est aussi dans logs_demo\demo_k8s.log
call :tout > "%LOG%" 2>&1
type "%LOG%"
pause
exit /b

:tout
echo ##### 0. Outils
where minikube || (echo ECHEC minikube introuvable & exit /b 1)
minikube version
where kubectl || echo kubectl absent du PATH
echo ##### 1. Cluster
minikube start --driver=docker --cpus=2 --memory=4096
if errorlevel 1 (echo ECHEC minikube start & exit /b 1)
kubectl config use-context minikube
echo ##### 2. Image v1 et deploiement
docker build -q -t medbook-api:v1 . || exit /b 1
minikube image load medbook-api:v1
kubectl apply -f kubernetes/namespace.yaml
kubectl apply -f kubernetes/
kubectl -n %NS% rollout status statefulset/postgres --timeout=240s
kubectl -n %NS% rollout status deployment/medbook-api --timeout=300s
kubectl -n %NS% get all
echo ##### 3. Montee en charge a 3 replicas
kubectl -n %NS% scale deployment medbook-api --replicas=3
kubectl -n %NS% rollout status deployment/medbook-api --timeout=300s
kubectl -n %NS% get pods
echo ##### 4. Persistance : on cree un temoin, on supprime le pod postgres-0, on relit
kubectl -n %NS% exec postgres-0 -- sh -c "psql -U $POSTGRES_USER -d $POSTGRES_DB -c 'CREATE TABLE IF NOT EXISTS demo_persistance(info text)' -c 'TRUNCATE demo_persistance' -c 'INSERT INTO demo_persistance VALUES (now()::text)' -c 'SELECT * FROM demo_persistance'"
kubectl -n %NS% delete pod postgres-0
kubectl -n %NS% rollout status statefulset/postgres --timeout=240s
kubectl -n %NS% wait --for=condition=Ready pod/postgres-0 --timeout=240s
kubectl -n %NS% exec postgres-0 -- sh -c "psql -U $POSTGRES_USER -d $POSTGRES_DB -c 'SELECT * FROM demo_persistance' -c 'SELECT count(*) AS specialites FROM specialite' -c 'DROP TABLE demo_persistance'"
echo ##### 5. Rolling update vers v2 puis retour en v1
docker tag medbook-api:v1 medbook-api:v2
minikube image load medbook-api:v2
kubectl -n %NS% set image deployment/medbook-api api=medbook-api:v2
kubectl -n %NS% rollout status deployment/medbook-api --timeout=300s
kubectl -n %NS% get deployment medbook-api -o wide
kubectl -n %NS% rollout undo deployment/medbook-api
kubectl -n %NS% rollout status deployment/medbook-api --timeout=300s
kubectl -n %NS% get deployment medbook-api -o wide
echo ##### 6. Pod en erreur : image inexistante
kubectl -n %NS% set image deployment/medbook-api api=medbook-api:inexistante
timeout /t 35 /nobreak >nul 2>&1 || ping -n 36 127.0.0.1 >nul
kubectl -n %NS% get pods
kubectl -n %NS% get events --field-selector type=Warning --sort-by=.lastTimestamp
kubectl -n %NS% rollout undo deployment/medbook-api
kubectl -n %NS% rollout status deployment/medbook-api --timeout=300s
kubectl -n %NS% scale deployment medbook-api --replicas=2
echo ##### 7. Etat final
kubectl -n %NS% get all
kubectl -n %NS% get pvc
echo ##### FIN
exit /b 0
