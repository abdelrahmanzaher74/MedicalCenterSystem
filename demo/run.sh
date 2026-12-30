#!/bin/sh
# Starts the demo on http://localhost:8080 with an in-memory database.
cd "$(dirname "$0")" || exit 1
export DB_URL="jdbc:h2:mem:medical;DB_CLOSE_DELAY=-1"
echo "Medical Center demo: open http://localhost:8080 and sign in with demo / Demo123"
exec java -jar webapp-runner.jar --port 8080 medical-center.war
