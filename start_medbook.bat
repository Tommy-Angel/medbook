@echo off
title MedBook - demarrage
cd /d %~dp0
docker info >nul 2>&1 && goto docker
echo Docker Desktop est ferme, je l'ouvre...
if exist "%LOCALAPPDATA%\Programs\DockerDesktop\Docker Desktop.exe" start "" "%LOCALAPPDATA%\Programs\DockerDesktop\Docker Desktop.exe"
if exist "%ProgramFiles%\Docker\Docker\Docker Desktop.exe" start "" "%ProgramFiles%\Docker\Docker\Docker Desktop.exe"
echo Attente de Docker Desktop, environ 1 minute...
:docker
docker info >nul 2>&1 || (timeout /t 3 /nobreak >nul & goto docker)
echo Construction de l'image et demarrage de PostgreSQL, de l'API, de Prometheus et de Grafana (premiere fois : 3 a 5 minutes)...
rem cabinet fictif pour la demo
set MEDBOOK_DEMO=true
docker compose --profile monitoring up -d --build
echo Attente que l'API reponde...
:health
curl -s http://localhost:8080/actuator/health | findstr UP >nul || (timeout /t 3 /nobreak >nul & goto health)
echo.
echo Site des patients : http://localhost:8080/
echo Espace cabinet    : http://localhost:8080/cabinet.html
echo Swagger           : http://localhost:8080/swagger-ui.html
echo Tableau de bord : http://localhost:3000/d/medbook
docker compose ps
start http://localhost:8080/cabinet.html
start http://localhost:8080/
pause
