import { useEffect, useRef, useState } from 'react'
import { post } from '../api'

const SUGESTOES = {
  CLIENTE: [
    'Por que minha transação ficou em análise?',
    'Fui eu que fiz a transferência em análise.',
    'Acho que estou sofrendo um golpe. O que eu faço?',
  ],
  OUTROS: ['Quais são os golpes mais comuns no Pix?', 'O que é o MED do Pix?'],
}

const BOAS_VINDAS = {
  autora: 'elo',
  texto: 'Oi! Eu sou a Elô, assistente do Banco Elas. Posso explicar uma transação em análise, confirmar se foi você ou te ajudar se algo estiver errado.',
}

/** Formatação simples das respostas: **negrito**, listas com "-" ou "1." e parágrafos. Sem HTML vindo do modelo. */
function TextoFormatado({ texto }) {
  const blocos = texto.replace(/\r/g, '').split(/\n{2,}/)
  return blocos.map((bloco, i) => {
    const linhas = bloco.split('\n').filter((l) => l.trim())
    const ehLista = linhas.length > 0 && linhas.every((l) => /^\s*([-*•]|\d+[.)])\s+/.test(l))
    if (ehLista) {
      const numerada = /^\s*\d/.test(linhas[0])
      const Lista = numerada ? 'ol' : 'ul'
      return (
        <Lista key={i}>
          {linhas.map((l, j) => (
            <li key={j}>{comNegrito(l.replace(/^\s*([-*•]|\d+[.)])\s+/, ''))}</li>
          ))}
        </Lista>
      )
    }
    return (
      <p key={i}>
        {linhas.map((l, j) => (
          <span key={j}>
            {j > 0 && <br />}
            {comNegrito(l.replace(/^#+\s*/, ''))}
          </span>
        ))}
      </p>
    )
  })
}

function comNegrito(linha) {
  return linha.split(/(\*\*[^*]+\*\*)/g).flatMap((parte, i) => {
    if (parte.startsWith('**') && parte.endsWith('**') && parte.length > 4) return <strong key={i}>{parte.slice(2, -2)}</strong>
    return parte.split(/(\*[^*\s][^*]*\*)/g).map((trecho, j) => {
      if (trecho.startsWith('*') && trecho.endsWith('*') && trecho.length > 2) return <em key={`${i}-${j}`}>{trecho.slice(1, -1)}</em>
      // asterisco que sobrou colado ao texto (itálico aberto em volta de um negrito): some
      return trecho === '*' ? '' : trecho.replace(/\*(?=\S)|(?<=\S)\*/g, '')
    })
  })
}

/** O conversaId é gerado uma vez por usuária e fica no localStorage (a memória da Elô usa ele). */
function conversaDe(email) {
  const chave = `bancoElas:conversa:${email}`
  let id = localStorage.getItem(chave)
  if (!id) {
    id = crypto.randomUUID()
    localStorage.setItem(chave, id)
  }
  return id
}

export default function Elo({ sessao, aberta, aoAbrir, aoFechar, pergunta, aoUsarPergunta, aoResponder }) {
  const [mensagens, setMensagens] = useState([BOAS_VINDAS])
  const [texto, setTexto] = useState('')
  const [enviando, setEnviando] = useState(false)
  const fim = useRef(null)
  const campo = useRef(null)

  useEffect(() => {
    fim.current?.scrollIntoView({ block: 'end' })
  }, [mensagens, aberta])

  useEffect(() => {
    if (aberta) campo.current?.focus()
  }, [aberta])

  async function enviar(conteudo) {
    const limpo = conteudo.trim()
    if (!limpo || enviando) return
    setTexto('')
    setMensagens((m) => [...m, { autora: 'voce', texto: limpo }])
    setEnviando(true)
    try {
      const { dados } = await post('/api/chat', { conversaId: conversaDe(sessao.email), mensagem: limpo })
      setMensagens((m) => [...m, { autora: 'elo', texto: dados.resposta }])
      aoResponder?.()
    } catch (falha) {
      setMensagens((m) => [...m, { autora: 'erro', texto: falha.message }])
    } finally {
      setEnviando(false)
    }
  }

  // Pergunta vinda de outra tela (ex.: "Falar com a Elô" numa transação em análise).
  const enviarRef = useRef(enviar)
  useEffect(() => {
    enviarRef.current = enviar
  })
  useEffect(() => {
    if (pergunta) {
      aoUsarPergunta()
      enviarRef.current(pergunta)
    }
  }, [pergunta, aoUsarPergunta])

  if (!aberta) {
    return (
      <button type="button" className="elo-botao" onClick={aoAbrir}>
        <span className="elo-avatar" aria-hidden="true">E</span>
        <span className="elo-botao-texto">Fale com a Elô</span>
      </button>
    )
  }

  const sugestoes = sessao.perfil === 'CLIENTE' ? SUGESTOES.CLIENTE : SUGESTOES.OUTROS

  return (
    <aside className="elo" aria-label="Chat com a Elô">
      <header className="elo-topo">
        <span className="elo-avatar" aria-hidden="true">E</span>
        <div>
          <strong>Elô</strong>
          <span>Assistente do Banco Elas</span>
        </div>
        <button type="button" className="botao-icone" onClick={aoFechar} aria-label="Fechar o chat">
          ✕
        </button>
      </header>

      <div className="elo-mensagens" aria-live="polite">
        {mensagens.map((m, i) => (
          <div key={i} className={`elo-msg elo-msg-${m.autora}`}>
            {m.autora === 'elo' ? <TextoFormatado texto={m.texto} /> : m.texto}
          </div>
        ))}
        {enviando && (
          <p className="elo-msg elo-msg-elo elo-digitando" aria-label="A Elô está escrevendo">
            <span />
            <span />
            <span />
          </p>
        )}
        <div ref={fim} />
      </div>

      {mensagens.length <= 1 && (
        <div className="elo-sugestoes">
          {sugestoes.map((s) => (
            <button key={s} type="button" onClick={() => enviar(s)}>
              {s}
            </button>
          ))}
        </div>
      )}

      <form
        className="elo-envio"
        onSubmit={(e) => {
          e.preventDefault()
          enviar(texto)
        }}
      >
        <input
          ref={campo}
          value={texto}
          onChange={(e) => setTexto(e.target.value)}
          placeholder="Escreva sua mensagem"
          aria-label="Mensagem para a Elô"
          maxLength={2000}
        />
        <button type="submit" className="botao botao-primario" disabled={enviando || !texto.trim()}>
          Enviar
        </button>
      </form>
    </aside>
  )
}
