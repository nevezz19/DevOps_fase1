#!/usr/bin/env bash
# -----------------------------------------------------------------------------
# rollback-k8s.sh — volta a API para uma versão anterior no Kubernetes.
#
# Uso:  scripts/rollback-k8s.sh            → volta para a revisão imediatamente anterior
#       scripts/rollback-k8s.sh <revisao>  → volta para uma revisão específica
# Dica: veja as revisões com  kubectl -n planos rollout history deployment/planos-api
# -----------------------------------------------------------------------------
set -euo pipefail

NAMESPACE="${NAMESPACE:-planos}"
DEPLOY="deployment/planos-api"
REVISAO="${1:-}"

echo "📜 Histórico atual:"
kubectl -n "$NAMESPACE" rollout history "$DEPLOY"

if [[ -n "$REVISAO" ]]; then
  [[ "$REVISAO" =~ ^[0-9]+$ ]] || { echo "revisão deve ser numérica" >&2; exit 1; }
  echo "⏪ Voltando para a revisão ${REVISAO}"
  kubectl -n "$NAMESPACE" rollout undo "$DEPLOY" --to-revision="$REVISAO"
else
  echo "⏪ Voltando para a revisão anterior"
  kubectl -n "$NAMESPACE" rollout undo "$DEPLOY"
fi

kubectl -n "$NAMESPACE" rollout status "$DEPLOY" --timeout=180s
echo "🔖 Imagem em execução:"
kubectl -n "$NAMESPACE" get "$DEPLOY" -o jsonpath='{.spec.template.spec.containers[0].image}{"\n"}'
