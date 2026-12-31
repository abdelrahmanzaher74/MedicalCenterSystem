#!/bin/sh
# Starts the site on http://localhost:8080 with made-up data in memory. Needs Java 17 or later.
cd "$(dirname "$0")/site" || exit 1
echo "Medical Center is starting. Open http://localhost:8080 in a moment"
exec java -cp "WEB-INF/classes:WEB-INF/lib/*" com.medical.Main
