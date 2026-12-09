import { useEffect, useRef, useState } from 'react'
import { aplicarTema } from '../tema'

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
      <svg viewBox="0 0 32 32" width="32" height="32" aria-hidden="true">
        <path
          d="M16 2.5 4.5 7v8.3c0 6.6 4.8 12.4 11.5 14.2 6.7-1.8 11.5-7.6 11.5-14.2V7z"
          fill="#2fc4ad"
          stroke="#0f1b1b"
          strokeWidth="2"
          strokeLinejoin="round"
        />
        <path d="m10.5 15.8 4 4 7.2-8" fill="none" stroke="#0f1b1b" strokeWidth="3.2" strokeLinecap="round" strokeLinejoin="round" />
      </svg>
      <span>
        Banco <strong>Elas</strong>
      </span>
    </span>
  )
}

/** Alterna entre o tema claro e o escuro (a escolha fica salva no navegador). */
export function BotaoTema({ className = '' }) {
  const [tema, setTema] = useState(() => document.documentElement.dataset.tema || 'claro')
  const proximo = tema === 'escuro' ? 'claro' : 'escuro'
  return (
    <button
      type="button"
      className={`botao-tema ${className}`}
      onClick={() => {
        aplicarTema(proximo, { salvar: true })
        setTema(proximo)
      }}
      aria-label={`Usar tema ${proximo}`}
      title={`Usar tema ${proximo}`}
    >
      <span aria-hidden="true">{tema === 'escuro' ? '☀' : '☾'}</span>
    </button>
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
