import { useEffect, useState } from 'react'
import { get, post } from '../api'
import { Aviso, Carregando, Selo } from '../componentes/Basicos'
import { STATUS_TRANSACAO, emReais } from '../formato'

const SUSPEITAS = new Set(['EM_ANALISE', 'BLOQUEADA'])

/** 💡 Painel antifraude: números do dia a dia e transações suspeitas por hora. */
export default function Painel({ atualizacao }) {
  const [dados, setDados] = useState(null)
  const [erro, setErro] = useState('')
  const [aviso, setAviso] = useState('')
  const [versao, setVersao] = useState(0)

  useEffect(() => {
    let ativo = true
    Promise.all([get('/api/transacoes'), get('/api/alertas?status=PENDENTE')])
      .then(([transacoes, pendentes]) => ativo && setDados({ transacoes, pendentes }))
      .catch((falha) => ativo && setErro(falha.message))
    return () => {
      ativo = false
    }
  }, [versao, atualizacao])

  async function simularGolpe() {
    setErro('')
    setAviso('')
    try {
      const { dados: t } = await post('/api/demo/simular-golpe')
      setAviso(
        t.status === 'EM_ANALISE'
          ? `Golpe simulado: Pix de ${emReais(t.valor)} da conta ${t.contaOrigem} ficou em análise (risco ${Math.round(
              t.probabilidadeFraude * 100,
            )}%). Veja em Alertas.`
          : `Golpe simulado: a transação ficou com status ${t.status}.`,
      )
      setVersao((v) => v + 1)
    } catch (falha) {
      setErro(falha.message)
    }
  }

  if (!dados) return erro ? <Aviso>{erro}</Aviso> : <Carregando />

  const transferencias = dados.transacoes.filter((t) => t.tipo === 'TRANSFERENCIA')
  const suspeitas = transferencias.filter((t) => SUSPEITAS.has(t.status))
  const retido = suspeitas.reduce((soma, t) => soma + Number(t.valor), 0)
  const bloqueadas = suspeitas.filter((t) => t.status === 'BLOQUEADA').length
  const porStatus = Object.keys(STATUS_TRANSACAO).map((s) => [s, transferencias.filter((t) => t.status === s).length])

  return (
    <div className="pagina">
      <div className="pagina-cabecalho">
        <div>
          <h1>Painel antifraude</h1>
          <p className="texto-suave">Transferências analisadas pelo modelo de machine learning.</p>
        </div>
        <div className="linha-botoes">
          <button type="button" className="botao botao-contorno botao-pequeno" onClick={() => setVersao((v) => v + 1)}>
            Atualizar
          </button>
          <button type="button" className="botao botao-amarelo botao-pequeno" onClick={simularGolpe}>
            Simular golpe
          </button>
        </div>
      </div>

      <Aviso>{erro}</Aviso>
      <Aviso tipo="sucesso">{aviso}</Aviso>

      <div className="numeros">
        <Numero rotulo="Valor protegido" valor={emReais(retido)} detalhe="em análise ou bloqueado" destaque />
        <Numero rotulo="Alertas pendentes" valor={dados.pendentes.length} detalhe="aguardando uma analista" />
        <Numero rotulo="Fraudes bloqueadas" valor={bloqueadas} detalhe="confirmadas ou por emergência" />
        <Numero
          rotulo="Transferências"
          valor={transferencias.length}
          detalhe={`${suspeitas.length} suspeita${suspeitas.length === 1 ? '' : 's'}`}
        />
      </div>

      <div className="grade-painel">
        <section className="cartao">
          <SuspeitasPorHora transacoes={suspeitas} />
        </section>
        <section className="cartao">
          <h2>Transferências por status</h2>
          <ul className="status-lista">
            {porStatus.map(([status, total]) => (
              <li key={status}>
                <Selo status={status} mapa={STATUS_TRANSACAO} />
                <strong>{total}</strong>
              </li>
            ))}
          </ul>
        </section>
      </div>
    </div>
  )
}

function Numero({ rotulo, valor, detalhe, destaque }) {
  return (
    <div className={`numero ${destaque ? 'numero-destaque' : ''}`}>
      <span className="numero-rotulo">{rotulo}</span>
      <span className="numero-valor">{valor}</span>
      <span className="numero-detalhe">{detalhe}</span>
    </div>
  )
}

const LARGURA = 640
const ALTURA = 220
const MARGEM = { topo: 16, direita: 8, baixo: 28, esquerda: 32 }

/** Barras: transações suspeitas por hora do dia. Uma série só, com tooltip e tabela. */
function SuspeitasPorHora({ transacoes }) {
  const [focada, setFocada] = useState(null)
  const [verTabela, setVerTabela] = useState(false)

  const horas = Array.from({ length: 24 }, (_, h) => ({ hora: h, total: 0, valor: 0 }))
  for (const t of transacoes) {
    const h = new Date(t.dataHora).getHours()
    horas[h].total += 1
    horas[h].valor += Number(t.valor)
  }
  const maximo = Math.max(1, ...horas.map((h) => h.total))
  const passo = maximo <= 4 ? 1 : Math.ceil(maximo / 4)
  const marcas = []
  for (let v = 0; v <= maximo; v += passo) marcas.push(v)

  const larguraUtil = LARGURA - MARGEM.esquerda - MARGEM.direita
  const alturaUtil = ALTURA - MARGEM.topo - MARGEM.baixo
  const faixa = larguraUtil / 24
  const larguraBarra = Math.max(4, faixa - 6)
  const y = (v) => MARGEM.topo + alturaUtil - (v / maximo) * alturaUtil

  return (
    <div className="grafico">
      <div className="cartao-cabecalho">
        <div>
          <h2>Suspeitas por hora do dia</h2>
          <p className="texto-suave texto-pequeno">Transferências em análise ou bloqueadas, pela hora em que foram feitas.</p>
          <ul className="legenda">
            <li>
              <span className="legenda-cor madrugada" aria-hidden="true" />
              Madrugada (0h–4h)
            </li>
            <li>
              <span className="legenda-cor" aria-hidden="true" />
              Demais horários
            </li>
          </ul>
        </div>
        <button type="button" className="botao botao-contorno botao-pequeno" onClick={() => setVerTabela((v) => !v)}>
          {verTabela ? 'Ver gráfico' : 'Ver tabela'}
        </button>
      </div>

      {verTabela ? (
        <table className="tabela">
          <thead>
            <tr>
              <th>Hora</th>
              <th>Suspeitas</th>
              <th>Valor</th>
            </tr>
          </thead>
          <tbody>
            {horas
              .filter((h) => h.total > 0)
              .map((h) => (
                <tr key={h.hora}>
                  <td>{String(h.hora).padStart(2, '0')}h</td>
                  <td>{h.total}</td>
                  <td>{emReais(h.valor)}</td>
                </tr>
              ))}
          </tbody>
        </table>
      ) : (
        <div className="grafico-area">
          <svg viewBox={`0 0 ${LARGURA} ${ALTURA}`} role="img" aria-label="Transações suspeitas por hora do dia">
            <rect
              x={MARGEM.esquerda}
              y={MARGEM.topo}
              width={faixa * 4}
              height={alturaUtil}
              className="grafico-madrugada"
            />
            {marcas.map((v) => (
              <g key={v}>
                <line x1={MARGEM.esquerda} x2={LARGURA - MARGEM.direita} y1={y(v)} y2={y(v)} className="grafico-grade" />
                <text x={MARGEM.esquerda - 8} y={y(v) + 4} textAnchor="end" className="grafico-eixo">
                  {v}
                </text>
              </g>
            ))}
            {horas.map((h) => {
              const x = MARGEM.esquerda + h.hora * faixa + (faixa - larguraBarra) / 2
              const altura = (h.total / maximo) * alturaUtil
              return (
                <g
                  key={h.hora}
                  onMouseEnter={() => setFocada(h)}
                  onMouseLeave={() => setFocada(null)}
                  onFocus={() => setFocada(h)}
                  onBlur={() => setFocada(null)}
                  tabIndex={h.total > 0 ? 0 : -1}
                >
                  <rect x={MARGEM.esquerda + h.hora * faixa} y={MARGEM.topo} width={faixa} height={alturaUtil} fill="transparent" />
                  {h.total > 0 && (
                    <path
                      d={barraArredondada(x, y(h.total), larguraBarra, altura)}
                      className={`grafico-barra ${h.hora < 4 ? 'madrugada' : ''} ${focada?.hora === h.hora ? 'focada' : ''}`}
                    />
                  )}
                  {h.hora % 3 === 0 && (
                    <text x={MARGEM.esquerda + h.hora * faixa + faixa / 2} y={ALTURA - 8} textAnchor="middle" className="grafico-eixo">
                      {h.hora}h
                    </text>
                  )}
                </g>
              )
            })}
            <line
              x1={MARGEM.esquerda}
              x2={LARGURA - MARGEM.direita}
              y1={MARGEM.topo + alturaUtil}
              y2={MARGEM.topo + alturaUtil}
              className="grafico-base"
            />
          </svg>
          {focada && (
            <div
              className="grafico-dica"
              style={{
                left: `${((MARGEM.esquerda + focada.hora * faixa + faixa / 2) / LARGURA) * 100}%`,
                top: `${(y(focada.total) / ALTURA) * 100}%`,
              }}
            >
              <strong>
                {String(focada.hora).padStart(2, '0')}h às {String(focada.hora).padStart(2, '0')}h59
              </strong>
              <span>
                {focada.total} suspeita{focada.total === 1 ? '' : 's'} · {emReais(focada.valor)}
              </span>
            </div>
          )}
          {transacoes.length === 0 && <p className="grafico-vazio">Nenhuma transação suspeita ainda.</p>}
        </div>
      )}
    </div>
  )
}

/** Barra com as pontas de cima arredondadas (4px) e a base reta, apoiada no eixo. */
function barraArredondada(x, y, largura, altura) {
  const r = Math.min(4, largura / 2, altura)
  return `M${x},${y + altura} V${y + r} Q${x},${y} ${x + r},${y} H${x + largura - r} Q${x + largura},${y} ${x + largura},${y + r} V${y + altura} Z`
}
