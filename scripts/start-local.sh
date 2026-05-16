#!/bin/bash
set -e

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

# Start Docker containers first
echo "=== Starting Docker containers ==="
"$SCRIPT_DIR"/start-docker.sh

# Start Spring Boot
echo "=== Starting Spring Boot application ==="
export SPRING_PROFILES_ACTIVE=local
exec ./gradlew bootRun