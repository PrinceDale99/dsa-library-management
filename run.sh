#!/bin/sh
# Compiles and runs the console app. Add --fresh to start from the demo data.
cd "$(dirname "$0")"
mkdir -p out
javac -d out $(find src -name "*.java") && java -cp out lms.app.Main "$@"
