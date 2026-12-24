@echo off
rem Demo Docker Compose MedBook : persistance du volume puis deux pannes simulees
title MedBook - demo Compose
cd /d "%~dp0"
if not exist logs_demo mkdir logs_demo
set LOG=%~dp0logs_demo\demo_compose.log
echo Demo Compose, le detail est aussi dans logs_demo\demo_compose.log
call :tout > "%LOG%" 2>&1
type "%LOG%"
pause
exit /b

:tout
echo ##### 1. Persistance : temoin, docker compose down, up, relecture
docker compose up -d --wait
docker compose exec -T postgres sh -c "psql -U $POSTGRES_USER -d $POSTGRES_DB -c 'CREATE TABLE IF NOT EXISTS demo_persistance(info text)' -c 'TRUNCATE demo_persistance' -c 'INSERT INTO demo_persistance VALUES (now()::text)' -c 'SELECT * FROM demo_persistance' -c 'SELECT count(*) AS rendez_vous FROM rendez_vous'"
docker compose down
docker volume ls --filter name=medbook
docker compose up -d --wait
docker compose exec -T postgres sh -c "psql -U $POSTGRES_USER -d $POSTGRES_DB -c 'SELECT * FROM demo_persistance' -c 'SELECT count(*) AS rendez_vous FROM rendez_vous' -c 'DROP TABLE demo_persistance'"
echo ##### 2. Panne : mauvais mot de passe PostgreSQL
docker compose stop api
docker compose run --rm --no-deps -T -e SPRING_DATASOURCE_PASSWORD=faux api > logs_demo\api_faux.log 2>&1
echo Code de sortie de l'API : %errorlevel%
findstr /c:"password authentication failed" logs_demo\api_faux.log
echo --- logs PostgreSQL
docker compose logs --tail 4 postgres
echo --- correction : on relance avec le mot de passe du fichier .env
docker compose up -d --wait
echo ##### 3. Panne : port 8080 deja pris
docker run --rm -p 8080:8080 postgres:16-alpine true
echo ##### 4. Etat final
docker compose ps
curl -s http://localhost:8080/actuator/health
echo.
echo ##### FIN
exit /b 0
