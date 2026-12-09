// Tema claro/escuro: fica no atributo data-tema do <html> e no localStorage.
const CHAVE = 'bancoElas:tema'

export function temaSalvo() {
  const salvo = localStorage.getItem(CHAVE)
  if (salvo === 'claro' || salvo === 'escuro') return salvo
  return window.matchMedia?.('(prefers-color-scheme: dark)').matches ? 'escuro' : 'claro'
}

export function aplicarTema(tema, { salvar = false } = {}) {
  document.documentElement.dataset.tema = tema
  document.querySelector('meta[name="theme-color"]')?.setAttribute('content', tema === 'escuro' ? '#060d0d' : '#0f1b1b')
  if (salvar) localStorage.setItem(CHAVE, tema)
}
