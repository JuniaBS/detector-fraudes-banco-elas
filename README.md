# 🛡️ Banco Elas: Sistema Bancário Antifraude

> **Equipe 3:**  Belinessa, Camila Lopes, Edlaine, Júnia, Vitoria Moraes(Karen) e Taomara

Banco digital que **protege a cliente contra golpes**. Além das operações de um banco (clientes, contas, depósitos, saques, Pix e TED), o sistema analisa cada transação com um **modelo de Machine Learning** treinado pela equipe e retém as suspeitas antes que o dinheiro saia da conta.

### 🧩 Módulos

| Módulo | O que faz |
|--------|-----------|
| 🏦 **Banco** | Clientes, contas e transações com regras de negócio (API Java/Spring) |
| 🔎 **Detector de fraudes** | Modelo de ML (Python) que calcula a probabilidade de fraude e explica o motivo da retenção |
| 🌙 **Madrugada Protegida** | Limite de Pix noturno, criado a partir do padrão de golpe que descobrimos nos dados |
| 💬 **Elô, a assistente** | Chat com IA (Spring AI + Groq) que orienta a cliente sobre golpes e transações retidas |
| 🚨 **Estou sofrendo um golpe** | Bloqueio de emergência da conta com orientação dos próximos passos |
| 🔐 **Acesso** | Login com JWT e perfis (cliente, analista e admin) |

> 📋 Andamento e divisão do trabalho: [`docs/PLANO.md`](docs/PLANO.md)

---

## 🔎 Módulo de ML: o detector de fraudes (Projeto 3)

- **Base de dados:** `transacoes_equipe_07.csv`: cerca de 1.300 transações simuladas de maio a outubro de 2026.
- **Desafio:** apenas **~4%** das transações são fraudes, e cada equipe tem um tipo de golpe diferente escondido na base.
- **Pista da equipe (Dica de Ouro 2):** criar a coluna **hora do dia**, extraída de `data_hora`.
- **Objetivo:** limpar os dados, descobrir o padrão do golpe, treinar e comparar modelos e salvar o melhor para uso no Projeto Final.

### 🔎 Padrão do golpe encontrado

As fraudes se concentram durante a madrugada, principalmente entre 0h e 4h, com maior ocorrência em transações via Pix.

---

## 📂 Estrutura do repositório

```
.
├── backend/                       # API Java/Spring Boot (Projeto Final)
│   ├── src/main/java/br/com/bancoelas/
│   │   ├── model/                 # Entidades JPA
│   │   ├── dto/                   # Dados de entrada e saída da API
│   │   ├── repository/            # Acesso ao banco
│   │   ├── service/               # Regras de negócio
│   │   ├── controller/            # Endpoints REST
│   │   ├── exception/             # Tratamento de erros
│   │   └── config/                # Swagger, CORS, dados iniciais
│   ├── Dockerfile                 # Imagem para o deploy
│   └── mvnw / mvnw.cmd            # Maven Wrapper (não precisa instalar o Maven)
├── frontend/                      # Front React + Vite (telas da cliente e da analista, chat com a Elô)
│   └── src/                       # telas/, componentes/, api.js (URL da API numa constante só)
├── ml/
│   ├── api/                       # API FastAPI do modelo (POST /prever) + requirements.txt
│   ├── Dockerfile                 # Imagem da API do modelo para o deploy
│   ├── projeto.ipynb              # Notebook com todas as etapas (limpeza → modelo → previsão)
│   ├── transacoes_equipe_07.csv   # Base de dados da equipe
│   ├── modelo_fraude.joblib       # Modelo treinado (gerado na Parte 5)
│   └── colunas.joblib             # Colunas usadas pelo modelo
├── docs/
│   ├── PLANO.md                   # Divisão do trabalho, dependências e tarefas
│   └── CONTRATO-API.md            # Endpoints e JSONs combinados com o front
├── CONTRIBUTING.md                # Como rodar, fluxo do Git e padrão de código
├── .env.example                   # Variáveis de ambiente (copiar para .env)
├── render.yaml                    # Deploy no Render (front + backend + ML + PostgreSQL)
├── requirements.txt               # Bibliotecas Python do notebook
└── README.md
```

---

## 🏗️ Arquitetura

```
 Front (Parte 6) ──HTTP + JWT──▶ API Java/Spring (porta 8080) ──POST /prever──▶ API Python/FastAPI (porta 8000)
                                   │  regras de negócio, perfis,                  modelo_fraude.joblib
                                   │  alertas, emergência                         (Random Forest do notebook)
                                   ├──▶ Banco: H2 (local) ou PostgreSQL (deploy)
                                   └──▶ Groq (Spring AI): assistente Elô com ferramentas (@Tool)
```

Como uma transferência é processada:

1. Regras de negócio (saldo, conta ativa, origem ≠ destino, **Madrugada Protegida**). Se alguma falha → **422** com mensagem clara.
2. O modelo de ML calcula a probabilidade de fraude. Se for **≥ 0,3**, a transação fica **EM_ANALISE** (**202**), o saldo **não** é movimentado, nasce um **alerta** e a resposta traz os **motivos** em português ("Por que fui barrada?").
3. A analista confirma a fraude (transação **BLOQUEADA**) ou libera (**APROVADA**, o dinheiro sai). A própria cliente também pode liberar pela Elô ("Foi você?").
4. Se a API Python estiver fora do ar, a transação **não cai**: fica em análise com o motivo "Análise automática indisponível".

---

## 🚀 Como rodar

**Pré-requisitos:** Java 17+ e Python 3.11+.

### 1. Variáveis de ambiente

O jeito mais fácil: copie `.env.example` para `.env` (na raiz do projeto) e preencha. O backend lê esse arquivo sozinho, e o `.env` nunca vai para o GitHub (está no `.gitignore`).

Ou, se preferir, use variáveis de ambiente (elas valem por cima do `.env`). No PowerShell, para a sessão atual:

```powershell
$env:JWT_SECRET="um-texto-aleatorio-com-pelo-menos-32-caracteres"   # obrigatório
$env:GROQ_API_KEY="sua-chave-do-groq"                              # opcional: sem ela a Elô responde uma mensagem amigável
```

| Variável | Para quê | Padrão |
|----------|----------|--------|
| `JWT_SECRET` | Assinar os tokens de login (32+ caracteres) | **obrigatória** |
| `GROQ_API_KEY` | Assistente Elô | vazia (Elô avisa que está sem chave) |
| `GROQ_MODELO` | Modelo do Groq usado pela Elô | `openai/gpt-oss-120b` |
| `ML_API_URL` | Endereço da API Python | `http://localhost:8000` |
| `CORS_ORIGENS` | Endereços do front liberados | `http://localhost:5173,...` |
| `APP_FUSO_HORARIO` | Fuso da Madrugada Protegida | `America/Sao_Paulo` |
| `SPRING_PROFILES_ACTIVE` | `postgres` para usar PostgreSQL | H2 em memória |
| `DB_URL` ou `DB_HOST`/`DB_PORT`/`DB_NAME`, `DB_USERNAME`, `DB_PASSWORD` | PostgreSQL | `localhost:5432/bancoelas` |

### 2. API do modelo de ML (Python)

```powershell
cd ml\api
py -3.11 -m venv .venv
.venv\Scripts\Activate.ps1
pip install -r requirements.txt
uvicorn main:app --port 8000
```

Teste em http://localhost:8000/docs (`GET /saude` devolve `{"status": "ok"}`).

### 3. API do banco (Java)

Em outro terminal (com as variáveis do passo 1):

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

- Swagger: http://localhost:8080/swagger-ui.html (faça login em `/api/auth/login` e cole o token no botão **Authorize**)
- Console do banco (H2): http://localhost:8080/h2-console (JDBC URL `jdbc:h2:mem:bancoelas`, usuário `sa`)
- Testes: `.\mvnw.cmd test` (não precisam do Python nem do Groq: os dois são "mockados")

### 4. Front

Precisa do [Node.js](https://nodejs.org) 20 ou mais novo. Com o backend rodando:

```bash
cd frontend
npm install
npm run dev
```

Abra http://localhost:5173 e use os botões de **acesso rápido** da tela de login. O botão ☾/☀ no topo troca entre o tema claro e o escuro (a escolha fica salva no navegador). O endereço da API fica em `src/api.js`; para apontar para outro backend, crie `frontend/.env` com `VITE_API_URL=https://sua-api` (modelo em `frontend/.env.example`).

| Perfil | Telas |
|--------|-------|
| Cliente | Saldo e extrato · Pix/TED/depósito/saque · "Por que fui barrada?" · Madrugada Protegida · "Estou sofrendo um golpe" · Elô |
| Analista | Alertas (confirmar fraude / liberar) · Painel antifraude com gráfico de suspeitas por hora · Simular golpe |
| Admin | Todas as contas + as telas da analista |

### 👩 Usuárias de teste (criadas ao subir com o banco vazio)

| Email | Senha | Perfil | Conta |
|-------|-------|--------|-------|
| `maria@bancoelas.com` | `cliente123` | CLIENTE | `10001-1` (68 anos, limite noturno R$ 5.000) |
| `ana@bancoelas.com` | `cliente123` | CLIENTE | `10002-2` (limite noturno padrão R$ 1.000) |
| `analista@bancoelas.com` | `analista123` | ANALISTA | painel de alertas |
| `admin@bancoelas.com` | `admin123` | ADMIN | tudo |

### 🎬 Roteiro da demonstração

Tudo isso tem botão no front; abaixo, as rotas para quem preferir o Swagger.

1. **Simular golpe:** botão "Simular golpe" (tela da Maria ou painel da analista) ou `POST /api/demo/simular-golpe` (sem login). Cria um Pix às 2h15 da conta da Maria para uma conta criada agora, com 90% do saldo, categoria "família" (golpe do falso parente). O modelo devolve **0,48**, a transação fica **EM_ANALISE** e a resposta mostra os 4 motivos.
2. **Painel da analista:** login como `analista@bancoelas.com` → `GET /api/alertas?status=PENDENTE` → `POST /api/alertas/{id}/confirmar` ou `/liberar`.
3. **Elô ("Foi você?"):** login como Maria → `POST /api/chat` perguntando "por que minha transferência ficou em análise?". A Elô consulta a transação, explica os motivos e pergunta se foi ela.
4. **Estou sofrendo um golpe:** `POST /api/contas/1/emergencia` como Maria → conta e transações em análise **BLOQUEADAS** + próximos passos (B.O., MED do Pix em até 80 dias).
5. **Madrugada Protegida:** entre 0h e 4h, um Pix acima do limite devolve **422**: "Por segurança, Pix de madrugada está limitado a R$ 1.000,00...". O limite é ajustado em `PATCH /api/contas/{id}/limite-noturno`.

### ☁️ Deploy

O arquivo [`render.yaml`](render.yaml) descreve o deploy no Render (front estático + API Java + API Python + PostgreSQL), com um `Dockerfile` em `backend/` e outro em `ml/`. Depois do primeiro deploy, preencha no painel:

- `bancoelas-api`: `ML_API_URL` (URL do `bancoelas-ml`), `GROQ_API_KEY` e `CORS_ORIGENS` (URL do `bancoelas-front`);
- `bancoelas-front`: `VITE_API_URL` (URL do `bancoelas-api`) e mande fazer um novo deploy do front.

---

## ⚙️ Como rodar o notebook de ML

**Pré-requisitos:** Python 3.11 ou superior e VS Code com as extensões *Python* e *Jupyter*. Se preferir, use o Jupyter Lab.

```powershell
# 1. Clonar o repositório
git clone https://github.com/JuniaBS/banco-elas.git
cd banco-elas

# 2. Criar e ativar o ambiente virtual
py -3.11 -m venv .venv
.venv\Scripts\Activate.ps1

# 3. Instalar as dependências
pip install -r requirements.txt
```

> 💡 Se o `pip` der erro de certificado (`CERTIFICATE_VERIFY_FAILED`), use:
> `pip install --use-feature=truststore -r requirements.txt`

**4.** Abra a pasta raiz do projeto no VS Code, abra `ml/projeto.ipynb`, clique em **Select Kernel** (canto superior direito) e escolha o `.venv`.

**5.** Rode tudo com **Restart → Run All**. O notebook deve rodar do começo ao fim sem erros.

---

## 🧭 Etapas do notebook

| Parte | Etapa | O que é feito |
|:-----:|-------|---------------|
| 1 | **Limpar a casa** | Encontrar e tratar as 5 sujeiras (vazios indevidos, grafia bagunçada, duplicadas e valores impossíveis). Cada decisão é explicada numa célula de texto. Tudo fica reunido na função `limpar(df)`. |
| 2 | **Investigar o golpe** | Taxa geral de fraude, `groupby` em várias colunas e criação da coluna `hora` para revelar o padrão. |
| 3 | **Primeiro modelo** | `DummyClassifier` como base de comparação e `DecisionTreeClassifier(max_depth=4)`, com regras (`export_text`), matriz de confusão e `classification_report`. |
| 4 | **Comparar modelos** | Validação cruzada (5 folds estratificados) entre Árvore e Floresta Aleatória, mais o teste **com e sem** a coluna nova. |
| 5 | **Salvar e prever** | Treino com 100% dos dados, salvamento de `modelo_fraude.joblib` e `colunas.joblib`, e função `prever(transacao)` testada com transações de exemplo. |

---

## 🗂️ Dicionário de dados

| Coluna | Descrição |
|--------|-----------|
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
| `idade_conta_destino_dias` | Idade da conta de destino em dias (vazia ➜ preenchida com `-1`) |
| `transacoes_24h` | Nº de operações da conta nas últimas 24h |
| **`suspeita`** 🎯 | **Alvo:** `1` = fraude, `0` = normal |
| `hora` ✨ | **Coluna criada pela equipe:** hora do dia (0–23) |

---

## 📊 Resultados

| Modelo | F1-Score (CV) |
|--------|:--------------:|
| Árvore de Decisão **com** `hora` | 0,742 |
| Árvore de Decisão **sem** `hora` | 0,797 |
| Floresta Aleatória **com** `hora` | 0,813 |
| Floresta Aleatória **sem** `hora` | 0,813 |

**Modelo escolhido:** Floresta Aleatória.

**Justificativa:** apresentou o melhor F1-Score na validação cruzada e manteve o mesmo desempenho com ou sem a variável `hora`.

Além da validação com o limiar padrão de 0,5, o notebook calcula novamente as métricas da Floresta usando probabilidades out-of-fold e o limiar de 0,3, que é o mesmo adotado no deploy. Essa análise permite comparar o modelo no cenário real de uso e mostra o compromisso entre detectar mais fraudes e gerar mais alertas falsos.

---

## 🔮 Como usar o modelo salvo

Depois de executar o notebook até a Parte 5 a partir da pasta raiz, os artefatos estarão em `ml/modelo_fraude.joblib` e `ml/colunas.joblib`. A função `prever` é criada no próprio notebook e recebe os dados de uma nova transação.

```python
import joblib
import pandas as pd

modelo = joblib.load("ml/modelo_fraude.joblib")
colunas = joblib.load("ml/colunas.joblib")

# No notebook, use a função prever() depois de executar as células da Parte 5:
# resultado = prever(transacao, limiar=0.3)
# print(resultado)
```

---

## 🛠️ Tecnologias

**Backend (API do banco)**

![Java](https://img.shields.io/badge/Java_17+-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot_4-6DB33F?style=for-the-badge&logo=springboot&logoColor=white)
![Spring Data JPA](https://img.shields.io/badge/Spring_Data_JPA-6DB33F?style=for-the-badge&logo=spring&logoColor=white)
![Spring Security](https://img.shields.io/badge/Spring_Security-6DB33F?style=for-the-badge&logo=springsecurity&logoColor=white)
![JWT](https://img.shields.io/badge/JWT-000000?style=for-the-badge&logo=jsonwebtokens&logoColor=white)
![Maven](https://img.shields.io/badge/Maven-C71A36?style=for-the-badge&logo=apachemaven&logoColor=white)
![JUnit](https://img.shields.io/badge/JUnit_5-25A162?style=for-the-badge&logo=junit5&logoColor=white)
![Swagger](https://img.shields.io/badge/Swagger-85EA2D?style=for-the-badge&logo=swagger&logoColor=black)

**Banco de dados**

![H2](https://img.shields.io/badge/H2-1F5DA8?style=for-the-badge)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-4169E1?style=for-the-badge&logo=postgresql&logoColor=white)

**Assistente virtual (IA generativa)**

![Spring AI](https://img.shields.io/badge/Spring_AI-6DB33F?style=for-the-badge&logo=spring&logoColor=white)
![Groq](https://img.shields.io/badge/Groq-F55036?style=for-the-badge)

**Machine Learning (detector de fraudes)**

![Python](https://img.shields.io/badge/Python-3776AB?style=for-the-badge&logo=python&logoColor=white)
![pandas](https://img.shields.io/badge/pandas-150458?style=for-the-badge&logo=pandas&logoColor=white)
![scikit-learn](https://img.shields.io/badge/scikit--learn-F7931E?style=for-the-badge&logo=scikitlearn&logoColor=white)
![FastAPI](https://img.shields.io/badge/FastAPI-009688?style=for-the-badge&logo=fastapi&logoColor=white)
![joblib](https://img.shields.io/badge/joblib-4B8BBE?style=for-the-badge)
![Matplotlib](https://img.shields.io/badge/Matplotlib-11557C?style=for-the-badge)
![seaborn](https://img.shields.io/badge/seaborn-4C72B0?style=for-the-badge)
![Jupyter](https://img.shields.io/badge/Jupyter-F37626?style=for-the-badge&logo=jupyter&logoColor=white)

**Ferramentas**

![Git](https://img.shields.io/badge/Git-F05032?style=for-the-badge&logo=git&logoColor=white)
![GitHub](https://img.shields.io/badge/GitHub-181717?style=for-the-badge&logo=github&logoColor=white)

**Front**

![React](https://img.shields.io/badge/React-20232A?style=for-the-badge&logo=react&logoColor=61DAFB)
![Vite](https://img.shields.io/badge/Vite-646CFF?style=for-the-badge&logo=vite&logoColor=white)
