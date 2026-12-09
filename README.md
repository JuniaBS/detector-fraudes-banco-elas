# 🛡️ Banco Elas: banco digital antifraude

> Um banco que segura o golpe **antes** de o dinheiro sair da conta e explica para a cliente, em português claro, por que a transação foi retida.

**Equipe 3:** Belinessa · Camila Lopes · Edlaine · Júnia · Vitoria Moraes (Karen) · Taomara

![Transação retida com a explicação "Por que fui barrada?"](docs/imagens/por-que-fui-barrada.png)

<details>
<summary><strong>Sumário</strong></summary>

- [O problema](#-o-problema)
- [O que o sistema faz](#-o-que-o-sistema-faz)
- [Telas](#️-telas)
- [Arquitetura](#️-arquitetura)
- [Regras de negócio](#-regras-de-negócio)
- [Modelo de Machine Learning](#-modelo-de-machine-learning)
- [Elô, a assistente virtual](#-elô-a-assistente-virtual)
- [Segurança e perfis](#-segurança-e-perfis)
- [Como rodar](#-como-rodar)
- [Roteiro da demonstração](#-roteiro-da-demonstração)
- [Testes](#-testes)
- [Deploy](#️-deploy)
- [Tecnologias](#️-tecnologias)
- [Requisitos do projeto](#-requisitos-do-projeto)

</details>

---

## 🎯 O problema

Golpes como o do **falso parente** ("mãe, troquei de número, me faz um Pix?") e da **falsa central** fazem a cliente transferir o próprio dinheiro. Para o banco, a operação parece legítima: é a dona da conta quem está fazendo o Pix.

Analisando a base de transações da equipe, descobrimos o padrão: **as fraudes se concentram entre 0h e 4h, quase sempre em Pix, para contas recém-criadas e com valor alto em relação ao saldo.**

## 💡 O que o sistema faz

| Funcionalidade | Como funciona |
|---|---|
| 🏦 **Banco completo** | Clientes, contas, depósitos, saques, Pix e TED, com 14 regras de negócio |
| 🔎 **Detector de fraudes** | Toda transferência passa por um modelo de ML treinado pela equipe; acima de 30% de risco, a transação fica **em análise** e nenhum valor sai |
| ❓ **Por que fui barrada?** | A cliente vê os motivos da retenção em linguagem simples ("conta de destino criada há menos de 30 dias") |
| 🚨 **Painel da analista** | Alertas com o risco e os motivos; a analista confirma a fraude ou libera a transação |
| 🌙 **Madrugada Protegida** | Limite de Pix entre 0h e 4h, ajustável pela cliente, criado a partir do padrão encontrado nos dados |
| 💬 **Elô** | Assistente com IA que explica a retenção, pergunta *"foi você?"* e libera ou bloqueia a transação pelo chat |
| 🆘 **Estou sofrendo um golpe** | Bloqueio da conta em um clique, com os próximos passos (B.O. e MED do Pix) |
| 📊 **Painel antifraude** | Valor protegido, alertas pendentes e gráfico de suspeitas por hora do dia |

## 🖥️ Telas

<table>
  <tr>
    <td width="50%"><img src="docs/imagens/conta-cliente.png" alt="Conta da cliente com saldo, extrato e aviso de transação em análise"><br><sub><b>Cliente:</b> saldo, extrato e aviso de transação em análise</sub></td>
    <td width="50%"><img src="docs/imagens/elo.png" alt="Elô explicando por que a transação ficou em análise"><br><sub><b>Elô:</b> consulta a transação e explica os motivos</sub></td>
  </tr>
  <tr>
    <td width="50%"><img src="docs/imagens/alertas.png" alt="Alertas de fraude da analista no tema escuro"><br><sub><b>Analista:</b> alertas com risco e motivos (tema escuro)</sub></td>
    <td width="50%"><img src="docs/imagens/painel-escuro.png" alt="Painel antifraude com gráfico de suspeitas por hora"><br><sub><b>Painel antifraude:</b> suspeitas por hora do dia</sub></td>
  </tr>
</table>

O front tem **tema claro e escuro** e funciona no celular.

## 🏗️ Arquitetura

```mermaid
flowchart LR
    F["Front<br/>React + Vite"] -- "HTTP + JWT" --> A["API do banco<br/>Java · Spring Boot"]
    A -- "POST /prever" --> M["API do modelo<br/>Python · FastAPI"]
    M --- J[("modelo_fraude.joblib<br/>Random Forest")]
    A --- D[("Banco de dados<br/>H2 · PostgreSQL")]
    A -- "Spring AI" --> G["Groq<br/>assistente Elô"]
    G -. "@Tool" .-> A
```

A API Java segue as camadas **model → repository → service → controller**, com DTOs na entrada e na saída e um `GlobalExceptionHandler` que transforma qualquer erro numa resposta clara no mesmo formato (`mensagem`, `status`, `campos`).

### Como uma transferência é analisada

```mermaid
sequenceDiagram
    actor C as Cliente
    participant API as API do banco
    participant ML as API do modelo
    actor AN as Analista
    C->>API: Pix de R$ 4.680 às 2h15
    API->>API: Regras de negócio (saldo, conta ativa, Madrugada Protegida)
    API->>ML: Dados da transação
    ML-->>API: Probabilidade de fraude: 0,48
    API-->>C: 202 · EM_ANALISE + motivos ("Por que fui barrada?")
    Note over API: Saldo não é movimentado e um alerta é criado
    alt Analista ou a própria cliente (pela Elô) confirma
        AN->>API: Liberar
        API-->>C: APROVADA · o dinheiro sai
    else É golpe
        AN->>API: Confirmar fraude
        API-->>C: BLOQUEADA · nenhum valor sai
    end
```

Se a API do modelo estiver fora do ar, a transferência **não é aprovada às cegas**: fica em análise com o motivo "Análise automática indisponível".

## 📏 Regras de negócio

| # | Regra | Resposta |
|:-:|---|:-:|
| 1 | Duas contas não podem ter o mesmo número | 422 |
| 2 | Conta só pode ser encerrada com saldo zerado | 422 |
| 3 | Conta encerrada não muda mais de status | 422 |
| 4 | Valor da transação deve ser maior que zero | 400 |
| 5 | Saque ou transferência não pode ser maior que o saldo | 422 |
| 6 | Conta de origem e de destino não podem ser a mesma | 422 |
| 7 | Conta bloqueada ou encerrada não movimenta dinheiro | 422 |
| 8 | CPF da cliente é único | 422 |
| 9 | Cliente precisa ter 18 anos ou mais | 422 |
| 10 | **Madrugada Protegida:** Pix entre 0h e 4h não pode passar do limite noturno da conta | 422 |
| 11 | Transferência com risco de fraude ≥ 30% fica em análise e **não movimenta o saldo** | 202 |
| 12 | Alerta já analisado não pode ser analisado de novo | 422 |
| 13 | Só analista ou admin decide sobre alertas | 403 |
| 14 | **Emergência:** a conta é bloqueada e as transações em análise também | 200 |

Todas têm teste automatizado. Dado inválido ou regra quebrada **nunca** devolve um erro 500 genérico.

## 🔎 Modelo de Machine Learning

O modelo foi treinado pela equipe no notebook [`ml/projeto.ipynb`](ml/projeto.ipynb), com a base `transacoes_equipe_07.csv`: cerca de 1.300 transações simuladas de maio a outubro de 2026, das quais só **~4% são fraudes**.

| Etapa | O que foi feito |
|---|---|
| 1. Limpeza | Tratamento de vazios, grafias diferentes, duplicadas e valores impossíveis, reunido na função `limpar(df)` |
| 2. Investigação | Taxa de fraude por coluna e criação da coluna **hora do dia**, que revelou o golpe de madrugada |
| 3. Primeiro modelo | `DummyClassifier` como base e árvore de decisão (`max_depth=4`) com as regras aprendidas |
| 4. Comparação | Validação cruzada estratificada (5 folds): árvore × floresta aleatória, com e sem a coluna `hora` |
| 5. Entrega | Modelo final salvo em `modelo_fraude.joblib` e `colunas.joblib`, servido pela API em [`ml/api`](ml/api) |

| Modelo | F1-Score (validação cruzada) |
|---|:-:|
| Árvore de decisão, com `hora` | 0,742 |
| Árvore de decisão, sem `hora` | 0,797 |
| **Floresta aleatória, com `hora`** | **0,813** |
| Floresta aleatória, sem `hora` | 0,813 |

**Modelo escolhido: floresta aleatória.** Teve o melhor F1 e se manteve estável. Como as fraudes são raras, a acurácia não serve de métrica; usamos F1, precisão e recall. Em produção, o limiar de decisão é **0,3** em vez de 0,5, para pegar mais golpes, e o notebook mostra esse compromisso com probabilidades *out-of-fold*.

Os **motivos** mostrados à cliente vêm das regras que a árvore aprendeu (`export_text`): madrugada, conta de destino nova, primeiro envio para o destino e valor alto em relação ao saldo.

<details>
<summary><strong>Dicionário de dados</strong></summary>

| Coluna | Descrição |
|---|---|
| `id_transacao` | Identificador único da operação |
| `data_hora` | Data e horário da transação |
| `conta_origem` | Conta da cliente que fez a operação |
| `idade_cliente` | Idade da titular, em anos |
| `tipo_conta` | `corrente` ou `poupanca` |
| `tipo_transacao` | `deposito`, `saque` ou `transferencia` |
| `modalidade` | `pix`, `ted` ou `nao_se_aplica` |
| `categoria` | Categoria do gasto (ex.: `mercado`, `salario`) |
| `valor` | Valor movimentado (R$) |
| `saldo_antes` | Saldo antes da operação |
| `conta_destino` | Conta que recebeu (vazia se não for transferência) |
| `destino_novo` | `sim` se a cliente nunca transferiu para essa conta |
| `idade_conta_destino_dias` | Idade da conta de destino em dias (vazia ➜ `-1`) |
| `transacoes_24h` | Nº de operações da conta nas últimas 24h |
| **`suspeita`** 🎯 | **Alvo:** `1` = fraude, `0` = normal |
| `hora` ✨ | **Criada pela equipe:** hora do dia (0–23) |

</details>

## 💬 Elô, a assistente virtual

Chat feito com **Spring AI** e o modelo `openai/gpt-oss-120b` no **Groq**.

- **Personalidade:** acolhedora, calma e didática. Especialista em golpes bancários, nunca pede senha ou código e orienta B.O. e MED do Pix em até 80 dias.
- **Memória:** lembra a conversa. A memória é separada por usuária, então ninguém lê a conversa de outra pessoa.
- **Ferramentas (`@Tool`):** consulta os dados reais de quem está logada, e só dela:

| Ferramenta | O que faz |
|---|---|
| `minhasContas` · `consultarConta` | Contas, saldo e limite noturno |
| `consultarTransacao` · `transacoesEmAnalise` | Transações e os motivos da retenção |
| `listarAlertasDaConta` | Alertas de fraude da conta |
| `confirmarTransacaoPelaCliente` | **"Foi você?":** se a cliente diz que sim, libera a transação |
| `acionarEmergencia` | Se ela não reconhece a transação, bloqueia a conta (com confirmação) |

## 🔐 Segurança e perfis

Login com **JWT** e senhas com **BCrypt**. Cada rota verifica o perfil, e a cliente só enxerga e movimenta as próprias contas.

| Ação | Cliente | Analista | Admin |
|---|:-:|:-:|:-:|
| Ver contas e transações | só as suas | todas | todas |
| Fazer transações, ajustar o limite noturno, acionar a emergência | só nas suas | — | ✅ |
| Analisar alertas (confirmar ou liberar) | — | ✅ | ✅ |
| Bloquear e desbloquear contas | — | ✅ | ✅ |
| Abrir e encerrar contas | — | — | ✅ |
| Conversar com a Elô | ✅ | ✅ | ✅ |

Endpoints e exemplos de JSON: [`docs/CONTRATO-API.md`](docs/CONTRATO-API.md) e o **Swagger** em `/swagger-ui.html`.

## 🚀 Como rodar

**Pré-requisitos:** Java 17+, Python 3.11+ e Node.js 20+.

### 1. Configuração

Copie `.env.example` para `.env`, na raiz do projeto, e preencha. O backend lê esse arquivo sozinho, e ele **nunca vai para o GitHub** (está no `.gitignore`).

| Variável | Para quê | Padrão |
|---|---|---|
| `JWT_SECRET` | Assinar os tokens de login (32+ caracteres) | **obrigatória** |
| `GROQ_API_KEY` | Assistente Elô ([crie aqui](https://console.groq.com/keys)) | sem ela, a Elô avisa que está sem chave |
| `GROQ_MODELO` | Modelo do Groq | `openai/gpt-oss-120b` |
| `ML_API_URL` | Endereço da API do modelo | `http://localhost:8000` |
| `CORS_ORIGENS` | Endereços do front liberados | `http://localhost:5173` |
| `APP_FUSO_HORARIO` | Fuso da Madrugada Protegida | `America/Sao_Paulo` |
| `SPRING_PROFILES_ACTIVE` | `postgres` para usar PostgreSQL | H2 em memória |
| `DB_URL` ou `DB_HOST`/`DB_PORT`/`DB_NAME`, `DB_USERNAME`, `DB_PASSWORD` | PostgreSQL | `localhost:5432/bancoelas` |

As mesmas variáveis também podem ser definidas no sistema; nesse caso, elas valem por cima do `.env`.

### 2. API do modelo (Python)

```powershell
cd ml\api
py -3.11 -m venv .venv
.venv\Scripts\Activate.ps1
pip install -r requirements.txt
uvicorn main:app --port 8000
```

### 3. API do banco (Java)

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

- Swagger: http://localhost:8080/swagger-ui.html (faça login em `/api/auth/login` e cole o token em **Authorize**)
- Console do H2: http://localhost:8080/h2-console (JDBC URL `jdbc:h2:mem:bancoelas`, usuário `sa`)

### 4. Front

```powershell
cd frontend
npm install
npm run dev
```

Abra http://localhost:5173 e entre pelos botões de **acesso rápido**. Para usar outro backend, crie `frontend/.env` com `VITE_API_URL=https://sua-api`.

### Usuárias de teste

Criadas automaticamente quando o banco está vazio:

| E-mail | Senha | Perfil | Conta |
|---|---|---|---|
| `maria@bancoelas.com` | `cliente123` | Cliente | `10001-1` (limite noturno R$ 5.000) |
| `ana@bancoelas.com` | `cliente123` | Cliente | `10002-2` (limite noturno R$ 1.000) |
| `analista@bancoelas.com` | `analista123` | Analista | painel de alertas |
| `admin@bancoelas.com` | `admin123` | Admin | tudo |

<details>
<summary><strong>Rodar o notebook de ML</strong></summary>

```powershell
git clone https://github.com/JuniaBS/detector-fraudes-banco-elas.git
cd detector-fraudes-banco-elas
py -3.11 -m venv .venv
.venv\Scripts\Activate.ps1
pip install -r requirements.txt
```

Abra `ml/projeto.ipynb` no VS Code (extensões *Python* e *Jupyter*), escolha o `.venv` em **Select Kernel** e rode **Restart → Run All**.

> Se o `pip` der erro de certificado (`CERTIFICATE_VERIFY_FAILED`), use `pip install --use-feature=truststore -r requirements.txt`.

</details>

## 🎬 Roteiro da demonstração

1. **Golpe:** entre como **Maria** e clique em **Simular golpe**. Um Pix às 2h15, de 90% do saldo, para uma conta criada agora (o golpe do falso parente). O modelo calcula **48%** de risco, a transação fica **em análise** e aparece o **"Por que fui barrada?"**.
2. **Elô:** pergunte *"por que minha transação ficou em análise?"*. Ela consulta a transação, explica os motivos e pergunta se foi a Maria. Respondendo *"fui eu"*, ela libera.
3. **Analista:** simule outro golpe, entre como **Bia** e, em **Alertas**, confirme a fraude ou libere a transação. Em **Painel antifraude**, aparece o pico de suspeitas na madrugada.
4. **Emergência:** entre como **Ana** e clique em **Estou sofrendo um golpe**. A conta e as transações em análise são bloqueadas, e a tela mostra os próximos passos.
5. **Madrugada Protegida:** entre 0h e 4h, um Pix acima do limite é recusado na hora; o limite é ajustado pelo botão 🌙.

## 🧪 Testes

```powershell
cd backend
.\mvnw.cmd test
```

São **72 testes** (JUnit 5 e Mockito): todas as regras de negócio, o cálculo dos motivos, a integração com a API do modelo (inclusive fora do ar), JWT, as ferramentas da Elô e um teste de ponta a ponta (login → transação suspeita → alerta → liberação). Os testes não precisam do Python nem do Groq.

## ☁️ Deploy

O [`render.yaml`](render.yaml) descreve o deploy no Render: front estático, API Java e API do modelo (cada uma com seu `Dockerfile`) e PostgreSQL. Depois do primeiro deploy, preencha no painel:

- `bancoelas-api`: `ML_API_URL`, `GROQ_API_KEY` e `CORS_ORIGENS`;
- `bancoelas-front`: `VITE_API_URL` e faça um novo deploy do front.

## 🛠️ Tecnologias

| Camada | Tecnologias |
|---|---|
| **API do banco** | Java 17 · Spring Boot 4 · Spring Data JPA · Spring Security · JWT · Bean Validation · Maven |
| **Assistente** | Spring AI 2 · Groq (`openai/gpt-oss-120b`) |
| **Machine Learning** | Python · pandas · scikit-learn · Matplotlib · seaborn · Jupyter · joblib · FastAPI |
| **Front** | React 19 · Vite |
| **Banco de dados** | H2 (desenvolvimento) · PostgreSQL (deploy) |
| **Qualidade e documentação** | JUnit 5 · Mockito · ESLint · Swagger (springdoc) |
| **Infraestrutura** | Docker · Render · Git e GitHub |

<details>
<summary><strong>Estrutura do repositório</strong></summary>

```
.
├── backend/                  API Java/Spring Boot
│   └── src/main/java/br/com/bancoelas/
│       ├── model/            Entidades JPA
│       ├── dto/              Entrada e saída da API
│       ├── repository/       Acesso ao banco
│       ├── service/          Regras de negócio, análise de fraude e Elô
│       ├── controller/       Endpoints REST
│       ├── exception/        Tratamento de erros
│       └── config/           Segurança, JWT, CORS, Swagger e dados iniciais
├── frontend/                 Front React + Vite (telas, componentes e tema)
├── ml/
│   ├── projeto.ipynb         Notebook: limpeza → investigação → modelos
│   ├── transacoes_equipe_07.csv
│   ├── modelo_fraude.joblib  Modelo treinado
│   ├── colunas.joblib        Colunas usadas pelo modelo
│   └── api/                  API FastAPI que serve o modelo (POST /prever)
├── docs/
│   ├── CONTRATO-API.md       Endpoints e JSONs
│   ├── PLANO.md              Divisão do trabalho e andamento
│   └── imagens/              Prints do sistema
├── .env.example              Modelo das variáveis de ambiente
├── render.yaml               Deploy no Render
└── CONTRIBUTING.md           Fluxo de Git e padrões de código
```

</details>

## ✅ Requisitos do projeto

| Requisito | Onde está |
|---|---|
| API Java/Spring em camadas | [`backend/`](backend/src/main/java/br/com/bancoelas): model, dto, repository, service, controller |
| 2+ entidades com JPA | 5 entidades: `Cliente`, `Conta`, `Transacao`, `AlertaFraude`, `Usuario` |
| Erros com mensagem clara | `GlobalExceptionHandler`: 400, 401, 403, 404, 409 e 422 no mesmo formato |
| Assistente com Spring AI, personalidade e memória | [Elô](#-elô-a-assistente-virtual) |
| Modelo de ML em Python na pasta `ml/` | [`ml/projeto.ipynb`](ml/projeto.ipynb) + `.joblib` |
| Nenhuma chave no GitHub | `.env` no `.gitignore`; chaves só em variáveis de ambiente |
| 5+ regras de negócio | [14 regras](#-regras-de-negócio) |
| ⭐ Login JWT · perfis e permissões | [Segurança e perfis](#-segurança-e-perfis) |
| ⭐ Testes unitários | [72 testes](#-testes) |
| ⭐ Front | [`frontend/`](frontend) |
| ⭐ Ferramentas na assistente (`@Tool`) | 7 ferramentas da Elô |
| ⭐ Swagger | `/swagger-ui.html` |
| ⭐ Deploy | [`render.yaml`](render.yaml) |

---

<sub>Projeto final da equipe 3 · 2026</sub>
