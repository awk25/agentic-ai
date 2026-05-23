#!/bin/bash
set -e

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

# Start Docker containers first
echo "=== Starting Docker containers ==="
"$SCRIPT_DIR"/start-docker.sh

# Start Spring Boot
echo "=== Starting Spring Boot application ==="
export SPRING_PROFILES_ACTIVE=local
export ANTHROPIC_AUTH_TOKEN=${ANTHROPIC_AUTH_TOKEN:-}

if [ -z "$ANTHROPIC_AUTH_TOKEN" ]; then
    echo "WARNING: ANTHROPIC_AUTH_TOKEN not set. AI chat will not work."
fi

exec ./gradlew bootRun