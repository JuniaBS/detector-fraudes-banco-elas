const reais = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' })
const dataHora = new Intl.DateTimeFormat('pt-BR', {
  day: '2-digit',
  month: '2-digit',
  year: 'numeric',
  hour: '2-digit',
  minute: '2-digit',
})

export const emReais = (valor) => reais.format(Number(valor ?? 0))

/** O backend manda LocalDateTime sem fuso ("2026-12-06T02:15:00"), já no horário de Brasília. */
export const emDataHora = (texto) => (texto ? dataHora.format(new Date(texto)) : '')

export const emPercentual = (fracao) =>
  fracao == null ? '' : `${Math.round(Number(fracao) * 100)}%`

/** Aceita "1.234,56", "1234,56" e "1234.56". Devolve número ou NaN. */
export function lerValor(texto) {
  const limpo = String(texto ?? '').trim().replace(/[R$\s]/g, '')
  if (!limpo) return NaN
  const normalizado = limpo.includes(',') ? limpo.replace(/\./g, '').replace(',', '.') : limpo
  return /^\d+(\.\d{1,2})?$/.test(normalizado) ? Number(normalizado) : NaN
}

export const STATUS_TRANSACAO = {
  APROVADA: { texto: 'Aprovada', icone: '✓', classe: 'ok' },
  EM_ANALISE: { texto: 'Em análise', icone: '!', classe: 'atencao' },
  BLOQUEADA: { texto: 'Bloqueada', icone: '✕', classe: 'perigo' },
  RECUSADA: { texto: 'Recusada', icone: '✕', classe: 'perigo' },
}

export const STATUS_CONTA = {
  ATIVA: { texto: 'Ativa', icone: '✓', classe: 'ok' },
  BLOQUEADA: { texto: 'Bloqueada', icone: '✕', classe: 'perigo' },
  ENCERRADA: { texto: 'Encerrada', icone: '–', classe: 'neutro' },
}

export const STATUS_ALERTA = {
  PENDENTE: { texto: 'Pendente', icone: '!', classe: 'atencao' },
  CONFIRMADA: { texto: 'Fraude confirmada', icone: '✕', classe: 'perigo' },
  DESCARTADA: { texto: 'Liberada', icone: '✓', classe: 'ok' },
}

export const CATEGORIAS = [
  ['OUTROS', 'Outros'],
  ['FAMILIA', 'Família'],
  ['CONTAS', 'Contas'],
  ['MERCADO', 'Mercado'],
  ['SAUDE', 'Saúde'],
  ['EDUCACAO', 'Educação'],
  ['TRANSPORTE', 'Transporte'],
  ['LAZER', 'Lazer'],
  ['SALARIO', 'Salário'],
]

export const NOME_TIPO = {
  DEPOSITO: 'Depósito',
  SAQUE: 'Saque',
  TRANSFERENCIA: 'Transferência',
}
