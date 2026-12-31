@echo off
rem Starts the site on http://localhost:8080 with made-up data in memory. Needs Java 17 or later.
cd /d "%~dp0site"
where java >nul 2>nul || (echo Java 17 or later is needed: https://adoptium.net & pause & exit /b 1)
echo Medical Center is starting. Open http://localhost:8080 in a moment
java -cp "WEB-INF\classes;WEB-INF\lib\*" com.medical.Main
