#!/usr/bin/env bash
# Compiles the Enrollment System and starts it. Run from the project folder: ./setup.sh
set -e
cd "$(dirname "$0")"

if ! command -v javac >/dev/null 2>&1; then
  echo "javac was not found. Install JDK 21 or newer first (see README.md)."
  exit 1
fi
major=$(javac -version 2>&1 | grep '^javac ' | awk '{print $2}' | cut -d. -f1)
if [ "$major" -lt 21 ]; then
  echo "JDK 21 or newer is needed. Found javac $major."
  exit 1
fi

echo "Compiling..."
rm -rf out
javac -encoding UTF-8 -d out -cp "lib/*" $(find src -name "*.java")

echo "Starting the Enrollment System at http://localhost:8080  (press Ctrl+C to stop)"
exec java -cp "out:lib/*" app.Main
