# DevOps na Prática — Fase 1 | API de Planos

Projeto didático de **integração contínua (CI)** e **infraestrutura como código (IaC)**. O exemplo escolhido é uma pequena API HTTP para consultar planos de internet. Não é um sistema de produção e não utiliza dados reais nem banco de dados.

> **Importante:** personalize o projeto, revise os arquivos e substitua o link do repositório na apresentação pela sua URL real. Este ZIP **não está publicado no GitHub** e os workflows ainda precisam ser executados na sua conta.

## Requisitos

- Java 21 e Maven 3.9+ para rodar testes localmente.
- Docker Desktop (ou Docker Engine) em execução para provisionar a infraestrutura local.
- Terraform 1.5+ e Git para versionar o projeto.
- Conta GitHub para receber o pipeline em `.github/workflows/ci.yml`.

## Funcionalidades de demonstração

| Método | Endpoint | Resultado |
|---|---|---|
| GET | `/health` | `{"status":"UP"}` |
| GET | `/planos` | Lista de três planos fictícios em JSON |
| Outros métodos em `/health` e `/planos` | — | HTTP 405 |

## Etapa 1 — Compilar e executar testes

```bash
mvn clean verify
```

São **6 testes JUnit 5**, incluindo testes unitários da regra de listagem e testes HTTP que inicializam o servidor com uma porta temporária. Os relatórios XML/TXT ficam em `target/surefire-reports/` após a execução.

Teste manual da aplicação:

```bash
java -jar target/devops-planos-api-1.0.0.jar
curl http://localhost:8080/health
curl http://localhost:8080/planos
```

## Etapa 2 — Provisionar com Terraform + Docker (sem AWS, sem custos de nuvem)

Na pasta `infra/`, execute:

```bash
terraform init
terraform fmt -check
terraform validate
terraform plan
terraform apply
```

Confirme `yes` na execução do `apply`. Em outro terminal:

```bash
curl http://localhost:8080/health
curl http://localhost:8080/planos
```

Para remover os recursos provisionados:

```bash
terraform destroy
```

O Terraform constrói a imagem do Dockerfile e cria um container com porta 8080 mapeada **somente para `127.0.0.1`**. Se já houver algo na porta 8080, use `terraform apply -var='host_port=8081'` (e `curl` na 8081). O Docker precisa estar aberto.

## Etapa 3 — Criar o repositório GitHub

1. Crie no GitHub um repositório chamado `devops-planos-api` (público ou acessível ao avaliador).
2. Extraia o ZIP e, **dentro da pasta do projeto**, execute:

```bash
git init
git add .
git commit -m "feat: implementar API, testes, CI e Terraform"
git branch -M main
git remote add origin https://github.com/SEU_USUARIO/devops-planos-api.git
git push -u origin main
```

3. Na aba **Actions**, verifique os dois jobs: `Testes, JAR e imagem Docker` e `Validar infraestrutura Terraform`.
4. Faça capturas de tela do **repositório**, do **workflow concluído** e do **Terraform apply** local.
5. Coloque o link real `https://github.com/SEU_USUARIO/devops-planos-api` no slide 7 do PPTX. No slide 8, registre o resultado real das execuções e, no slide 10, as evidências do IaC.

Se o Git solicitar autenticação, siga o fluxo do seu GitHub (navegador, Git Credential Manager, SSH ou PAT). Não insira tokens nos arquivos do projeto.

## Estrutura do projeto

```text
.
├── .github/workflows/ci.yml  # pipeline de CI
├── Dockerfile                # imagem multiestágio Java 21
├── infra/
│   ├── versions.tf           # versão e provider Docker
│   ├── main.tf               # imagem + container
│   ├── variables.tf          # nome e porta
│   └── outputs.tf            # URLs dos serviços
├── scripts/                  # atalhos para testes e provisionamento
├── src/main/java/           # aplicação HTTP
├── src/test/java/           # seis testes JUnit 5
└── pom.xml                   # dependências e build Maven
```

## Escopo e limites

- A fase 1 cobre CI, build, testes e IaC; **não realiza deploy automático** no GitHub Actions (CD não é exigido na fase 1).
- O workflow **valida** o Terraform, mas não executa `apply` no runner do GitHub. O `apply` deve ser feito no seu Docker local.
- A listagem de planos é estática e propositalmente pequena: o foco do trabalho é DevOps, não regras de negócio completas.
- Não publique credenciais, arquivos `.tfstate` ou informações pessoais no repositório.
