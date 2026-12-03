#!/usr/bin/env bash
# -----------------------------------------------------------------------------
# deploy-compose.sh — deploy no ambiente de STAGING com Docker Compose.
#
# Uso:  scripts/deploy-compose.sh [imagem] [versao]
# Ex.:  scripts/deploy-compose.sh ghcr.io/nevezz19/devops-planos-api:sha-3f2a9c1 3f2a9c1
#       scripts/deploy-compose.sh            → builda a imagem local e sobe
#
# Rollback em staging = rodar o script novamente com a tag anterior.
# -----------------------------------------------------------------------------
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."

IMAGE="${1:-}"
VERSAO="${2:-}"
HOST_PORT="${HOST_PORT:-8080}"
export HOST_PORT APP_ENV="${APP_ENV:-staging}"

if [[ -z "$IMAGE" ]]; then
  echo "🔨 Nenhuma imagem informada: build local (devops-planos-api:local)"
  export APP_VERSION="${VERSAO:-local}"
  docker compose up -d --build --wait --wait-timeout 120
else
  echo "🚀 Deploy de ${IMAGE} em staging"
  export IMAGE
  docker compose pull api
  docker compose up -d --no-build --wait --wait-timeout 120
fi

docker compose ps
if ! scripts/smoke-test.sh "http://localhost:${HOST_PORT}" "$VERSAO"; then
  echo "📄 Últimas linhas de log da API:" >&2
  docker compose logs --tail 50 api >&2
  exit 1
fi
echo "📄 Logs estruturados (JSON) da API:"
docker compose logs --tail 10 api
echo "✅ Staging no ar em http://localhost:${HOST_PORT}"
