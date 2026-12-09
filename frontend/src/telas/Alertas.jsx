import { useEffect, useState } from 'react'
import { get, post } from '../api'
import { Aviso, Carregando, Selo } from '../componentes/Basicos'
import { STATUS_ALERTA, emDataHora, emPercentual, emReais } from '../formato'

const FILTROS = [
  ['PENDENTE', 'Pendentes'],
  ['CONFIRMADA', 'Fraudes confirmadas'],
  ['DESCARTADA', 'Liberadas'],
]

/** Painel da analista: alertas do modelo com os botões confirmar fraude / liberar. */
export default function Alertas({ atualizacao }) {
  const [filtro, setFiltro] = useState('PENDENTE')
  const [alertas, setAlertas] = useState(null)
  const [erro, setErro] = useState('')
  const [aviso, setAviso] = useState('')
  const [ocupado, setOcupado] = useState(null)
  const [versao, setVersao] = useState(0)

  useEffect(() => {
    let ativo = true
    get(`/api/alertas?status=${filtro}`)
      .then((lista) => ativo && setAlertas({ filtro, lista }))
      .catch((falha) => ativo && setErro(falha.message))
    return () => {
      ativo = false
    }
  }, [filtro, versao, atualizacao])

  async function decidir(alerta, acao) {
    setOcupado(alerta.id)
    setErro('')
    setAviso('')
    try {
      await post(`/api/alertas/${alerta.id}/${acao}`)
      setAviso(
        acao === 'confirmar'
          ? `Fraude confirmada: a transação ${alerta.transacaoId} foi bloqueada e nenhum valor saiu da conta.`
          : `Transação ${alerta.transacaoId} liberada: ${emReais(alerta.valor)} foram transferidos.`,
      )
      setVersao((v) => v + 1)
    } catch (falha) {
      setErro(falha.message)
    } finally {
      setOcupado(null)
    }
  }

  const lista = alertas?.filtro === filtro ? alertas.lista : null

  return (
    <div className="pagina">
      <div className="pagina-cabecalho">
        <div>
          <h1>Alertas de fraude</h1>
          <p className="texto-suave">Transações que o modelo segurou para análise. Nenhum valor sai antes da sua decisão.</p>
        </div>
        <button type="button" className="botao botao-contorno botao-pequeno" onClick={() => setVersao((v) => v + 1)}>
          Atualizar
        </button>
      </div>

      <div className="segmentos segmentos-largos" role="tablist" aria-label="Filtrar alertas">
        {FILTROS.map(([valor, texto]) => (
          <button
            key={valor}
            type="button"
            role="tab"
            aria-selected={filtro === valor}
            className={filtro === valor ? 'ativo' : ''}
            onClick={() => setFiltro(valor)}
          >
            {texto}
          </button>
        ))}
      </div>

      <Aviso>{erro}</Aviso>
      <Aviso tipo="sucesso">{aviso}</Aviso>

      {!lista ? (
        <Carregando />
      ) : lista.length === 0 ? (
        <div className="vazio">
          <h2>{filtro === 'PENDENTE' ? 'Nenhum alerta pendente' : 'Nada por aqui'}</h2>
          <p>
            {filtro === 'PENDENTE'
              ? 'Quando o modelo segurar uma transação, ela aparece aqui.'
              : 'Ainda não há alertas com esse status.'}
          </p>
        </div>
      ) : (
        <div className="lista-alertas">
          {lista.map((a) => (
            <article key={a.id} className="cartao alerta">
              <header className="alerta-topo">
                <div>
                  <p className="alerta-valor">{emReais(a.valor)}</p>
                  <p className="texto-suave texto-pequeno">
                    Conta {a.contaOrigem} · transação {a.transacaoId} · alerta em {emDataHora(a.dataHora)}
                  </p>
                </div>
                <Selo status={a.status} mapa={STATUS_ALERTA} />
              </header>

              <div className="alerta-risco">
                <span>Risco de fraude</span>
                <div className="barra-risco" aria-hidden="true">
                  <span style={{ width: `${Math.min(100, Math.round(a.probabilidade * 100))}%` }} />
                </div>
                <strong>{emPercentual(a.probabilidade)}</strong>
              </div>

              {a.motivos?.length > 0 && (
                <ul className="alerta-motivos">
                  {a.motivos.map((m) => (
                    <li key={m}>{m}</li>
                  ))}
                </ul>
              )}

              {a.status === 'PENDENTE' && (
                <div className="linha-botoes">
                  <button
                    type="button"
                    className="botao botao-perigo"
                    disabled={ocupado === a.id}
                    onClick={() => decidir(a, 'confirmar')}
                  >
                    Confirmar fraude
                  </button>
                  <button
                    type="button"
                    className="botao botao-primario"
                    disabled={ocupado === a.id}
                    onClick={() => decidir(a, 'liberar')}
                  >
                    Liberar transação
                  </button>
                </div>
              )}
            </article>
          ))}
        </div>
      )}
    </div>
  )
}
