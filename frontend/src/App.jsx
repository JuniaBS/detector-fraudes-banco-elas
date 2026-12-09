import { useCallback, useEffect, useState } from 'react'
import { apagarSessao, lerSessao, quandoSessaoExpirar } from './api'
import { BotaoTema, Logo } from './componentes/Basicos'
import Elo from './componentes/Elo'
import Alertas from './telas/Alertas'
import Contas from './telas/Contas'
import Login from './telas/Login'
import Painel from './telas/Painel'

const ABAS = {
  conta: { titulo: 'Minha conta', Tela: Contas },
  contas: { titulo: 'Contas', Tela: Contas },
  alertas: { titulo: 'Alertas', Tela: Alertas },
  painel: { titulo: 'Painel antifraude', Tela: Painel },
}

const ABAS_POR_PERFIL = {
  CLIENTE: ['conta'],
  ANALISTA: ['alertas', 'painel'],
  ADMIN: ['contas', 'alertas', 'painel'],
}

const NOME_PERFIL = { CLIENTE: 'Cliente', ANALISTA: 'Analista', ADMIN: 'Administradora' }

export default function App() {
  const [sessao, setSessao] = useState(lerSessao)
  const [aba, setAba] = useState(null)
  const [eloAberta, setEloAberta] = useState(false)
  const [perguntaElo, setPerguntaElo] = useState(null)
  // A Elô pode liberar ou bloquear algo pelo chat: depois de cada resposta, as telas recarregam os dados.
  const [atualizacao, setAtualizacao] = useState(0)
  const aposResposta = useCallback(() => setAtualizacao((n) => n + 1), [])

  const sair = useCallback(() => {
    apagarSessao()
    setSessao(null)
    setAba(null)
    setEloAberta(false)
  }, [])

  useEffect(() => {
    quandoSessaoExpirar(sair)
  }, [sair])

  const falarComElo = useCallback((texto) => {
    setEloAberta(true)
    if (texto) setPerguntaElo(texto)
  }, [])
  const usarPergunta = useCallback(() => setPerguntaElo(null), [])

  if (!sessao) return <Login aoEntrar={setSessao} />

  const abas = ABAS_POR_PERFIL[sessao.perfil] ?? ['conta']
  const atual = abas.includes(aba) ? aba : abas[0]
  const { Tela } = ABAS[atual]

  return (
    <div className="app">
      <header className="topo">
        <div className="faixa-cores" aria-hidden="true" />
        <div className="topo-conteudo">
          <Logo claro />
          {abas.length > 1 && (
            <nav className="topo-abas" aria-label="Seções">
              {abas.map((chave) => (
                <button
                  key={chave}
                  type="button"
                  className={chave === atual ? 'ativa' : ''}
                  aria-current={chave === atual ? 'page' : undefined}
                  onClick={() => setAba(chave)}
                >
                  {ABAS[chave].titulo}
                </button>
              ))}
            </nav>
          )}
          <div className="topo-usuaria">
            <span className="topo-nome">
              {sessao.nome}
              <small>{NOME_PERFIL[sessao.perfil] ?? sessao.perfil}</small>
            </span>
            <BotaoTema />
            <button type="button" className="botao botao-claro botao-pequeno" onClick={sair}>
              Sair
            </button>
          </div>
        </div>
      </header>

      <main className="conteudo">
        <Tela key={atual} sessao={sessao} aoFalarComElo={falarComElo} atualizacao={atualizacao} />
      </main>

      <Elo
        key={sessao.email}
        sessao={sessao}
        aberta={eloAberta}
        aoAbrir={() => setEloAberta(true)}
        aoFechar={() => setEloAberta(false)}
        pergunta={perguntaElo}
        aoUsarPergunta={usarPergunta}
        aoResponder={aposResposta}
      />
    </div>
  )
}
