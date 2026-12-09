# 📜 Contrato da API

Este documento é a referência combinada entre o backend e o front: quais endpoints existem e qual JSON cada um recebe e devolve.
**Tudo abaixo já está implementado** (✅) e coberto por testes. Mudou um campo? Atualize este arquivo no mesmo PR.

- Base local: `http://localhost:8080`
- Swagger (sempre atualizado): `http://localhost:8080/swagger-ui.html` (botão **Authorize**: cole só o token)
- Depois do login, envie em todas as chamadas: `Authorization: Bearer <token>`

---

## ❗ Formato padrão de erro (todas as rotas)

```json
{
  "timestamp": "2026-12-06T15:05:45.12",
  "status": 400,
  "erro": "Bad Request",
  "mensagem": "Dados inválidos. Verifique os campos informados.",
  "caminho": "/api/transacoes",
  "campos": { "valor": "O valor da transação deve ser maior que zero" }
}
```

| Status | Quando |
|:-----:|--------|
| 400 | Dado inválido (validação, JSON malformado, parâmetro errado). `campos` só aparece aqui |
| 401 | Sem token, token inválido/expirado ou senha errada |
| 403 | Perfil sem permissão, ou cliente tentando acessar conta de outra pessoa |
| 404 | Id/número não existe |
| 409 | Conflito no banco |
| 422 | Regra de negócio quebrada |
| 500 | Erro inesperado (mensagem genérica, detalhes só no log) |

> **Front:** mostre sempre o campo `mensagem` para a usuária e, se houver `campos`, a mensagem embaixo de cada input.

---

## 🔐 Autenticação ✅

| Método | Rota | Descrição |
|-------|------|-----------|
| POST | `/api/auth/login` | Login (livre) |
| POST | `/api/auth/cadastro` | Cria o acesso (perfil CLIENTE) de uma cliente já cadastrada (livre) |

```json
// POST /api/auth/login   ("login" também é aceito no lugar de "email")
{ "email": "analista@bancoelas.com", "senha": "analista123" }

// resposta
{ "token": "eyJhbGciOi...", "tipo": "Bearer", "perfil": "ANALISTA",
  "nome": "Bia Analista", "email": "analista@bancoelas.com" }

// POST /api/auth/cadastro  -> 201 sem corpo
{ "email": "maria@email.com", "senha": "minhasenha", "cpf": "12345678900" }
```

Usuárias de teste: `maria@bancoelas.com` / `cliente123` (CLIENTE), `ana@bancoelas.com` / `cliente123` (CLIENTE),
`analista@bancoelas.com` / `analista123` (ANALISTA), `admin@bancoelas.com` / `admin123` (ADMIN).

### Quem pode o quê

| Rota | CLIENTE | ANALISTA | ADMIN |
|------|:------:|:--------:|:-----:|
| `/api/auth/**`, Swagger, `/api/demo/**`, `POST /api/clientes` | livre | livre | livre |
| `GET /api/contas/**`, `GET /api/transacoes/**` | só as suas | todas | todas |
| `POST /api/transacoes` | só das suas contas | ❌ | ✅ |
| `/api/alertas/**`, `GET /api/clientes/**` | ❌ | ✅ | ✅ |
| `POST /api/contas` (abrir), `DELETE /api/contas/{id}` (encerrar) | ❌ | ❌ | ✅ |
| `PATCH /api/contas/{id}/status` (bloquear/desbloquear) | ❌ | ✅ | ✅ |
| `POST /api/contas/{id}/emergencia`, `PATCH /api/contas/{id}/limite-noturno` | só a sua conta | ❌ | ✅ |
| `/api/chat` | ✅ | ✅ | ✅ |

---

## 🏦 Contas ✅

| Método | Rota | Descrição |
|-------|------|-----------|
| POST | `/api/contas` | Abrir conta |
| GET | `/api/contas` | Listar (cliente recebe só as suas) |
| GET | `/api/contas/{id}` | Buscar por id |
| GET | `/api/contas/numero/{numero}` | Buscar por número |
| GET | `/api/contas/{id}/transacoes` | Extrato (mais recentes primeiro) |
| PATCH | `/api/contas/{id}/status` | Bloquear/desbloquear: `{ "status": "BLOQUEADA" }` |
| PATCH | `/api/contas/{id}/limite-noturno` | 💡 Ajustar o limite do Modo Madrugada Protegida |
| POST | `/api/contas/{id}/emergencia` | 💡 "Estou sofrendo um golpe" |
| DELETE | `/api/contas/{id}` | Encerrar (só com saldo zerado) |

```json
// POST /api/contas   (clienteId é opcional)
{ "numero": "12345-6", "tipo": "CORRENTE", "saldoInicial": 1500.00, "clienteId": 1 }

// resposta (ContaResponse)
{ "id": 1, "numero": "12345-6", "tipo": "CORRENTE", "saldo": 1500.00, "status": "ATIVA",
  "dataCriacao": "2026-12-06T15:05:43.62", "cliente": { "id": 1, "nome": "Maria Souza" },
  "limitePixNoturno": 1000.00 }
```

`tipo`: `CORRENTE` | `POUPANCA` · `status`: `ATIVA` | `BLOQUEADA` | `ENCERRADA`

### 💡 Modo Madrugada Protegida

```json
// PATCH /api/contas/{id}/limite-noturno
{ "limitePixNoturno": 500.00 }
// resposta: ContaResponse atualizada
```

Pix entre 0h e 3h59 (horário de Brasília) acima do limite devolve **422**:
`"Por segurança, Pix de madrugada está limitado a R$ 500,00. Ajuste seu limite ou tente após as 4h."`
O limite padrão é R$ 1.000,00 e vale só para Pix (TED segue para o modelo de ML).

### 💡 Estou sofrendo um golpe

```json
// POST /api/contas/{id}/emergencia   (sem corpo)
{ "contaId": 1, "numero": "10001-1", "status": "BLOQUEADA", "transacoesBloqueadas": 1,
  "mensagem": "Conta bloqueada. Registre um B.O. e peça o MED do Pix no app em até 80 dias.",
  "proximosPassos": [
    "Registre um boletim de ocorrência.",
    "Peça a devolução pelo MED do Pix no app em até 80 dias.",
    "Troque suas senhas e não atenda ligações pedindo códigos."
  ] }
```

Atalho: `POST /api/emergencia/bloquear-conta` (CLIENTE) bloqueia todas as contas da cliente logada e devolve uma lista nesse formato.

---

## 👩 Clientes ✅

| Método | Rota | Descrição |
|-------|------|-----------|
| POST | `/api/clientes` | Cadastrar (CPF único, 18 anos ou mais) |
| GET | `/api/clientes` | Listar |
| GET | `/api/clientes/{id}` | Buscar |
| GET | `/api/clientes/{id}/contas` | Contas da cliente |

```json
// POST /api/clientes
{ "nome": "Maria Souza", "cpf": "12345678900", "dataNascimento": "1958-03-10",
  "email": "maria@email.com", "telefone": "61999990000" }

// resposta (201)
{ "id": 1, "nome": "Maria Souza", "cpf": "123.***.***-00", "idade": 68,
  "email": "maria@email.com", "telefone": "61999990000" }
```

---

## 💸 Transações ✅

| Método | Rota | Descrição |
|-------|------|-----------|
| POST | `/api/transacoes` | Depósito, saque ou transferência |
| GET | `/api/transacoes` | Listar (cliente recebe só as suas). Filtro: `?status=EM_ANALISE` |
| GET | `/api/transacoes/{id}` | Detalhe |
| GET | `/api/contas/{id}/transacoes` | Extrato da conta |

```json
// POST /api/transacoes
//   TRANSFERENCIA: contaOrigemId + contaDestinoId (ou contaDestinoNumero), modalidade PIX (padrão) ou TED
//   DEPOSITO: só contaDestinoId · SAQUE: só contaOrigemId
{ "contaOrigemId": 1, "contaDestinoId": 2, "tipo": "TRANSFERENCIA",
  "modalidade": "PIX", "categoria": "OUTROS", "valor": 4800.00, "descricao": "opcional" }

// resposta: 201 se APROVADA, 202 se EM_ANALISE
{ "id": 10, "contaOrigem": "10001-1", "contaDestino": "10002-2", "tipo": "TRANSFERENCIA",
  "modalidade": "PIX", "categoria": "OUTROS", "valor": 4800.00, "dataHora": "2026-12-06T02:15:00",
  "status": "EM_ANALISE", "probabilidadeFraude": 0.87,
  "motivos": [
    "Transação feita de madrugada (entre 0h e 4h)",
    "Conta de destino criada há menos de 30 dias",
    "Primeira transferência para este destino"
  ],
  "descricao": null,
  "mensagem": "Transação retida para análise de segurança. Nenhum valor saiu da sua conta." }
```

> No Pix, a cliente não enxerga o id das contas de outras pessoas: o front manda `"contaDestinoNumero": "10002-2"`
> no lugar de `contaDestinoId`. Número que não existe devolve **404**.

> 💡 `motivos` é a resposta para **"Por que fui barrada?"**: o front mostra a lista e a assistente lê a mesma lista. Vem vazia quando a transação é aprovada. `probabilidadeFraude` é `null` em depósitos e saques (só transferências passam pelo modelo).

- `tipo`: `DEPOSITO` | `SAQUE` | `TRANSFERENCIA`
- `modalidade`: `PIX` | `TED` | `NAO_SE_APLICA`
- `categoria`: `CONTAS` | `DEPOSITO` | `EDUCACAO` | `FAMILIA` | `LAZER` | `MERCADO` | `OUTROS` | `SALARIO` | `SAUDE` | `TRANSPORTE`
- `status`: `APROVADA` | `EM_ANALISE` | `BLOQUEADA` | `RECUSADA`

Regras (422 salvo indicação): valor > 0 (**400**), saldo suficiente, origem ≠ destino, conta bloqueada/encerrada não movimenta, Madrugada Protegida.

---

## 🚨 Alertas de fraude ✅ (ANALISTA/ADMIN)

| Método | Rota | Descrição |
|-------|------|-----------|
| GET | `/api/alertas?status=PENDENTE` | Listar alertas (`PENDENTE` \| `CONFIRMADA` \| `DESCARTADA`) |
| GET | `/api/alertas/{id}` | Detalhe |
| POST | `/api/alertas/{id}/confirmar` | É fraude: transação vira `BLOQUEADA` |
| POST | `/api/alertas/{id}/liberar` | Não é fraude: transação vira `APROVADA` e movimenta o saldo |

Alerta já analisado devolve **422** se for analisado de novo.

```json
// GET /api/alertas
[{ "id": 3, "transacaoId": 10, "contaOrigem": "10001-1", "valor": 4800.00,
   "probabilidade": 0.87, "motivos": ["Transação feita de madrugada (entre 0h e 4h)"],
   "dataHora": "2026-12-06T02:15:00", "status": "PENDENTE" }]
```

---

## 💬 Assistente Elô ✅

| Método | Rota | Descrição |
|-------|------|-----------|
| POST | `/api/chat` | Enviar mensagem para a assistente |

```json
// requisição (o front gera o conversaId uma vez e guarda no localStorage)
{ "conversaId": "b7c1e0f2-...", "mensagem": "Por que minha transferência ficou em análise?" }

// resposta
{ "conversaId": "b7c1e0f2-...", "resposta": "Oi! Sou a Elô ..." }
```

Ferramentas (`@Tool`) que a Elô usa sozinha, sempre limitadas às contas de quem está logada:
`minhasContas`, `consultarConta`, `consultarTransacao`, `transacoesEmAnalise`, `listarAlertasDaConta`,
`confirmarTransacaoPelaCliente` (💡 "Foi você?": libera a transação) e `acionarEmergencia`.
Não existe endpoint novo para isso: tudo acontece dentro do `/api/chat`.

---

## 🎬 Demonstração ✅ (livre)

| Método | Rota | Descrição |
|-------|------|-----------|
| POST | `/api/demo/simular-golpe` | Pix às 2h15 para uma conta recém-criada, com 90% do saldo (limitado ao limite noturno), categoria FAMILIA |

Parâmetro opcional `?contaOrigemId=1` (padrão: conta `10001-1`). Resposta: a `TransacaoResponse` criada
(com o modelo do notebook: `EM_ANALISE`, probabilidade 0,48 e os motivos).
