package br.com.bancoelas.service;

import br.com.bancoelas.dto.ResultadoAnalise;
import br.com.bancoelas.exception.RecursoNaoEncontradoException;
import br.com.bancoelas.exception.RegraNegocioException;
import br.com.bancoelas.model.AlertaFraude;
import br.com.bancoelas.model.Conta;
import br.com.bancoelas.model.StatusAlerta;
import br.com.bancoelas.model.StatusConta;
import br.com.bancoelas.model.StatusTransacao;
import br.com.bancoelas.model.Transacao;
import br.com.bancoelas.repository.AlertaFraudeRepository;
import br.com.bancoelas.repository.ContaRepository;
import br.com.bancoelas.repository.TransacaoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Alertas de fraude: criados quando o modelo retém uma transação (regra 11)
 * e analisados uma única vez pelo analista ou pela própria cliente via Elô (regra 12).
 */
@Service
public class AlertaFraudeService {

    private final AlertaFraudeRepository alertaRepo;
    private final TransacaoRepository transacaoRepo;
    private final ContaRepository contaRepo;

    public AlertaFraudeService(AlertaFraudeRepository alertaRepo,
                               TransacaoRepository transacaoRepo,
                               ContaRepository contaRepo) {
        this.alertaRepo = alertaRepo;
        this.transacaoRepo = transacaoRepo;
        this.contaRepo = contaRepo;
    }

    @Transactional
    public AlertaFraude criar(Transacao transacao, ResultadoAnalise resultado) {
        return alertaRepo.save(new AlertaFraude(transacao, resultado.probabilidade(), resultado.motivos()));
    }

    @Transactional(readOnly = true)
    public List<AlertaFraude> listar(StatusAlerta status) {
        return status == null
                ? alertaRepo.findAllByOrderByDataHoraDesc()
                : alertaRepo.findByStatusOrderByDataHoraDesc(status);
    }

    @Transactional(readOnly = true)
    public List<AlertaFraude> listarPorConta(Long contaId) {
        return alertaRepo.findByTransacaoContaOrigemIdOrderByDataHoraDesc(contaId);
    }

    @Transactional(readOnly = true)
    public AlertaFraude buscar(Long id) {
        return alertaRepo.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Alerta " + id + " não encontrado."));
    }

    /** É fraude: a transação fica BLOQUEADA e o dinheiro não sai. */
    @Transactional
    public AlertaFraude confirmarFraude(Long id) {
        AlertaFraude alerta = buscarPendente(id);
        Transacao transacao = alerta.getTransacao();
        transacao.setStatus(StatusTransacao.BLOQUEADA);
        transacaoRepo.save(transacao);
        alerta.setStatus(StatusAlerta.CONFIRMADA);
        return alertaRepo.save(alerta);
    }

    /** Não é fraude (analista): a transação é aprovada e o saldo é movimentado. */
    @Transactional
    public AlertaFraude liberarTransacao(Long id) {
        return liberar(buscarPendente(id));
    }

    /** "Foi você?": a cliente confirmou pela Elô que fez a transação. */
    @Transactional
    public AlertaFraude liberarPelaTransacao(Long transacaoId) {
        AlertaFraude alerta = alertaRepo.findByTransacaoId(transacaoId)
                .orElseThrow(() -> new RegraNegocioException(
                        "A transação " + transacaoId + " não está em análise de segurança."));
        validarPendente(alerta);
        return liberar(alerta);
    }

    private AlertaFraude liberar(AlertaFraude alerta) {
        Transacao transacao = alerta.getTransacao();
        if (transacao.getStatus() != StatusTransacao.EM_ANALISE) {
            throw new RegraNegocioException("Só é possível liberar transações que estão em análise.");
        }

        Conta origem = transacao.getContaOrigem();
        Conta destino = transacao.getContaDestino();
        validarAtiva(origem);
        validarAtiva(destino);
        if (origem.getSaldo().compareTo(transacao.getValor()) < 0) {
            throw new RegraNegocioException("Saldo insuficiente para liberar a transação.");
        }

        origem.setSaldo(origem.getSaldo().subtract(transacao.getValor()));
        contaRepo.save(origem);
        if (destino != null) {
            destino.setSaldo(destino.getSaldo().add(transacao.getValor()));
            contaRepo.save(destino);
        }

        transacao.setStatus(StatusTransacao.APROVADA);
        transacaoRepo.save(transacao);

        alerta.setStatus(StatusAlerta.DESCARTADA);
        return alertaRepo.save(alerta);
    }

    private static void validarAtiva(Conta conta) {
        if (conta != null && conta.getStatus() != StatusConta.ATIVA) {
            throw new RegraNegocioException("A conta " + conta.getNumero()
                    + " não está ativa, por isso a transação não pode ser liberada.");
        }
    }

    private AlertaFraude buscarPendente(Long id) {
        AlertaFraude alerta = buscar(id);
        validarPendente(alerta);
        return alerta;
    }

    /** Regra 12 */
    private static void validarPendente(AlertaFraude alerta) {
        if (alerta.getStatus() != StatusAlerta.PENDENTE) {
            throw new RegraNegocioException("Este alerta já foi analisado e não pode ser analisado de novo.");
        }
    }
}
