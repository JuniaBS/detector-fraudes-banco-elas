// Todas as chamadas ao backend passam por aqui.
// URL da API numa constante só: no deploy, defina VITE_API_URL (ex.: https://banco-elas-api.onrender.com).
export const API_URL = (import.meta.env.VITE_API_URL ?? 'http://localhost:8080').replace(/\/$/, '')

const CHAVE_SESSAO = 'bancoElas:sessao'

export function lerSessao() {
  try {
    return JSON.parse(localStorage.getItem(CHAVE_SESSAO))
  } catch {
    return null
  }
}

export function salvarSessao(sessao) {
  localStorage.setItem(CHAVE_SESSAO, JSON.stringify(sessao))
}

export function apagarSessao() {
  localStorage.removeItem(CHAVE_SESSAO)
}

/** Erro no formato ErroResponse do backend: mensagem para a usuária e, no 400, os campos. */
export class ErroApi extends Error {
  constructor(status, corpo) {
    super(corpo?.mensagem || mensagemPadrao(status))
    this.status = status
    this.campos = corpo?.campos ?? {}
  }
}

function mensagemPadrao(status) {
  if (status === 0) return 'Não foi possível falar com o servidor. Verifique se o backend está rodando.'
  if (status === 401) return 'Sua sessão expirou. Entre de novo.'
  if (status === 403) return 'Seu perfil não tem permissão para esta ação.'
  return 'Algo deu errado. Tente de novo em instantes.'
}

let aoExpirarSessao = () => {}

/** O App registra aqui o que fazer quando o token vence (volta para o login). */
export function quandoSessaoExpirar(funcao) {
  aoExpirarSessao = funcao
}

/**
 * Chama a API e devolve { status, dados }.
 * Lança ErroApi com a `mensagem` do backend quando a resposta não é 2xx.
 */
export async function api(caminho, { metodo = 'GET', corpo } = {}) {
  const sessao = lerSessao()
  const headers = { Accept: 'application/json' }
  if (corpo !== undefined) headers['Content-Type'] = 'application/json'
  if (sessao?.token) headers.Authorization = `Bearer ${sessao.token}`

  let resposta
  try {
    resposta = await fetch(`${API_URL}${caminho}`, {
      method: metodo,
      headers,
      body: corpo === undefined ? undefined : JSON.stringify(corpo),
    })
  } catch {
    throw new ErroApi(0, null)
  }

  const texto = await resposta.text()
  let dados = null
  if (texto) {
    try {
      dados = JSON.parse(texto)
    } catch {
      dados = null
    }
  }

  if (!resposta.ok) {
    if (resposta.status === 401 && sessao?.token && !caminho.startsWith('/api/auth')) {
      aoExpirarSessao()
    }
    throw new ErroApi(resposta.status, dados)
  }
  return { status: resposta.status, dados }
}

export const get = (caminho) => api(caminho).then((r) => r.dados)
export const post = (caminho, corpo) => api(caminho, { metodo: 'POST', corpo })
export const patch = (caminho, corpo) => api(caminho, { metodo: 'PATCH', corpo }).then((r) => r.dados)
