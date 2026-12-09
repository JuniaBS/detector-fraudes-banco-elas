# Front do Banco Elas

React + Vite. Telas da cliente (saldo, extrato, Pix, "Por que fui barrada?", Madrugada Protegida, "Estou sofrendo um golpe"),
da analista (alertas e painel antifraude) e o chat com a Elô.

```bash
npm install
npm run dev     # http://localhost:5173 (o backend precisa estar em http://localhost:8080)
npm run lint
npm run build   # gera dist/ para o deploy
```

- Endereço da API: `src/api.js` (`VITE_API_URL`, padrão `http://localhost:8080`). Modelo em `.env.example`.
- JSONs: [`docs/CONTRATO-API.md`](../docs/CONTRATO-API.md).

| Pasta | O que tem |
|-------|-----------|
| `src/api.js` | `fetch` com o token JWT, erros no formato `ErroResponse` e volta ao login quando o token vence |
| `src/formato.js` | Reais, datas, nomes dos status e categorias |
| `src/telas/` | `Login`, `Contas` (cliente e admin), `Alertas` e `Painel` (analista) |
| `src/componentes/` | Modais de transação, Madrugada Protegida e emergência, chat da Elô e peças básicas |
