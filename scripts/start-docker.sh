#!/bin/bash
set -e

# Just start Docker containers
docker compose up -d

echo "Waiting for services to be healthy..."
sleep 5

max_attempts=30
attempt=0
while [ $attempt -lt $max_attempts ]; do
    if docker compose exec -T postgres pg_isready -U agentic_ai > /dev/null 2>&1; then
        echo "PostgreSQL is ready"
        break
    fi
    attempt=$((attempt + 1))
    echo "Waiting for services... ($attempt/$max_attempts)"
    sleep 2
done

if [ $attempt -eq $max_attempts ]; then
    echo "ERROR: Services failed to start"
    docker compose ps
    exit 1
fi

echo "=== All services ready ==="
docker compose ps