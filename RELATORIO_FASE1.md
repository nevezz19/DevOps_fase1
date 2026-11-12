# Relatório-base — Fase 1: Configuração e Automação Inicial

**Disciplina:** DevOps — Na Prática (PUCRS)  
**Estudante:** [PRENCHER]  
**Repositório GitHub:** [INSERIR LINK REAL APÓS PUBLICAÇÃO]  
**Data:** [PRENCHER]

## 1. Documentação de Planejamento

### a) Descrição do projeto, objetivos e requisitos

O projeto **API de Planos de Internet** demonstra práticas iniciais de DevOps em uma aplicação Java 21. A API disponibiliza dois recursos HTTP: `GET /health`, para verificação de disponibilidade, e `GET /planos`, para consultar uma lista fictícia de três planos. O foco é automatizar a verificação de qualidade e tornar o provisionamento reproduzível.

**Objetivo geral:** implementar uma base versionada no GitHub com compilação, testes e validação de infraestrutura automatizados.

**Objetivos específicos:** (i) criar uma aplicação mínima executável; (ii) implementar testes JUnit 5 unitários e de HTTP; (iii) automatizar build e testes no GitHub Actions; (iv) construir imagem Docker; (v) provisionar imagem e container por Terraform.

**Requisitos funcionais:** RF01 — expor `GET /health` retornando HTTP 200 e status `UP`; RF02 — expor `GET /planos` retornando três planos de exemplo; RF03 — responder HTTP 405 a métodos inválidos nos dois endpoints. **Requisitos não funcionais:** RNF01 — uso de Java 21 e Maven; RNF02 — execução automática dos testes em push/PR para `main`; RNF03 — pipeline deve falhar quando testes/build/IaC falharem; RNF04 — infraestrutura reproduzível com Terraform e Docker; RNF05 — acesso ao container limitado à interface local 127.0.0.1. Não há persistência de dados nesta versão.

### b) Plano de integração contínua

Cada `push` ou `pull_request` na branch `main`, além de disparo manual, inicia o workflow `.github/workflows/ci.yml`, com dois jobs: (1) **testes-build**, que prepara o JDK 21, executa `mvn clean verify`, publica relatório dos testes, constrói imagem Docker e salva o JAR; (2) **validar-iac**, que instala Terraform e executa `terraform fmt -check -recursive infra`, `terraform init -backend=false` e `terraform validate`. O critério de aceite é a conclusão dos dois jobs sem falhas. Esta fase não inclui entrega contínua automática.

### c) Especificação da infraestrutura

A infraestrutura é **local**, sem custos de cloud: computador com Docker Engine/Desktop, Terraform >= 1.5 e acesso à internet apenas para obter dependências/imagens. O Terraform declara o provedor `kreuzwerker/docker`, uma `docker_image` criada a partir do Dockerfile multiestágio (Maven 3.9 / Java 21 + Java 21 JRE) e um `docker_container`. O container ouve internamente na porta 8080; o mapeamento externo padrão é `127.0.0.1:8080`, configurável via `host_port`. Um output fornece as URLs de health e planos. O estado Terraform permanece local e está excluído do Git.

## 2. Pipeline de integração contínua (CI)

### a) Repositório GitHub

**Link real do repositório:** [INSERIR APÓS PUBLICAÇÃO]. O repositório concentra código-fonte, testes, `pom.xml`, Dockerfile, workflow e scripts Terraform. **Evidência:** inserir captura de tela da raiz do repositório com `.github/`, `infra/`, `src/` e `README.md`.

### b) Implementação do pipeline

O arquivo `.github/workflows/ci.yml` utiliza GitHub Actions e ferramentas oficiais `actions/checkout`, `actions/setup-java`, `actions/upload-artifact` e `hashicorp/setup-terraform`. O build usa Maven com JUnit 5. **Evidência pendente de execução real:** inserir captura da aba Actions com jobs aprovados e resultado de `mvn clean verify` / artefatos.

**Testes automatizados:** três testes unitários para `PlanoService` (quantidade, preço, serialização JSON) e três testes HTTP para `AppServer` (health, listagem, método inválido). Total previsto: **6 testes**; informar quantitativo efetivamente observado no Actions quando publicado.

## 3. Scripts de Infraestrutura como Código (IaC)

Os arquivos `infra/versions.tf`, `main.tf`, `variables.tf` e `outputs.tf` descrevem o provedor, a imagem, o container, as variáveis e as URLs resultantes. Os comandos documentados são `terraform init`, `terraform fmt -check`, `terraform validate`, `terraform plan`, `terraform apply` e `terraform destroy`. **Evidência pendente:** anexar captura local de `terraform plan/apply` e `curl http://localhost:8080/health` concluídos com sucesso.

## Checklist de entrega

- [ ] Personalizar nome, data e explicações do relatório, preservando autoria individual.
- [ ] Publicar e linkar o repositório GitHub verdadeiro.
- [ ] Executar `mvn clean verify` e conferir testes.
- [ ] Confirmar workflow com jobs verdes no GitHub Actions.
- [ ] Executar `terraform apply` com Docker local e testar os endpoints.
- [ ] Adicionar evidências reais aos slides 8, 9 e 11.
- [ ] Revisar o PPTX conforme o modelo da PUCRS.
