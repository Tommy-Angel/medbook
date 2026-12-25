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
docker build -q --build-arg APP_VERSION=2.0.0 -t medbook-api:v2 . || exit /b 1
minikube image load medbook-api:v2
rem l'API sort du Service pendant la coupure de la base : on attend qu'elle soit de nouveau prete
ping -n 26 127.0.0.1 >nul
kubectl -n %NS% wait --for=condition=Ready pod -l app=medbook-api --timeout=180s
echo --- version avant
kubectl -n %NS% exec postgres-0 -- wget -qO- http://medbook-api/actuator/info
echo.
echo --- une requete par seconde pendant la mise a jour (logs_demo\sonde.log)
start "" /b kubectl -n %NS% exec postgres-0 -- sh -c "for i in $(seq 1 100); do wget -qO- -T 3 http://medbook-api/actuator/info || echo KO; echo; sleep 1; done; echo FINI" > logs_demo\sonde.log 2>&1
kubectl -n %NS% set image deployment/medbook-api api=medbook-api:v2
kubectl -n %NS% rollout status deployment/medbook-api --timeout=300s
kubectl -n %NS% get deployment medbook-api -o wide
echo --- version apres
kubectl -n %NS% exec postgres-0 -- wget -qO- http://medbook-api/actuator/info
echo.
:sonde
findstr /c:"FINI" logs_demo\sonde.log >nul || (ping -n 4 127.0.0.1 >nul & goto sonde)
echo --- sonde : reponses v1, reponses v2, echecs
type logs_demo\sonde.log | find /c "1.0.0"
type logs_demo\sonde.log | find /c "2.0.0"
type logs_demo\sonde.log | find /c "KO"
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
echo ##### 7. Pod en erreur : mauvais mot de passe (CrashLoopBackOff), lecture des logs
kubectl -n %NS% set env deployment/medbook-api SPRING_DATASOURCE_PASSWORD=faux
ping -n 91 127.0.0.1 >nul
kubectl -n %NS% get pods
for /f "delims=" %%p in ('kubectl -n %NS% get pods -l app^=medbook-api --sort-by^=.metadata.creationTimestamp -o name') do set POD=%%p
echo --- logs de %POD%
kubectl -n %NS% logs %POD% --previous --tail=400 | findstr /c:"password authentication failed"
kubectl -n %NS% rollout undo deployment/medbook-api
kubectl -n %NS% rollout status deployment/medbook-api --timeout=300s
kubectl -n %NS% scale deployment medbook-api --replicas=2
echo ##### 8. Etat final
kubectl -n %NS% get all
kubectl -n %NS% get pvc
echo ##### FIN
exit /b 0
