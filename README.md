# DevOps na Prática — API de Planos (PUCRS)

[![CI/CD - API de Planos](https://github.com/nevezz19/DevOps_fase1/actions/workflows/ci-cd.yml/badge.svg)](https://github.com/nevezz19/DevOps_fase1/actions/workflows/ci-cd.yml)

Projeto didático da disciplina **DevOps na Prática**: uma pequena API HTTP em Java 21 usada para demonstrar o ciclo DevOps completo.

| Fase | Escopo | Entregue em |
|---|---|---|
| **1 — Configuração e Automação Inicial** | Repositório, CI no GitHub Actions, testes JUnit, Docker, Terraform | `ci-cd.yml` (jobs `testes-build`, `validar-iac`), `infra/` |
| **2 — Entrega Contínua, Monitoramento e Segurança** | CD com GHCR, staging (Compose), produção (Kubernetes), scan de segurança, métricas, logs, rollback | `ci-cd.yml` (jobs de CD), `docker-compose.yml`, `k8s/`, `scripts/`, `monitoring/` |

## Endpoints

| Método | Rota | Resposta |
|---|---|---|
| GET | `/health` | `{"status":"UP"}` — usado por healthcheck e probes |
| GET | `/planos` | três planos fictícios em JSON |
| GET | `/info` | versão (sha do commit) e ambiente em execução — **Fase 2** |
| GET | `/metrics` | métricas no formato Prometheus — **Fase 2** |
| outros | qualquer rota acima | HTTP 405 |

Cada requisição gera uma linha de **log estruturado em JSON** no stdout (lida por `docker logs` / `kubectl logs`).

## Pipeline CI/CD (`.github/workflows/ci-cd.yml`)

```
push/PR ──► CI ─┬─ testes-build     mvn verify (10 testes) · JAR · docker build
                ├─ validar-iac      terraform fmt/init/validate
                └─ validar-deploy   shellcheck · docker compose config · kubeconform
                      │  (só push na main ou tag v*)
                      ▼
            CD ── publicar-imagem   build · Trivy (gate CRITICAL) · push GHCR (sha-xxxxxxx, latest, vX.Y.Z)
                      ▼
                  deploy-staging    Docker Compose · smoke test · Prometheus coletando /metrics
                      ▼
                  deploy-producao   kind (Kubernetes) · rolling update 3 réplicas · smoke test
                                    · simulação de falha → rollback automático
```

Pull requests executam apenas a CI. Para exigir **aprovação manual** antes de produção: *Settings → Environments → production → Required reviewers*.

## Executar localmente

```bash
# Testes
mvn clean verify

# Staging com Docker Compose (build local + smoke test)
scripts/deploy-compose.sh
docker compose --profile monitoring up -d      # + Prometheus em http://localhost:9090
docker compose --profile monitoring down

# Produção local com Kubernetes (kind)
scripts/criar-cluster-kind.sh
docker build --build-arg APP_VERSION=local -t devops-planos-api:local .
KIND_CLUSTER=planos scripts/deploy-k8s.sh devops-planos-api:local local
scripts/rollback-k8s.sh                         # volta para a revisão anterior

# Infraestrutura da Fase 1 (Terraform + Docker)
cd infra && terraform init && terraform apply
```

## Scripts

| Script | Função |
|---|---|
| `scripts/deploy-compose.sh [imagem] [versao]` | Deploy em staging com Compose (`--wait` pelo healthcheck) + smoke test |
| `scripts/deploy-k8s.sh <imagem> [versao]` | Deploy no Kubernetes; aguarda rollout, roda smoke test e faz **rollback automático** se algo falhar |
| `scripts/rollback-k8s.sh [revisao]` | Rollback manual para a revisão anterior ou uma específica |
| `scripts/smoke-test.sh <url> [versao]` | Valida RF01–RF03, versão implantada e `/metrics` |
| `scripts/criar-cluster-kind.sh` | Cria cluster Kubernetes local |
| `scripts/testar.sh` / `scripts/subir-infra.sh` | Atalhos da Fase 1 (Maven e Terraform) |

## Estrutura

```text
.
├── .github/workflows/ci-cd.yml  # pipeline CI (Fase 1) + CD (Fase 2)
├── Dockerfile                   # multiestágio, usuário não-root, HEALTHCHECK
├── docker-compose.yml           # staging + Prometheus (profile monitoring)
├── k8s/                         # namespace, configmap, deployment, service, hpa, pdb
├── monitoring/prometheus.yml    # coleta de /metrics
├── infra/                       # Terraform (Fase 1)
├── scripts/                     # deploy, rollback, smoke test
├── src/main/java/               # API HTTP + métricas + logs
└── src/test/java/               # 10 testes JUnit 5
```

## Segurança aplicada

- Imagem escaneada pelo **Trivy**: o pipeline bloqueia vulnerabilidade CRÍTICA com correção disponível; relatórios ficam nos artefatos.
- Container roda como usuário **10001** (não-root), filesystem **somente leitura**, sem capabilities, `no-new-privileges`.
- Publicação no GHCR com o `GITHUB_TOKEN` efêmero do próprio job (nenhum segredo salvo no repositório); permissões mínimas por job.
- Portas publicadas apenas em `127.0.0.1`.
