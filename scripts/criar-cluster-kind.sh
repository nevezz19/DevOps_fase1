#!/usr/bin/env bash
# -----------------------------------------------------------------------------
# criar-cluster-kind.sh — cria um cluster Kubernetes local (kind) para reproduzir
# o ambiente de produção do pipeline na sua máquina.
#
# Pré-requisitos: Docker em execução, kind e kubectl instalados
#   macOS:  brew install kind kubectl
# Uso:      scripts/criar-cluster-kind.sh          (cria o cluster "planos")
#           kind delete cluster --name planos      (remove)
# -----------------------------------------------------------------------------
set -euo pipefail
CLUSTER="${KIND_CLUSTER:-planos}"

if kind get clusters 2>/dev/null | grep -qx "$CLUSTER"; then
  echo "ℹ️  Cluster '${CLUSTER}' já existe"
else
  kind create cluster --name "$CLUSTER" --wait 90s
fi
kubectl cluster-info --context "kind-${CLUSTER}"
echo
echo "Próximo passo (build local + deploy):"
echo "  docker build --build-arg APP_VERSION=local -t devops-planos-api:local ."
echo "  KIND_CLUSTER=${CLUSTER} scripts/deploy-k8s.sh devops-planos-api:local local"
