package br.com.bancoelas.service;

import br.com.bancoelas.dto.ResultadoAnalise;
import br.com.bancoelas.dto.TransacaoRequest;
import br.com.bancoelas.exception.RecursoNaoEncontradoException;
import br.com.bancoelas.exception.RegraNegocioException;
import br.com.bancoelas.model.Categoria;
import br.com.bancoelas.model.Conta;
import br.com.bancoelas.model.Modalidade;
import br.com.bancoelas.model.StatusConta;
import br.com.bancoelas.model.StatusTransacao;
import br.com.bancoelas.model.TipoTransacao;
import br.com.bancoelas.model.Transacao;
import br.com.bancoelas.repository.ContaRepository;
import br.com.bancoelas.repository.TransacaoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

/**
 * Depósitos, saques e transferências (Pix/TED) com as regras de negócio 4 a 11.
 * Toda transferência passa pelo modelo de ML ANTES de movimentar o saldo.
 */
@Service
public class TransacaoService {

    /** Regra 10: horário do Modo Madrugada Protegida (0h até 3h59). */
    static final int FIM_MADRUGADA = 4;

    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");

    private final ContaRepository contaRepo;
    private final TransacaoRepository transacaoRepo;
    private final AnaliseFraudeService analiseFraudeService;
    private final AlertaFraudeService alertaFraudeService;
    private final Clock relogio;

    public TransacaoService(ContaRepository contaRepo, TransacaoRepository transacaoRepo,
                            AnaliseFraudeService analiseFraudeService,
                            AlertaFraudeService alertaFraudeService,
                            Clock relogio) {
        this.contaRepo = contaRepo;
        this.transacaoRepo = transacaoRepo;
        this.analiseFraudeService = analiseFraudeService;
        this.alertaFraudeService = alertaFraudeService;
        this.relogio = relogio;
    }

    @Transactional
    public Transacao realizar(TransacaoRequest request) {
        return realizar(request, LocalDateTime.now(relogio));
    }

    /** Recebe o horário para permitir a simulação da demo (Pix de madrugada) e os testes. */
    @Transactional
    public Transacao realizar(TransacaoRequest request, LocalDateTime momento) {
        if (request.tipo() == null) {
            throw new RegraNegocioException("Informe o tipo da transação (DEPOSITO, SAQUE ou TRANSFERENCIA).");
        }
        validarValor(request.valor());
        return switch (request.tipo()) {
            case DEPOSITO -> depositar(request, momento);
            case SAQUE -> sacar(request, momento);
            case TRANSFERENCIA -> transferir(request, momento);
        };
    }

    /** Conta cujo dono precisa ser a cliente logada: a origem, ou o destino no depósito. */
    public Long contaResponsavelId(TransacaoRequest request) {
        return request.tipo() == TipoTransacao.DEPOSITO ? request.contaDestinoId() : request.contaOrigemId();
    }

    @Transactional(readOnly = true)
    public Transacao buscar(Long id) {
        return transacaoRepo.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Transação " + id + " não encontrada"));
    }

    @Transactional(readOnly = true)
    public List<Transacao> extrato(Long contaId) {
        return transacaoRepo.extratoDaConta(contaId);
    }

    /** Lista para o painel: com status filtra (ex.: EM_ANALISE), sem status traz tudo. */
    @Transactional(readOnly = true)
    public List<Transacao> listar(StatusTransacao status) {
        return status == null
                ? transacaoRepo.findAllByOrderByDataHoraDesc()
                : transacaoRepo.findByStatusOrderByDataHoraDesc(status);
    }

    /** Lista só as transações das contas da cliente. */
    @Transactional(readOnly = true)
    public List<Transacao> listarDoCliente(Long clienteId, StatusTransacao status) {
        if (clienteId == null) {
            return List.of();
        }
        List<Long> contaIds = contaRepo.findByClienteId(clienteId).stream().map(Conta::getId).toList();
        if (contaIds.isEmpty()) {
            return List.of();
        }
        return transacaoRepo.doContas(contaIds).stream()
                .filter(t -> status == null || t.getStatus() == status)
                .toList();
    }

    // ------------------------------------------------------------------ operações

    private Transacao depositar(TransacaoRequest r, LocalDateTime momento) {
        if (r.contaDestinoId() == null) {
            throw new RegraNegocioException("Informe a conta que vai receber o depósito (contaDestinoId).");
        }
        Conta conta = buscarConta(r.contaDestinoId());
        validarPodeMovimentar(conta, "A conta");

        conta.setSaldo(conta.getSaldo().add(r.valor()));
        contaRepo.save(conta);

        Categoria categoria = r.categoria() == null ? Categoria.DEPOSITO : r.categoria();
        Transacao t = new Transacao(null, conta, TipoTransacao.DEPOSITO, Modalidade.NAO_SE_APLICA,
                categoria, r.valor(), momento);
        t.setDescricao(r.descricao());
        t.setStatus(StatusTransacao.APROVADA);
        return transacaoRepo.save(t);
    }

    private Transacao sacar(TransacaoRequest r, LocalDateTime momento) {
        if (r.contaOrigemId() == null) {
            throw new RegraNegocioException("Informe a conta do saque (contaOrigemId).");
        }
        Conta conta = buscarConta(r.contaOrigemId());
        validarPodeMovimentar(conta, "A conta");
        validarSaldo(conta, r.valor());

        conta.setSaldo(conta.getSaldo().subtract(r.valor()));
        contaRepo.save(conta);

        Transacao t = new Transacao(conta, null, TipoTransacao.SAQUE, Modalidade.NAO_SE_APLICA,
                categoriaOuOutros(r), r.valor(), momento);
        t.setDescricao(r.descricao());
        t.setStatus(StatusTransacao.APROVADA);
        return transacaoRepo.save(t);
    }

    private Transacao transferir(TransacaoRequest pedido, LocalDateTime momento) {
        TransacaoRequest r = comDestinoPeloNumero(pedido);
        if (r.contaOrigemId() == null || r.contaDestinoId() == null) {
            throw new RegraNegocioException("Informe a conta de origem (contaOrigemId) e a de destino (contaDestinoId).");
        }
        // Regra 6
        if (r.contaOrigemId().equals(r.contaDestinoId())) {
            throw new RegraNegocioException("A conta de origem e a de destino não podem ser a mesma.");
        }
        Modalidade modalidade = r.modalidade() == null ? Modalidade.PIX : r.modalidade();
        if (modalidade == Modalidade.NAO_SE_APLICA) {
            throw new RegraNegocioException("Transferências precisam ser PIX ou TED.");
        }

        Conta origem = buscarConta(r.contaOrigemId());
        Conta destino = buscarConta(r.contaDestinoId());
        validarPodeMovimentar(origem, "A conta de origem");                // Regra 7
        validarPodeMovimentar(destino, "A conta de destino");
        validarSaldo(origem, r.valor());                                     // Regra 5
        validarMadrugadaProtegida(origem, modalidade, r.valor(), momento);   // Regra 10

        Transacao t = new Transacao(origem, destino, TipoTransacao.TRANSFERENCIA, modalidade,
                categoriaOuOutros(r), r.valor(), momento);
        t.setDescricao(r.descricao());

        // Regra 11: análise do modelo de ML antes de movimentar o saldo
        ResultadoAnalise analise = analiseFraudeService.analisar(t);
        t.setProbabilidadeFraude(analise.probabilidade());

        if (analise.suspeita()) {
            t.setStatus(StatusTransacao.EM_ANALISE);
            t.setMotivos(analise.motivos());
            Transacao retida = transacaoRepo.save(t);
            alertaFraudeService.criar(retida, analise);
            return retida;
        }

        origem.setSaldo(origem.getSaldo().subtract(r.valor()));
        destino.setSaldo(destino.getSaldo().add(r.valor()));
        contaRepo.save(origem);
        contaRepo.save(destino);
        t.setStatus(StatusTransacao.APROVADA);
        return transacaoRepo.save(t);
    }

    // ------------------------------------------------------------------ regras

    /** Regra 4 (o DTO já barra com 400; aqui protege quem chama o service direto). */
    private void validarValor(BigDecimal valor) {
        if (valor == null || valor.signum() <= 0) {
            throw new RegraNegocioException("O valor da transação deve ser maior que zero.");
        }
    }

    /** Regra 5 */
    private void validarSaldo(Conta conta, BigDecimal valor) {
        if (conta.getSaldo().compareTo(valor) < 0) {
            throw new RegraNegocioException("Saldo insuficiente. Saldo disponível: " + reais(conta.getSaldo()) + ".");
        }
    }

    /** Regra 7 */
    private void validarPodeMovimentar(Conta conta, String rotulo) {
        if (conta.getStatus() == StatusConta.ENCERRADA) {
            throw new RegraNegocioException(rotulo + " " + conta.getNumero() + " está encerrada e não movimenta dinheiro.");
        }
        if (conta.getStatus() == StatusConta.BLOQUEADA) {
            throw new RegraNegocioException(rotulo + " " + conta.getNumero()
                    + " está bloqueada e não movimenta dinheiro. Fale com a central do Banco Elas.");
        }
    }

    /** Regra 10: Modo Madrugada Protegida. */
    private void validarMadrugadaProtegida(Conta origem, Modalidade modalidade, BigDecimal valor, LocalDateTime momento) {
        boolean madrugada = momento.getHour() < FIM_MADRUGADA;
        if (modalidade == Modalidade.PIX && madrugada && valor.compareTo(origem.getLimitePixNoturno()) > 0) {
            throw new RegraNegocioException("Por segurança, Pix de madrugada está limitado a "
                    + reais(origem.getLimitePixNoturno()) + ". Ajuste seu limite ou tente após as 4h.");
        }
    }

    // ------------------------------------------------------------------ apoio

    /** Troca o número da conta de destino pelo id, quando o pedido veio só com o número. */
    private TransacaoRequest comDestinoPeloNumero(TransacaoRequest r) {
        if (r.contaDestinoId() != null || r.contaDestinoNumero() == null || r.contaDestinoNumero().isBlank()) {
            return r;
        }
        String numero = r.contaDestinoNumero().trim();
        Conta destino = contaRepo.findByNumero(numero)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Conta " + numero + " não encontrada"));
        return new TransacaoRequest(r.contaOrigemId(), destino.getId(), r.tipo(), r.modalidade(),
                r.categoria(), r.valor(), r.descricao(), numero);
    }

    private Conta buscarConta(Long id) {
        return contaRepo.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Conta " + id + " não encontrada"));
    }

    private static Categoria categoriaOuOutros(TransacaoRequest r) {
        return r.categoria() == null ? Categoria.OUTROS : r.categoria();
    }

    static String reais(BigDecimal valor) {
        return "R$ " + String.format(PT_BR, "%,.2f", valor);
    }
}
