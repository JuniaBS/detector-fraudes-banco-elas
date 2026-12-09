import { useState } from 'react'
import { patch, post } from '../api'
import { CATEGORIAS, emReais, lerValor } from '../formato'
import { Aviso, Modal, PorQueFuiBarrada } from './Basicos'

const OPERACOES = {
  PIX: { titulo: 'Pix', tipo: 'TRANSFERENCIA', modalidade: 'PIX' },
  TED: { titulo: 'TED', tipo: 'TRANSFERENCIA', modalidade: 'TED' },
  DEPOSITO: { titulo: 'Depósito', tipo: 'DEPOSITO' },
  SAQUE: { titulo: 'Saque', tipo: 'SAQUE' },
}

/** Resultado de uma transação: aprovada, em análise (com os motivos) ou recusada. */
export function ResultadoTransacao({ transacao, erro, aoFechar, aoFalarComElo }) {
  if (erro) {
    return (
      <div className="resultado resultado-perigo">
        <div className="resultado-icone" aria-hidden="true">✕</div>
        <h3>Transação recusada</h3>
        <p>{erro}</p>
        <button type="button" className="botao botao-contorno" onClick={aoFechar}>
          Entendi
        </button>
      </div>
    )
  }

  if (transacao.status === 'EM_ANALISE') {
    return (
      <div className="resultado resultado-atencao">
        <div className="resultado-icone" aria-hidden="true">!</div>
        <h3>Transação em análise</h3>
        <p>{transacao.mensagem}</p>
        <p className="resultado-valor">
          {emReais(transacao.valor)} para a conta {transacao.contaDestino}
        </p>
        <PorQueFuiBarrada motivos={transacao.motivos} probabilidade={transacao.probabilidadeFraude} />
        <div className="linha-botoes">
          {aoFalarComElo && (
            <button type="button" className="botao botao-primario" onClick={aoFalarComElo}>
              Falar com a Elô
            </button>
          )}
          <button type="button" className="botao botao-contorno" onClick={aoFechar}>
            Fechar
          </button>
        </div>
      </div>
    )
  }

  return (
    <div className="resultado resultado-ok">
      <div className="resultado-icone" aria-hidden="true">✓</div>
      <h3>Transação aprovada</h3>
      <p className="resultado-valor">{emReais(transacao.valor)}</p>
      {transacao.contaDestino && transacao.contaOrigem && <p>Enviado para a conta {transacao.contaDestino}.</p>}
      <button type="button" className="botao botao-primario" onClick={aoFechar}>
        Concluir
      </button>
    </div>
  )
}

export function NovaTransacao({ conta, aoFechar, aoConcluir, aoFalarComElo }) {
  const [operacao, setOperacao] = useState('PIX')
  const [destino, setDestino] = useState('')
  const [valor, setValor] = useState('')
  const [categoria, setCategoria] = useState('OUTROS')
  const [descricao, setDescricao] = useState('')
  const [campos, setCampos] = useState({})
  const [erro, setErro] = useState('')
  const [enviando, setEnviando] = useState(false)
  const [resultado, setResultado] = useState(null)

  const op = OPERACOES[operacao]
  const ehTransferencia = op.tipo === 'TRANSFERENCIA'

  async function enviar(e) {
    e.preventDefault()
    const numero = lerValor(valor)
    const novosCampos = {}
    if (Number.isNaN(numero) || numero <= 0) novosCampos.valor = 'Informe um valor maior que zero, como 150,00.'
    if (ehTransferencia && !destino.trim()) novosCampos.contaDestinoNumero = 'Informe o número da conta de destino.'
    setCampos(novosCampos)
    setErro('')
    if (Object.keys(novosCampos).length) return

    const corpo = {
      tipo: op.tipo,
      valor: numero,
      categoria: op.tipo === 'DEPOSITO' ? undefined : categoria,
      descricao: descricao.trim() || undefined,
    }
    if (ehTransferencia) {
      corpo.contaOrigemId = conta.id
      corpo.contaDestinoNumero = destino.trim()
      corpo.modalidade = op.modalidade
    } else if (op.tipo === 'DEPOSITO') {
      corpo.contaDestinoId = conta.id
    } else {
      corpo.contaOrigemId = conta.id
    }

    setEnviando(true)
    try {
      const { dados } = await post('/api/transacoes', corpo)
      setResultado({ transacao: dados })
      aoConcluir()
    } catch (falha) {
      if (falha.status === 400 && Object.keys(falha.campos).length) {
        setCampos(falha.campos)
        setErro(falha.message)
      } else if (falha.status === 422) {
        setResultado({ erro: falha.message })
      } else {
        setErro(falha.message)
      }
    } finally {
      setEnviando(false)
    }
  }

  return (
    <Modal titulo={resultado ? 'Resultado' : 'Nova transação'} aoFechar={aoFechar}>
      {resultado ? (
        <ResultadoTransacao
          {...resultado}
          aoFechar={aoFechar}
          aoFalarComElo={
            aoFalarComElo &&
            (() => {
              aoFechar()
              aoFalarComElo(`Por que minha transferência de ${emReais(resultado.transacao.valor)} ficou em análise?`)
            })
          }
        />
      ) : (
        <form onSubmit={enviar} noValidate className="formulario">
          <div className="segmentos" role="tablist" aria-label="Tipo de operação">
            {Object.entries(OPERACOES).map(([chave, o]) => (
              <button
                key={chave}
                type="button"
                role="tab"
                aria-selected={operacao === chave}
                className={operacao === chave ? 'ativo' : ''}
                onClick={() => setOperacao(chave)}
              >
                {o.titulo}
              </button>
            ))}
          </div>

          <p className="texto-suave">
            {op.tipo === 'DEPOSITO' ? 'Entra na conta' : 'Sai da conta'} <strong>{conta.numero}</strong> · saldo{' '}
            {emReais(conta.saldo)}
          </p>

          {ehTransferencia && (
            <label className="campo">
              <span>Conta de destino</span>
              <input
                placeholder="Ex.: 10002-2"
                value={destino}
                onChange={(e) => setDestino(e.target.value)}
                aria-invalid={Boolean(campos.contaDestinoNumero)}
              />
              {campos.contaDestinoNumero && <small className="campo-erro">{campos.contaDestinoNumero}</small>}
            </label>
          )}

          <label className="campo">
            <span>Valor</span>
            <div className="campo-prefixo">
              <span aria-hidden="true">R$</span>
              <input
                inputMode="decimal"
                placeholder="0,00"
                value={valor}
                onChange={(e) => setValor(e.target.value)}
                aria-invalid={Boolean(campos.valor)}
              />
            </div>
            {campos.valor && <small className="campo-erro">{campos.valor}</small>}
          </label>

          {op.tipo !== 'DEPOSITO' && (
            <label className="campo">
              <span>Categoria</span>
              <select value={categoria} onChange={(e) => setCategoria(e.target.value)}>
                {CATEGORIAS.map(([v, t]) => (
                  <option key={v} value={v}>
                    {t}
                  </option>
                ))}
              </select>
            </label>
          )}

          <label className="campo">
            <span>Descrição (opcional)</span>
            <input value={descricao} maxLength={255} onChange={(e) => setDescricao(e.target.value)} />
            {campos.descricao && <small className="campo-erro">{campos.descricao}</small>}
          </label>

          <Aviso>{erro}</Aviso>

          <button type="submit" className="botao botao-primario botao-largo" disabled={enviando}>
            {enviando ? 'Analisando…' : `Confirmar ${op.titulo}`}
          </button>
        </form>
      )}
    </Modal>
  )
}

/** 💡 Modo Madrugada Protegida: limite de Pix entre 0h e 3h59. */
export function MadrugadaProtegida({ conta, aoFechar, aoSalvar }) {
  const [valor, setValor] = useState(String(conta.limitePixNoturno ?? '1000').replace('.', ','))
  const [erro, setErro] = useState('')
  const [enviando, setEnviando] = useState(false)

  async function salvar(e) {
    e.preventDefault()
    const numero = lerValor(valor)
    if (Number.isNaN(numero) || numero < 0) {
      setErro('Informe um valor válido, como 500,00.')
      return
    }
    setEnviando(true)
    setErro('')
    try {
      const atualizada = await patch(`/api/contas/${conta.id}/limite-noturno`, { limitePixNoturno: numero })
      aoSalvar(atualizada)
      aoFechar()
    } catch (falha) {
      setErro(falha.campos?.limitePixNoturno || falha.message)
    } finally {
      setEnviando(false)
    }
  }

  return (
    <Modal titulo="Madrugada Protegida" aoFechar={aoFechar}>
      <form onSubmit={salvar} className="formulario" noValidate>
        <div className="destaque-lua">
          <span aria-hidden="true">🌙</span>
          <p>
            Entre <strong>0h e 4h</strong> é quando mais acontecem golpes. Pix de madrugada acima deste limite é
            recusado na hora.
          </p>
        </div>
        <p className="texto-suave">
          Limite atual: <strong>{emReais(conta.limitePixNoturno)}</strong>
        </p>
        <label className="campo">
          <span>Novo limite de Pix noturno</span>
          <div className="campo-prefixo">
            <span aria-hidden="true">R$</span>
            <input inputMode="decimal" value={valor} onChange={(e) => setValor(e.target.value)} />
          </div>
        </label>
        <div className="atalhos">
          {[200, 500, 1000].map((v) => (
            <button key={v} type="button" className="botao botao-contorno botao-pequeno" onClick={() => setValor(String(v))}>
              {emReais(v)}
            </button>
          ))}
        </div>
        <Aviso>{erro}</Aviso>
        <button type="submit" className="botao botao-primario botao-largo" disabled={enviando}>
          {enviando ? 'Salvando…' : 'Salvar limite'}
        </button>
      </form>
    </Modal>
  )
}

/** 💡 "Estou sofrendo um golpe": pede confirmação, bloqueia e mostra os próximos passos. */
export function Emergencia({ conta, aoFechar, aoConcluir }) {
  const [resposta, setResposta] = useState(null)
  const [erro, setErro] = useState('')
  const [enviando, setEnviando] = useState(false)

  async function acionar() {
    setEnviando(true)
    setErro('')
    try {
      const { dados } = await post(`/api/contas/${conta.id}/emergencia`)
      setResposta(dados)
      aoConcluir()
    } catch (falha) {
      setErro(falha.message)
    } finally {
      setEnviando(false)
    }
  }

  return (
    <Modal titulo="Estou sofrendo um golpe" aoFechar={aoFechar}>
      {resposta ? (
        <div className="emergencia-feita">
          <div className="resultado resultado-ok">
            <div className="resultado-icone" aria-hidden="true">✓</div>
            <h3>Conta {resposta.numero} bloqueada</h3>
            <p>
              {resposta.transacoesBloqueadas > 0
                ? `${resposta.transacoesBloqueadas} transação(ões) em análise também foram bloqueadas.`
                : 'Nenhum dinheiro sai da conta enquanto ela estiver bloqueada.'}
            </p>
          </div>
          <h3>Próximos passos</h3>
          <ol className="passos">
            {resposta.proximosPassos.map((p) => (
              <li key={p}>{p}</li>
            ))}
          </ol>
          <button type="button" className="botao botao-primario botao-largo" onClick={aoFechar}>
            Entendi
          </button>
        </div>
      ) : (
        <div className="formulario">
          <p>
            Vamos <strong>bloquear a conta {conta.numero}</strong> agora. Nenhum dinheiro sai enquanto ela estiver
            bloqueada, e as transações em análise também são bloqueadas.
          </p>
          <p className="texto-suave">Para desbloquear depois, fale com a nossa equipe.</p>
          <Aviso>{erro}</Aviso>
          <div className="linha-botoes">
            <button type="button" className="botao botao-perigo" onClick={acionar} disabled={enviando}>
              {enviando ? 'Bloqueando…' : 'Sim, bloquear minha conta'}
            </button>
            <button type="button" className="botao botao-contorno" onClick={aoFechar}>
              Cancelar
            </button>
          </div>
        </div>
      )}
    </Modal>
  )
}
