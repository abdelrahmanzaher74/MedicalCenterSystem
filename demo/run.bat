@echo off
rem Starts the demo on http://localhost:8080 with an in-memory database.
cd /d "%~dp0"
set "DB_URL=jdbc:h2:mem:medical;DB_CLOSE_DELAY=-1"
where java >nul 2>nul || (echo Java 17 or later is needed: https://adoptium.net & pause & exit /b 1)
echo Medical Center demo: open http://localhost:8080 and sign in with demo / Demo123
java -jar webapp-runner.jar --port 8080 medical-center.war
