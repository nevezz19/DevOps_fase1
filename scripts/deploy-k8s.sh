#!/usr/bin/env bash
# -----------------------------------------------------------------------------
# deploy-k8s.sh — deploy em PRODUÇÃO no Kubernetes com rollback automático.
#
# Uso:  scripts/deploy-k8s.sh <imagem> [versao]
# Ex.:  scripts/deploy-k8s.sh ghcr.io/nevezz19/devops-planos-api:sha-3f2a9c1 3f2a9c1
#
# Variáveis opcionais:
#   KIND_CLUSTER=planos   carrega a imagem no cluster kind antes do deploy
#   NAMESPACE=planos      namespace de destino (padrão: planos)
#   ROLLOUT_TIMEOUT=180s  tempo máximo para o rolling update
#
# Etapas: 1) renderiza manifests com a imagem/versão  2) kubectl apply
#         3) aguarda rollout  4) smoke test via port-forward
#         5) se 3 ou 4 falhar → kubectl rollout undo (volta à versão anterior)
# -----------------------------------------------------------------------------
set -euo pipefail

IMAGE="${1:?Informe a imagem, ex.: ghcr.io/nevezz19/devops-planos-api:sha-abc1234}"
VERSAO="${2:-${IMAGE##*:}}"
NAMESPACE="${NAMESPACE:-planos}"
ROLLOUT_TIMEOUT="${ROLLOUT_TIMEOUT:-180s}"
PORTA_LOCAL="${PORTA_LOCAL:-18080}"
RAIZ="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
DEPLOY="deployment/planos-api"

command -v kubectl >/dev/null || { echo "kubectl não encontrado" >&2; exit 1; }
[[ "$VERSAO" =~ ^[A-Za-z0-9._-]{1,64}$ ]] || { echo "versão inválida: $VERSAO" >&2; exit 1; }

echo "🚀 Deploy de ${IMAGE} (versão ${VERSAO}) no namespace ${NAMESPACE}"

# 0) Cluster kind (local/CI) não acessa registry privado: carrega a imagem direto nos nós
if [[ -n "${KIND_CLUSTER:-}" ]]; then
  echo "📦 Carregando imagem no cluster kind '${KIND_CLUSTER}'"
  kind load docker-image "$IMAGE" --name "$KIND_CLUSTER"
fi

# 1) Renderiza os manifests trocando imagem, versão e motivo da mudança
RENDER="$(mktemp -d)"
trap 'rm -rf "$RENDER"; [[ -n "${PF_PID:-}" ]] && kill "$PF_PID" 2>/dev/null || true' EXIT
for arquivo in "$RAIZ"/k8s/*.yaml; do
  sed -e "s#ghcr.io/nevezz19/devops-planos-api:latest#${IMAGE}#" \
      -e "s#value: \"latest\"#value: \"${VERSAO}\"#" \
      -e "s#kubernetes.io/change-cause: \"manifesto base\"#kubernetes.io/change-cause: \"deploy ${VERSAO}\"#" \
      "$arquivo" > "$RENDER/$(basename "$arquivo")"
done

# 2) Aplica (namespace → configmap → deployment → service → hpa → pdb, pela ordem dos nomes)
kubectl apply -f "$RENDER"

rollback() {
  echo "⚠️  $1 — executando rollback automático" >&2
  kubectl -n "$NAMESPACE" rollout undo "$DEPLOY" || true
  kubectl -n "$NAMESPACE" rollout status "$DEPLOY" --timeout="$ROLLOUT_TIMEOUT" || true
  exit 1
}

# 3) Aguarda o rolling update terminar (pods novos prontos, antigos removidos)
kubectl -n "$NAMESPACE" rollout status "$DEPLOY" --timeout="$ROLLOUT_TIMEOUT" \
  || rollback "rollout não concluiu em ${ROLLOUT_TIMEOUT}"

# 4) Smoke test passando pelo Service (balanceamento entre as réplicas)
kubectl -n "$NAMESPACE" port-forward svc/planos-api "${PORTA_LOCAL}:80" >/dev/null 2>&1 &
PF_PID=$!
sleep 3
"$RAIZ/scripts/smoke-test.sh" "http://127.0.0.1:${PORTA_LOCAL}" "$VERSAO" \
  || rollback "smoke test reprovou a versão ${VERSAO}"

# 5) Evidências do estado final
echo "📋 Estado do cluster após o deploy:"
kubectl -n "$NAMESPACE" get deploy,rs,pods,svc,hpa,pdb -o wide
kubectl -n "$NAMESPACE" rollout history "$DEPLOY"
echo "✅ Deploy da versão ${VERSAO} concluído em produção"
