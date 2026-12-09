# 🗺️ Plano de Desenvolvimento: Banco Elas, Sistema Bancário Antifraude

O sistema foi dividido em **6 partes**, uma por integrante. A **Parte 1 (fundação) já está pronta**,
e as outras 5 podem começar **ao mesmo tempo**, seguindo os "contratos" deste documento.

> 📖 Antes de começar, leia:
> - [`CONTRIBUTING.md`](../CONTRIBUTING.md): como rodar, fluxo do Git e passo a passo para criar um endpoint
> - [`CONTRATO-API.md`](CONTRATO-API.md): endpoints e JSONs combinados (o front usa como base)

**Legenda:** ✅ feito · 📌 obrigatório · ⭐ bônus do enunciado · 💡 plus (nosso diferencial) · 🕐 só se der tempo

---

## 🎯 A história do nosso projeto

> No notebook descobrimos que **o golpe acontece de madrugada, via Pix**. Por isso o Banco Elas:
> 1. tem o **Modo Madrugada Protegida** (limite de Pix menor entre 0h e 4h);
> 2. usa o **modelo de ML** para reter transações suspeitas e **explica o porquê** para a cliente;
> 3. tem a **Elô**, assistente virtual que tira dúvidas e pergunta **"foi você?"**;
> 4. tem o botão **"Estou sofrendo um golpe"**, que bloqueia a conta na hora.

É isso que vamos mostrar na apresentação: não é só um CRUD de banco, é um banco que **protege a cliente**.

---

## 📊 Visão geral: o que foi feito e o que falta

### 📌 Requisitos obrigatórios

| # | Requisito | Onde | Status |
|:-:|-----------|------|:------:|
| 1 | API Java/Spring em camadas (model, dto, controller, service) | P1 | ✅ |
| 2 | Pelo menos 2 entidades com JPA | P1 (`Conta`) + P2 (`Cliente`, `Transacao`) + P3 (`AlertaFraude`) | ✅ 5 entidades |
| 3 | Erros tratados com mensagem clara | P1 (`GlobalExceptionHandler`) | ✅ |
| 4 | Chat com Spring AI, personalidade e memória | P4 | ✅ |
| 5 | Modelo de ML em Python na pasta `ml/` | Projeto 3 | ✅ |
| 6 | GitHub + README explicando o tema e como rodar | P1 (final) | ✅ |
| 7 | Nenhuma chave no GitHub (Groq em variável de ambiente) | P1 (`.env.example`, `.gitignore`) + P4 | ✅ preparado |
| 8 | Todas as integrantes com commits | **Todas** | ✅ 6 de 6 |
| 10 | Pelo menos 5 regras de negócio | P1 + P2 + P3 + P5 | ✅ 14 de 14 |

### ⭐ Bônus do enunciado

| Bônus | Responsável | Status |
|-------|-------------|:------:|
| Swagger | P1 | ✅ |
| Testes unitários | **Todas** (cada uma testa a sua parte) | ✅ 70 testes (unitários + ponta a ponta) |
| Login com JWT | P5 | ✅ |
| Perfis e permissões | P5 | ✅ |
| Ferramentas na assistente (`@Tool`) | P4 | ✅ |
| Front | P6 | ✅ React + Vite: todas as telas ligadas na API real |
| Deploy | P1 | 🟡 arquivos prontos (front, backend, ML), falta publicar |

### 💡 Plus (nosso diferencial)

| Plus | Onde roda | Responsável | Prioridade |
|------|-----------|-------------|:----------:|
| **Modo Madrugada Protegida**: limite de Pix noturno | Java | P2 | Alta |
| **"Por que fui barrada?"**: motivos da retenção em português | Java | P3 | Alta |
| **"Estou sofrendo um golpe"**: bloqueio de emergência | Java + front | P5 (backend) + P6 (botão) | Alta |
| **"Foi você?"**: a assistente confirma e libera a transação | Java (`@Tool`) | P4 | 🕐 Média |
| **Painel antifraude com gráficos** (fraudes por hora, valor retido) | Front | P6 | 🕐 Média |
| **Botão "Simular golpe"** para a demonstração | Java | P1 | Alta (garante a demo) |

---

## 👩‍💻 Quem faz o quê

| Parte | Tema | Responsável | Status |
|:----:|------|-------------|:------:|
| 1 | Fundação, integração final, deploy e demo | Júnia | ✅ fundação · ✅ integração · ⬜ deploy |
| 2 | Clientes, transações e regras de negócio | _(definir)_ | ✅ |
| 3 | Integração com o modelo de ML e alertas | _(definir)_ | ✅ |
| 4 | Assistente virtual Elô (Spring AI + Groq) | _(definir)_ | ✅ |
| 5 | Login JWT, perfis e bloqueio de emergência | _(definir)_ | ✅ |
| 6 | Front | Belinessa (estrutura) + Júnia (telas) | ✅ |

---

## 🔗 O que é independente e o que depende de outra parte

```
                    ┌──────────────────────┐
                    │ PARTE 1 - Fundação ✅ │
                    └──────────┬───────────┘
        ┌──────────┬───────────┼───────────┬──────────┐
        ▼          ▼           ▼           ▼          ▼
     PARTE 2    PARTE 3     PARTE 4     PARTE 5    PARTE 6
     Domínio    ML +        Assistente  Segurança  Front
     e regras   alertas     Elô         + emerg.   (telas)
        │          │           │           │          │
        └────┬─────┘           │           │          │
             ▼                 ▼           ▼          ▼
     P3 pluga o ML no    P4 liga @Tools  P5 fecha   P6 troca o
     TransacaoService    nos services    as rotas   mock pela
     (precisa da P2)     (precisa P2/P3) no final   API real
             └─────────────────┴───────────┴──────────┘
                               ▼
               PARTE 1 (final): integração + deploy + demo
```

| Parte | ✅ Pode fazer JÁ, sem esperar ninguém | ⏳ Depende de outra parte | Como não ficar travada |
|------|----------------------------------------|---------------------------|------------------------|
| **2. Domínio** | Tudo: `Cliente`, `Transacao`, regras, Modo Madrugada, testes | Nada (só da P1, já pronta) | É a parte que as outras mais esperam: **abrir PR cedo**, mesmo parcial (primeiro as entidades, depois as regras) |
| **3. ML** | API Python, `AnaliseFraudeService`, motivos da retenção, `AlertaFraude`, testes com mock | Ligar a análise dentro do `TransacaoService` (precisa da **P2**) | Usar a interface combinada (ver "Contratos"). A P2 deixa a chamada pronta com uma implementação falsa |
| **4. Assistente** | Chat, personalidade, memória, `@Tool` de **contas** (já existem) | `@Tool` de transações, alertas e "foi você?" (precisam da **P2/P3**) | Começar pelo chat e pelas tools de conta; acrescentar as outras quando os PRs da P2/P3 entrarem |
| **5. Segurança** | `Usuario`, login, JWT, perfis, endpoint de emergência (usa a `Conta`, que já existe) | Fechar as rotas de transações/alertas por perfil (precisa das rotas da **P2/P3**) | Deixar tudo liberado (`permitAll`) até a integração. **Não travar o Swagger das colegas** |
| **6. Front** | Layout e **todas as telas com dados falsos** seguindo o `CONTRATO-API.md`; tela de contas já com a API real | Dados reais de transações (P2), alertas e motivos (P3), chat (P4) e login (P5) | Ir trocando o mock pela API real à medida que cada PR entrar na `main` |

### Ordem de entrada na `main` (evita conflitos)

1. **P2: entidades** (o quanto antes)
2. **P3** e **P4** (em paralelo) · **P2: regras**
3. **P5** (por último no backend, porque fecha as rotas)
4. **P6** (vai integrando aos poucos)
5. **P1 final:** integração, deploy, README e demo

---

## 🤝 Contratos entre as partes (combinados ANTES de programar)

### P2 ↔ P3: dados que o modelo precisa

O modelo foi treinado com estas colunas (conferido no `ml/colunas.joblib`), então a `Transacao` (P2) **precisa ter ou conseguir calcular** cada uma:

| Campo do modelo | De onde vem no sistema | Quem faz |
|-----------------|------------------------|----------|
| `data_hora` | `Transacao.dataHora` | P2 |
| `idade_cliente` | calculado de `Cliente.dataNascimento` | P2 |
| `tipo_conta` | `Conta.tipo` (`corrente`/`poupanca`) | P1 ✅ |
| `tipo_transacao` | `deposito`, `saque`, `transferencia` | P2 |
| `modalidade` | `pix`, `ted`, `nao_se_aplica` | P2 |
| `categoria` | `contas`, `deposito`, `educacao`, `familia`, `lazer`, `mercado`, `outros`, `salario`, `saude`, `transporte` | P2 |
| `valor` | `Transacao.valor` | P2 |
| `saldo_antes` | saldo da conta de origem antes de debitar | P2 |
| `destino_novo` | `sim` se a origem nunca transferiu para esse destino | P2 (query no repository) |
| `idade_conta_destino_dias` | dias desde `Conta.dataCriacao` do destino (`-1` sem destino) | P2 |
| `transacoes_24h` | transações da conta de origem nas últimas 24h | P2 (query no repository) |

**Interface combinada** (a P3 implementa e a P2 chama):

```java
// br.com.bancoelas.service
public interface AnaliseFraudeService {
    ResultadoAnalise analisar(Transacao transacao);
}

// br.com.bancoelas.dto
public record ResultadoAnalise(boolean suspeita, double probabilidade, double limiar, List<String> motivos) {}
```

Até a P3 terminar, a P2 usa uma implementação falsa:
`new ResultadoAnalise(false, 0.0, 0.3, List.of())`

**API Python** (P3): `POST {ML_API_URL}/prever`

```json
// requisição: mesmos campos da função prever() do notebook
{ "data_hora": "2026-12-06T02:15:00", "idade_cliente": 67, "tipo_conta": "corrente",
  "tipo_transacao": "transferencia", "modalidade": "pix", "categoria": "outros",
  "valor": 4800.0, "saldo_antes": 5200.0, "destino_novo": "sim",
  "idade_conta_destino_dias": 3, "transacoes_24h": 5 }

// resposta
{ "suspeita": true, "classificacao": "suspeita", "probabilidade": 0.87, "limiar": 0.3 }
```

### P3 ↔ P4 ↔ P6: motivos da retenção 💡

A resposta da transação traz `"motivos": ["...", "..."]`. **O front mostra a lista e a assistente lê a lista**: ninguém recalcula nada.

### P2/P3/P5 ↔ P6: JSONs da API

Estão em [`CONTRATO-API.md`](CONTRATO-API.md). Mudou um campo? **Atualize o contrato no mesmo PR** e avise o grupo.

### P5 ↔ todas

- Perfis: `CLIENTE`, `ANALISTA`, `ADMIN`
- Header: `Authorization: Bearer <token>`
- Até a integração final, **todas as rotas ficam liberadas**

---

## ✅ Regras de negócio (o enunciado pede no mínimo 5; teremos 14)

| # | Regra | Erro | Parte | Status |
|:-:|-------|:----:|:-----:|:------:|
| 1 | Duas contas não podem ter o mesmo número | 422 | P1 | ✅ |
| 2 | Conta só pode ser encerrada com saldo zerado | 422 | P1 | ✅ |
| 3 | Conta encerrada não muda mais de status | 422 | P1 | ✅ |
| 4 | Valor da transação deve ser maior que zero | 400 | P2 | ✅ |
| 5 | Saque/transferência não pode ser maior que o saldo | 422 | P2 | ✅ |
| 6 | Conta de origem e de destino não podem ser a mesma | 422 | P2 | ✅ |
| 7 | Conta bloqueada ou encerrada não movimenta dinheiro | 422 | P2 | ✅ |
| 8 | CPF da cliente é único | 422 | P2 | ✅ |
| 9 | Cliente precisa ter 18 anos ou mais | 422 | P2 | ✅ |
| 10 💡 | **Madrugada Protegida:** Pix entre 0h e 4h não pode passar do limite noturno da conta | 422 | P2 | ✅ |
| 11 | Transação com probabilidade de fraude ≥ 0,3 fica `EM_ANALISE` e **não movimenta o saldo** | 202 | P3 | ✅ |
| 12 | Alerta já analisado não pode ser analisado de novo | 422 | P3 | ✅ |
| 13 | Só ANALISTA/ADMIN analisa alertas | 403 | P5 | ✅ |
| 14 💡 | **Emergência:** ao acionar, a conta é bloqueada e as transações `EM_ANALISE` viram `BLOQUEADA` | 200 | P5 | ✅ |

---

## 📋 Tarefas por parte

### Parte 1: Fundação, integração e deploy (Júnia)

**✅ Feito**
- [x] Projeto Spring Boot 4.2 em `backend/` (Java 17+) com Maven Wrapper
- [x] Pacotes `model`, `dto`, `repository`, `service`, `controller`, `exception`, `config`
- [x] Tratamento global de erros: 400, 404, 409, 422 e 500 com mensagem clara
- [x] **Molde completo da `Conta`** (entidade, DTOs, repository, service, controller)
- [x] Regras de negócio 1, 2 e 3
- [x] ⭐ Swagger em `/swagger-ui.html` · console H2 em `/h2-console`
- [x] CORS liberado para o front
- [x] Dados iniciais com 4 contas
- [x] ⭐ Testes de exemplo (`ContaServiceTest`) + teste de inicialização
- [x] `.env.example` e `.gitignore` protegendo os segredos
- [x] `PLANO.md`, `CONTRATO-API.md`, `CONTRIBUTING.md` e README atualizado

**📌 Falta (integração final)**
- [ ] Revisar e ajudar a resolver os PRs das colegas
- [x] Teste de ponta a ponta: login → transação suspeita → alerta → chat
- [x] README final: tema, arquitetura, como rodar backend + ML + front, variáveis de ambiente

**⭐ Bônus**
- [ ] Deploy (backend + API Python + PostgreSQL; ex.: Render ou Railway) · arquivos prontos (`render.yaml` + `Dockerfile`s), falta publicar

**💡 Plus**
- [x] `POST /api/demo/simular-golpe`: cria uma transação típica do golpe (Pix de madrugada, conta destino nova, valor alto) para a demonstração não depender da sorte

---

### Parte 2: Clientes, transações e regras de negócio

Copie o molde da `Conta`: model → dto → repository → service → controller → teste.

**📌 Obrigatório**
- [x] Entidade **`Cliente`**: nome, CPF (único), dataNascimento, email
- [x] Ligar `Conta` → `Cliente` (`@ManyToOne`); ajustar `ContaRequest`, `ContaResponse` e `DadosIniciais`
- [x] Enums `TipoTransacao`, `Modalidade`, `Categoria`, `StatusTransacao` (`APROVADA`, `EM_ANALISE`, `BLOQUEADA`, `RECUSADA`)
- [x] Entidade **`Transacao`** com todos os campos do contrato P2 ↔ P3
- [x] `TransacaoService.realizar(...)` com as regras 4 a 9, atualizando os saldos
- [x] Queries no repository: `transacoes_24h` e `destino_novo`
- [x] Chamar `analiseFraudeService.analisar(...)` **antes** de movimentar o saldo (implementação falsa até a P3 entrar)
- [x] Endpoints de clientes e transações (ver `CONTRATO-API.md`)
- [x] Clientes e transações de exemplo em `DadosIniciais`

**⭐ Bônus**
- [x] Testes unitários de cada regra (4 a 10)

**💡 Plus: Modo Madrugada Protegida**
- [x] Campo `limitePixNoturno` na `Conta` (padrão R$ 1.000,00)
- [x] Regra 10 no `TransacaoService`: se for **Pix** entre **0h e 4h** e o valor passar do limite, recusa com a mensagem *"Por segurança, Pix de madrugada está limitado a R$ X. Ajuste seu limite ou tente após as 4h."*
- [x] `PATCH /api/contas/{id}/limite-noturno` para a cliente ajustar o limite
- [x] Teste da regra

---

### Parte 3: Integração com o modelo de ML e alertas

**📌 Obrigatório (ligar o ML ao sistema)**
- [x] `ml/api/main.py` (FastAPI): carrega `modelo_fraude.joblib` + `colunas.joblib` e expõe `POST /prever` (reaproveitar `limpar()` e `prever()` do notebook)
- [x] `ml/api/requirements.txt` e instruções de como subir (`uvicorn main:app --port 8000`)
- [x] No Spring: `AnaliseFraudeService` + implementação HTTP (`RestClient`) usando `app.ml.url` e `app.ml.limiar`
- [x] Se a API Python estiver fora do ar: **não derrubar a transação** (combinado: deixar `EM_ANALISE` com o motivo "análise automática indisponível")
- [x] Entidade **`AlertaFraude`**: transação, probabilidade, motivos, dataHora, status (`PENDENTE`, `CONFIRMADA`, `DESCARTADA`)
- [x] Endpoints de alertas: listar, confirmar fraude, liberar transação (regras 11 e 12)

**⭐ Bônus**
- [x] Testes com o client da API Python "mockado"

**💡 Plus: "Por que fui barrada?"**
- [x] Gerar a lista `motivos` em Java, olhando os campos da transação. Os limites vêm das regras que a árvore aprendeu no notebook (`export_text`):
  - "Transação feita de madrugada (entre 0h e 4h)"
  - "Conta de destino criada há menos de 30 dias"
  - "Primeira transferência para este destino"
  - "Muitas transações nas últimas 24h"
  - "Valor alto em relação ao saldo"
- [x] Devolver `motivos` na resposta da transação e no alerta
- [x] Teste dos motivos

---

### Parte 4: Assistente virtual Elô (Spring AI + Groq)

**📌 Obrigatório**
- [x] Dependência do Spring AI (`spring-ai-bom` 2.1.0 + `spring-ai-starter-model-openai`); descomentar `spring.ai.openai.*` no `application.properties`
- [x] `POST /api/chat` com `{ "conversaId": "...", "mensagem": "..." }`
- [x] **System prompt** com personalidade: *Elô, assistente de segurança do Banco Elas*, acolhedora, didática, especialista em golpes (Pix, falso parente, falsa central), nunca pede senha
- [x] **Memória** por `conversaId` (`MessageWindowChatMemory` + `MessageChatMemoryAdvisor`)
- [x] Chave **só** em `GROQ_API_KEY` (variável de ambiente)
- [x] Mensagem amigável se o Groq estiver fora do ar ou sem chave

**⭐ Bônus: ferramentas (`@Tool`)**
- [x] Consultar conta por número (**já dá para fazer**)
- [x] Consultar uma transação e ler seus `motivos` (depois da P2/P3)
- [x] Listar alertas da conta (depois da P3)
- [x] Testes do service com o `ChatClient` mockado

**💡 Plus**
- [x] No system prompt: o que fazer em caso de golpe (registrar B.O., acionar o **MED do Pix** em até 80 dias, trocar senhas) e orientar a usar o botão **"Estou sofrendo um golpe"**
- [x] 🕐 **"Foi você?"**: quando a cliente fala de uma transação em análise, a Elô mostra os motivos e pergunta se foi ela. Se ela confirmar, chama a `@Tool` `confirmarTransacaoPelaCliente(id)`, que libera a transação; se negar, chama `acionarEmergencia(contaId)`

---

### Parte 5: Login JWT, perfis e bloqueio de emergência

**⭐ Bônus: Login e perfis**
- [x] Dependências `spring-boot-starter-security` + `jjwt` 0.13.0
- [x] Entidade **`Usuario`**: login, senha (BCrypt), perfil (`CLIENTE`, `ANALISTA`, `ADMIN`), ligação opcional com `Cliente`
- [x] `POST /api/auth/login` devolve o token; filtro que valida o token
- [x] Segredo em `app.jwt.segredo=${JWT_SECRET}` (nunca no código)
- [x] Erros 401/403 no mesmo formato do `ErroResponse` (sem cair no erro genérico 500)
- [x] Botão **Authorize** no Swagger (`OpenApiConfig`)
- [x] Usuários de teste em `DadosIniciais` (um de cada perfil)
- [x] **Na integração:** fechar as rotas por perfil (tabela no `CONTRATO-API.md`)
- [x] Testes de geração e validação do token

**💡 Plus: "Estou sofrendo um golpe" (backend)**
- [x] `POST /api/contas/{id}/emergencia`: bloqueia a conta (reaproveita `ContaService.alterarStatus`) e passa as transações `EM_ANALISE` para `BLOQUEADA` (regra 14)
- [x] Devolve a confirmação e os próximos passos: *"Conta bloqueada. Registre um B.O. e peça o MED do Pix no app em até 80 dias."*
- [x] Teste da regra

---

### Parte 6: Front

React + Vite (estrutura da Belinessa), com a paleta da identidade visual (verde-água, amarelo e azul) e tema claro e escuro. Todas as telas usam a API real.

**⭐ Bônus: Front**
- [x] Tela de **login** (guarda o token)
- [x] Tela de **contas/extrato** (`GET /api/contas` já funciona!)
- [x] Tela de **nova transação**: ✅ aprovada · ⚠️ em análise · ❌ recusada
- [x] **Painel do analista**: alertas pendentes com os botões confirmar fraude / liberar
- [x] **Chat com a Elô** (gerar o `conversaId` uma vez e guardar no `localStorage`)
- [x] Mostrar o campo `mensagem` dos erros da API para a usuária
- [x] URL da API numa constante só (para trocar no deploy)

**💡 Plus**
- [x] Na transação em análise, mostrar a caixa **"Por que fui barrada?"** com a lista de `motivos`
- [x] Botão vermelho **"Estou sofrendo um golpe"** (pede confirmação, chama `/emergencia` e mostra os próximos passos)
- [x] Tela de **Madrugada Protegida** para ajustar o limite noturno
- [x] 🕐 **Painel antifraude** com gráfico (SVG próprio, sem biblioteca): fraudes por hora do dia, valor total retido, alertas pendentes

---

## 📅 Cronograma sugerido

| Quando | O quê |
|--------|-------|
| **Dom 6** | ✅ P1 pronta · cada uma lê o plano, cria sua branch e começa o que é independente |
| **Seg 7** | P2 abre o PR das **entidades até o meio-dia** · demais partes avançam em paralelo |
| **Ter 8** | PRs da P2, P3 e P4 na `main` · P5 fecha as rotas · P6 troca o mock pela API real · **à noite: integração geral** |
| **Qua 9** | Manhã: deploy + gravação do vídeo · **ensaio** |
| **Qui 10** | **Apresentação** 🎉 |

> ⚠️ **Se apertar, corte nesta ordem:** painel com gráficos 🕐 → "Foi você?" 🕐 → deploy.
> Nunca corte os obrigatórios nem os plus de prioridade alta, porque são a nossa história.

---

## 🧪 Definição de pronto (vale para todas)

- [ ] Roda com `.\mvnw.cmd spring-boot:run` sem erro
- [ ] Testes passando com `.\mvnw.cmd test`
- [ ] Endpoints aparecem e funcionam no Swagger
- [ ] Dado inválido ou regra quebrada **nunca** devolve 500: sempre mensagem clara
- [ ] Nenhuma chave/senha no código
- [ ] `CONTRATO-API.md` atualizado se algum JSON mudou
- [ ] PR para a `main` revisado por outra colega
- [ ] **Vários commits seus** na branch (requisito 8!)
