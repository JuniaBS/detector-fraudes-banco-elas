import { useEffect, useRef } from 'react'

/** Selo de status: sempre ícone + texto, nunca só a cor. */
export function Selo({ status, mapa }) {
  const info = mapa[status] ?? { texto: status, icone: '•', classe: 'neutro' }
  return (
    <span className={`selo selo-${info.classe}`}>
      <span aria-hidden="true" className="selo-icone">{info.icone}</span>
      {info.texto}
    </span>
  )
}

export function Logo({ claro = false }) {
  return (
    <span className={`logo ${claro ? 'logo-claro' : ''}`}>
      <svg viewBox="0 0 32 32" width="30" height="30" aria-hidden="true">
        <rect width="32" height="32" rx="9" fill="var(--amarelo)" />
        <path
          d="M16 6.5 8.5 9.6v6.1c0 4.6 3.1 8.6 7.5 9.8 4.4-1.2 7.5-5.2 7.5-9.8V9.6z"
          fill="var(--verde-escuro)"
        />
        <path d="m12.4 16.2 2.6 2.6 4.8-5.2" fill="none" stroke="#fff" strokeWidth="2.2" strokeLinecap="round" strokeLinejoin="round" />
      </svg>
      <span>
        Banco <strong>Elas</strong>
      </span>
    </span>
  )
}

/** Caixa de erro com a `mensagem` que veio da API. */
export function Aviso({ tipo = 'erro', children }) {
  if (!children) return null
  return (
    <div className={`aviso aviso-${tipo}`} role={tipo === 'erro' ? 'alert' : 'status'}>
      {children}
    </div>
  )
}

export function Modal({ titulo, aoFechar, children, largura = 480 }) {
  const caixa = useRef(null)

  useEffect(() => {
    const fecharComEsc = (e) => e.key === 'Escape' && aoFechar()
    document.addEventListener('keydown', fecharComEsc)
    caixa.current?.querySelector('input, select, textarea, button')?.focus()
    return () => document.removeEventListener('keydown', fecharComEsc)
  }, [aoFechar])

  return (
    <div className="modal-fundo" onMouseDown={(e) => e.target === e.currentTarget && aoFechar()}>
      <div className="modal" role="dialog" aria-modal="true" aria-label={titulo} ref={caixa} style={{ maxWidth: largura }}>
        <header className="modal-topo">
          <h2>{titulo}</h2>
          <button type="button" className="botao-icone" onClick={aoFechar} aria-label="Fechar">
            ✕
          </button>
        </header>
        <div className="modal-corpo">{children}</div>
      </div>
    </div>
  )
}

/** "Por que fui barrada?": a mesma lista de motivos que a Elô lê. */
export function PorQueFuiBarrada({ motivos, probabilidade }) {
  if (!motivos?.length) return null
  return (
    <div className="motivos">
      <h3>Por que fui barrada?</h3>
      <ul>
        {motivos.map((m) => (
          <li key={m}>{m}</li>
        ))}
      </ul>
      {probabilidade != null && (
        <p className="motivos-rodape">
          Risco calculado pelo modelo: <strong>{Math.round(probabilidade * 100)}%</strong>
        </p>
      )}
    </div>
  )
}

export function Carregando({ texto = 'Carregando…' }) {
  return (
    <div className="carregando" role="status">
      <span className="spinner" aria-hidden="true" />
      {texto}
    </div>
  )
}
