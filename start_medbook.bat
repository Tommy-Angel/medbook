@echo off
title MedBook - demarrage
cd /d %~dp0
echo Attente de Docker Desktop...
:docker
docker info >nul 2>&1 || (timeout /t 3 /nobreak >nul & goto docker)
echo Construction de l'image et demarrage de PostgreSQL + API (premiere fois : 3 a 5 minutes)...
docker compose up -d --build
echo Attente que l'API reponde...
:health
curl -s http://localhost:8080/actuator/health | findstr UP >nul || (timeout /t 3 /nobreak >nul & goto health)
echo.
echo MedBook tourne : http://localhost:8080/swagger-ui.html
docker compose ps
start http://localhost:8080/swagger-ui.html
pause
