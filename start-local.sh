#!/usr/bin/env bash
set -euo pipefail

echo "Starting Beer Lottery local environment..."

docker compose up -d

echo "Waiting for Postgres to be ready..."
until docker compose exec postgres pg_isready -U beerlottery -d beerlottery >/dev/null 2>&1; do
  sleep 1
done

echo "Postgres is ready!"
echo "Run the app with:  ./mvnw spring-boot:run"
echo "Stop Postgres with: docker compose down"
