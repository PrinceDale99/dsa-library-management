#!/bin/sh
# Compiles the app and the tests, then runs every test.
cd "$(dirname "$0")"
mkdir -p out
javac -d out $(find src test -name "*.java") && java -cp out LibraryTests
