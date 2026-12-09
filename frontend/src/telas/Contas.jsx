import { useCallback, useEffect, useState } from 'react'
import { get, post } from '../api'
import { Emergencia, MadrugadaProtegida, NovaTransacao, ResultadoTransacao } from '../componentes/Acoes'
import { Aviso, Carregando, Modal, PorQueFuiBarrada, Selo } from '../componentes/Basicos'
import {
  CATEGORIAS,
  NOME_TIPO,
  STATUS_CONTA,
  STATUS_TRANSACAO,
  emDataHora,
  emReais,
} from '../formato'

const NOME_CATEGORIA = Object.fromEntries(CATEGORIAS)

/** Contas e extrato. A cliente vê só as suas; a admin vê todas e escolhe uma. */
export default function Contas({ sessao, aoFalarComElo, atualizacao }) {
  const [contas, setContas] = useState(null)
  const [selecionadaId, setSelecionadaId] = useState(null)
  const [extrato, setExtrato] = useState(null)
  const [erro, setErro] = useState('')
  const [janela, setJanela] = useState(null)
  const [detalhe, setDetalhe] = useState(null)
  const [demo, setDemo] = useState(null)
  const [versao, setVersao] = useState(0)

  const recarregar = useCallback(() => setVersao((v) => v + 1), [])
  const ehAdmin = sessao.perfil === 'ADMIN'

  useEffect(() => {
    let ativo = true
    get('/api/contas')
      .then((lista) => {
        if (!ativo) return
        setContas(lista)
        setSelecionadaId((atual) => (lista.some((c) => c.id === atual) ? atual : lista[0]?.id ?? null))
      })
      .catch((falha) => ativo && setErro(falha.message))
    return () => {
      ativo = false
    }
  }, [versao, atualizacao])

  useEffect(() => {
    if (selecionadaId == null) return undefined
    let ativo = true
    get(`/api/contas/${selecionadaId}/transacoes`)
      .then((lista) => ativo && setExtrato({ contaId: selecionadaId, lista }))
      .catch((falha) => ativo && setErro(falha.message))
    return () => {
      ativo = false
    }
  }, [selecionadaId, versao, atualizacao])

  async function simularGolpe(conta) {
    setErro('')
    try {
      const { dados } = await post(`/api/demo/simular-golpe?contaOrigemId=${conta.id}`)
      setDemo({ transacao: dados })
      recarregar()
    } catch (falha) {
      setDemo({ erro: falha.message })
    }
  }

  if (!contas) return erro ? <Aviso>{erro}</Aviso> : <Carregando />

  const conta = contas.find((c) => c.id === selecionadaId)
  if (!conta) {
    return (
      <div className="vazio">
        <h2>Nenhuma conta por aqui</h2>
        <p>Quando uma conta for aberta no seu nome, ela aparece nesta tela.</p>
      </div>
    )
  }

  const bloqueada = conta.status !== 'ATIVA'
  const linhas = extrato?.contaId === conta.id ? extrato.lista : null
  const emAnalise = linhas?.filter((t) => t.status === 'EM_ANALISE') ?? []

  return (
    <div className="pagina">
      <div className="pagina-cabecalho">
        <div>
          <h1>{ehAdmin ? 'Contas' : `Olá, ${primeiroNome(sessao.nome)}`}</h1>
          <p className="texto-suave">
            {ehAdmin ? 'Todas as contas do banco.' : 'Acompanhe seu saldo e suas transações.'}
          </p>
        </div>
        {contas.length > 1 && (
          <label className="campo campo-inline">
            <span>Conta</span>
            <select value={conta.id} onChange={(e) => setSelecionadaId(Number(e.target.value))}>
              {contas.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.numero}
                  {c.cliente ? ` · ${c.cliente.nome}` : ''}
                </option>
              ))}
            </select>
          </label>
        )}
      </div>

      <Aviso>{erro}</Aviso>

      {emAnalise.length > 0 && (
        <div className="faixa-alerta" role="status">
          <span className="faixa-icone" aria-hidden="true">!</span>
          <div>
            <strong>
              {emAnalise.length === 1
                ? 'Uma transação está em análise de segurança.'
                : `${emAnalise.length} transações estão em análise de segurança.`}
            </strong>{' '}
            Nenhum valor saiu da sua conta.
          </div>
          <button type="button" className="botao botao-pequeno botao-escuro" onClick={() => setDetalhe(emAnalise[0])}>
            Ver detalhes
          </button>
        </div>
      )}

      <div className="grade-conta">
        <section className="cartao-saldo">
          <div className="cartao-saldo-topo">
            <span>
              Conta {conta.tipo === 'POUPANCA' ? 'poupança' : 'corrente'} · {conta.numero}
            </span>
            <Selo status={conta.status} mapa={STATUS_CONTA} />
          </div>
          <p className="cartao-saldo-rotulo">Saldo disponível</p>
          <p className="cartao-saldo-valor">{emReais(conta.saldo)}</p>
          {conta.cliente && <p className="cartao-saldo-dona">{conta.cliente.nome}</p>}
          <div className="cartao-saldo-acoes">
            <button
              type="button"
              className="botao botao-amarelo"
              onClick={() => setJanela('transacao')}
              disabled={bloqueada}
            >
              Pix e transferências
            </button>
            <button type="button" className="botao botao-claro" onClick={() => setJanela('madrugada')}>
              🌙 Madrugada Protegida
            </button>
          </div>
        </section>

        <section className="cartao cartao-protecao">
          <h2>Proteção</h2>
          <dl className="lista-dados">
            <div>
              <dt>Limite de Pix na madrugada</dt>
              <dd>{emReais(conta.limitePixNoturno)}</dd>
            </div>
            <div>
              <dt>Análise antifraude</dt>
              <dd>Ativa em todo Pix e TED</dd>
            </div>
          </dl>
          <button
            type="button"
            className="botao botao-perigo botao-largo"
            onClick={() => setJanela('emergencia')}
            disabled={bloqueada}
          >
            Estou sofrendo um golpe
          </button>
          <p className="texto-suave texto-pequeno">Bloqueia a conta na hora e mostra o que fazer em seguida.</p>
          <button type="button" className="link-demo" onClick={() => simularGolpe(conta)} disabled={bloqueada}>
            Simular golpe (demonstração)
          </button>
        </section>
      </div>

      <section className="cartao">
        <div className="cartao-cabecalho">
          <h2>Extrato</h2>
          <button type="button" className="botao botao-contorno botao-pequeno" onClick={recarregar}>
            Atualizar
          </button>
        </div>
        {!linhas ? (
          <Carregando />
        ) : linhas.length === 0 ? (
          <p className="texto-suave">Nenhuma transação ainda.</p>
        ) : (
          <ul className="extrato">
            {linhas.map((t) => {
              const entrada = t.contaDestino === conta.numero && t.contaOrigem !== conta.numero
              return (
                <li key={t.id}>
                  <button type="button" className="extrato-linha" onClick={() => setDetalhe(t)}>
                    <span className={`extrato-icone ${entrada ? 'entrada' : 'saida'}`} aria-hidden="true">
                      {entrada ? '↓' : '↑'}
                    </span>
                    <span className="extrato-descricao">
                      <strong>{descreverTransacao(t, entrada)}</strong>
                      <span className="texto-suave texto-pequeno">
                        {emDataHora(t.dataHora)}
                        {t.categoria ? ` · ${NOME_CATEGORIA[t.categoria] ?? t.categoria}` : ''}
                      </span>
                    </span>
                    <Selo status={t.status} mapa={STATUS_TRANSACAO} />
                    <span className={`extrato-valor ${entrada ? 'entrada' : ''}`}>
                      {entrada ? '+' : '−'} {emReais(t.valor)}
                    </span>
                  </button>
                </li>
              )
            })}
          </ul>
        )}
      </section>

      {janela === 'transacao' && (
        <NovaTransacao
          conta={conta}
          aoFechar={() => setJanela(null)}
          aoConcluir={recarregar}
          aoFalarComElo={aoFalarComElo}
        />
      )}
      {janela === 'madrugada' && (
        <MadrugadaProtegida conta={conta} aoFechar={() => setJanela(null)} aoSalvar={recarregar} />
      )}
      {janela === 'emergencia' && (
        <Emergencia conta={conta} aoFechar={() => setJanela(null)} aoConcluir={recarregar} />
      )}
      {demo && (
        <Modal titulo="Golpe simulado" aoFechar={() => setDemo(null)}>
          <ResultadoTransacao
            {...demo}
            aoFechar={() => setDemo(null)}
            aoFalarComElo={
              demo.transacao &&
              (() => {
                setDemo(null)
                aoFalarComElo(`Por que minha transferência de ${emReais(demo.transacao.valor)} ficou em análise?`)
              })
            }
          />
        </Modal>
      )}
      {detalhe && (
        <DetalheTransacao
          transacao={detalhe}
          aoFechar={() => setDetalhe(null)}
          aoFalarComElo={(texto) => {
            setDetalhe(null)
            aoFalarComElo(texto)
          }}
        />
      )}
    </div>
  )
}

function DetalheTransacao({ transacao: t, aoFechar, aoFalarComElo }) {
  return (
    <Modal titulo="Detalhe da transação" aoFechar={aoFechar}>
      <div className="formulario">
        <div className="detalhe-topo">
          <span className="detalhe-valor">{emReais(t.valor)}</span>
          <Selo status={t.status} mapa={STATUS_TRANSACAO} />
        </div>
        <dl className="lista-dados">
          <div>
            <dt>Tipo</dt>
            <dd>
              {NOME_TIPO[t.tipo]}
              {t.modalidade && t.modalidade !== 'NAO_SE_APLICA' ? ` · ${t.modalidade}` : ''}
            </dd>
          </div>
          {t.contaOrigem && (
            <div>
              <dt>De</dt>
              <dd>{t.contaOrigem}</dd>
            </div>
          )}
          {t.contaDestino && (
            <div>
              <dt>Para</dt>
              <dd>{t.contaDestino}</dd>
            </div>
          )}
          <div>
            <dt>Quando</dt>
            <dd>{emDataHora(t.dataHora)}</dd>
          </div>
          {t.descricao && (
            <div>
              <dt>Descrição</dt>
              <dd>{t.descricao}</dd>
            </div>
          )}
        </dl>
        {t.mensagem && t.status !== 'APROVADA' && <p>{t.mensagem}</p>}
        <PorQueFuiBarrada motivos={t.motivos} probabilidade={t.probabilidadeFraude} />
        {t.status === 'EM_ANALISE' && (
          <div className="linha-botoes">
            <button
              type="button"
              className="botao botao-primario"
              onClick={() => aoFalarComElo(`Fui eu que fiz a transferência ${t.id} de ${emReais(t.valor)}.`)}
            >
              Fui eu
            </button>
            <button
              type="button"
              className="botao botao-perigo"
              onClick={() => aoFalarComElo(`Não fui eu que fiz a transferência ${t.id}. Acho que é golpe.`)}
            >
              Não fui eu
            </button>
          </div>
        )}
      </div>
    </Modal>
  )
}

function descreverTransacao(t, entrada) {
  if (t.tipo === 'DEPOSITO') return 'Depósito'
  if (t.tipo === 'SAQUE') return 'Saque'
  const modalidade = t.modalidade === 'TED' ? 'TED' : 'Pix'
  return entrada ? `${modalidade} recebido de ${t.contaOrigem}` : `${modalidade} enviado para ${t.contaDestino}`
}

function primeiroNome(nome) {
  return (nome ?? '').split(/[\s@]/)[0] || 'cliente'
}
