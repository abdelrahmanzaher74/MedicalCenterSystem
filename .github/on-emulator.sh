#!/bin/bash
# Starts the real site next to the emulator, then uses the app on it.
set -e
sh medical-center-demo/run.sh < /dev/null > demo.log 2>&1 &
trap "kill $!" EXIT # a program left behind would keep the job open
timeout 60 bash -c 'until curl -sf http://localhost:8080/health > /dev/null; do sleep 0.5; done'

(cd android && sh ./gradlew -Pserver=http://10.0.2.2:8080 :app:connectedDebugAndroidTest)
python3 .github/try-release.py http://localhost:8080
