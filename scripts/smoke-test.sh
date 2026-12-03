#!/usr/bin/env bash
# -----------------------------------------------------------------------------
# smoke-test.sh — testes de fumaça executados APÓS cada deploy.
# Valida, contra o ambiente real, os requisitos RF01–RF03 e a versão implantada.
#
# Uso:  scripts/smoke-test.sh <url-base> [versao-esperada]
# Ex.:  scripts/smoke-test.sh http://localhost:8080 3f2a9c1
# Saída: 0 = ambiente aprovado | 1 = falha (o pipeline interrompe o deploy)
# -----------------------------------------------------------------------------
set -euo pipefail

BASE_URL="${1:?Informe a URL base, ex.: http://localhost:8080}"
VERSAO_ESPERADA="${2:-}"
TENTATIVAS="${SMOKE_TENTATIVAS:-30}"

falhar() { echo "❌ FALHOU: $*" >&2; exit 1; }
ok()     { echo "✅ $*"; }

echo "🔎 Smoke test em ${BASE_URL}"

# 1) Aguarda a aplicação ficar saudável (o container pode estar iniciando)
for i in $(seq 1 "$TENTATIVAS"); do
  if curl -fsS --max-time 2 "${BASE_URL}/health" 2>/dev/null | grep -q '"UP"'; then
    ok "GET /health → UP (tentativa ${i})"
    break
  fi
  [[ "$i" == "$TENTATIVAS" ]] && falhar "/health não respondeu UP após ${TENTATIVAS} tentativas"
  sleep 2
done

# 2) RF02 — /planos deve retornar 3 planos
qtd=$(curl -fsS --max-time 5 "${BASE_URL}/planos" | grep -o '"id":' | wc -l | tr -d ' ')
[[ "$qtd" == "3" ]] || falhar "/planos retornou ${qtd} planos (esperado 3)"
ok "GET /planos → ${qtd} planos"

# 3) RF03 — método inválido deve retornar 405
status=$(curl -s -o /dev/null -w '%{http_code}' --max-time 5 -X POST "${BASE_URL}/health")
[[ "$status" == "405" ]] || falhar "POST /health retornou ${status} (esperado 405)"
ok "POST /health → 405"

# 4) Rastreabilidade — a versão no ar é a que acabou de ser publicada?
info=$(curl -fsS --max-time 5 "${BASE_URL}/info")
ok "GET /info → ${info}"
if [[ -n "$VERSAO_ESPERADA" ]]; then
  grep -q "\"versao\":\"${VERSAO_ESPERADA}\"" <<<"$info" || falhar "versão no ar difere de ${VERSAO_ESPERADA}"
  ok "versão implantada confere: ${VERSAO_ESPERADA}"
fi

# 5) Observabilidade — endpoint de métricas no formato Prometheus
curl -fsS --max-time 5 "${BASE_URL}/metrics" | grep -q '^planos_http_requests_total' \
  || falhar "/metrics não expõe planos_http_requests_total"
ok "GET /metrics → métricas Prometheus disponíveis"

echo "🎉 Smoke test aprovado"
