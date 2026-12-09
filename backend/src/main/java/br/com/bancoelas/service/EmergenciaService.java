package br.com.bancoelas.service;

import br.com.bancoelas.dto.EmergenciaResponse;
import br.com.bancoelas.exception.RecursoNaoEncontradoException;
import br.com.bancoelas.exception.RegraNegocioException;
import br.com.bancoelas.model.Conta;
import br.com.bancoelas.model.StatusAlerta;
import br.com.bancoelas.model.StatusConta;
import br.com.bancoelas.model.StatusTransacao;
import br.com.bancoelas.model.Transacao;
import br.com.bancoelas.model.Usuario;
import br.com.bancoelas.repository.AlertaFraudeRepository;
import br.com.bancoelas.repository.ContaRepository;
import br.com.bancoelas.repository.TransacaoRepository;
import br.com.bancoelas.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * "Estou sofrendo um golpe" (regra 14): bloqueia a conta e as transações
 * que estavam em análise viram BLOQUEADA (o dinheiro não sai).
 */
@Service
public class EmergenciaService {

    private final ContaRepository contaRepository;
    private final TransacaoRepository transacaoRepository;
    private final AlertaFraudeRepository alertaRepository;
    private final UsuarioRepository usuarioRepository;

    public EmergenciaService(ContaRepository contaRepository,
                             TransacaoRepository transacaoRepository,
                             AlertaFraudeRepository alertaRepository,
                             UsuarioRepository usuarioRepository) {
        this.contaRepository = contaRepository;
        this.transacaoRepository = transacaoRepository;
        this.alertaRepository = alertaRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional
    public EmergenciaResponse acionar(Long contaId) {
        Conta conta = contaRepository.findById(contaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Conta " + contaId + " não encontrada"));
        return bloquear(conta);
    }

    /** Bloqueia todas as contas da cliente logada (rota antiga /api/emergencia/bloquear-conta). */
    @Transactional
    public List<EmergenciaResponse> acionarTodasDoUsuario(String email) {
        Usuario usuario = usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado."));
        if (usuario.getCliente() == null) {
            throw new RegraNegocioException("Usuário não possui cliente vinculada.");
        }

        List<Conta> contas = contaRepository.findByClienteId(usuario.getCliente().getId()).stream()
                .filter(c -> c.getStatus() != StatusConta.ENCERRADA)
                .toList();
        if (contas.isEmpty()) {
            throw new RegraNegocioException("Nenhuma conta ativa vinculada à cliente foi encontrada.");
        }
        return contas.stream().map(this::bloquear).toList();
    }

    private EmergenciaResponse bloquear(Conta conta) {
        if (conta.getStatus() == StatusConta.ENCERRADA) {
            throw new RegraNegocioException("A conta " + conta.getNumero() + " está encerrada e não pode ser bloqueada.");
        }
        conta.setStatus(StatusConta.BLOQUEADA);
        contaRepository.save(conta);

        List<Transacao> retidas = transacaoRepository.findByContaOrigemIdAndStatus(conta.getId(), StatusTransacao.EM_ANALISE);
        for (Transacao t : retidas) {
            t.setStatus(StatusTransacao.BLOQUEADA);
            alertaRepository.findByTransacaoId(t.getId())
                    .filter(a -> a.getStatus() == StatusAlerta.PENDENTE)
                    .ifPresent(a -> {
                        a.setStatus(StatusAlerta.CONFIRMADA);
                        alertaRepository.save(a);
                    });
        }
        transacaoRepository.saveAll(retidas);

        return new EmergenciaResponse(conta.getId(), conta.getNumero(), conta.getStatus(), retidas.size(),
                EmergenciaResponse.MENSAGEM, EmergenciaResponse.PROXIMOS_PASSOS);
    }
}
