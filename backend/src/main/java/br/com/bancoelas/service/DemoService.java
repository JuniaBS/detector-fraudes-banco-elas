package br.com.bancoelas.service;

import br.com.bancoelas.dto.TransacaoRequest;
import br.com.bancoelas.exception.RecursoNaoEncontradoException;
import br.com.bancoelas.exception.RegraNegocioException;
import br.com.bancoelas.model.Categoria;
import br.com.bancoelas.model.Conta;
import br.com.bancoelas.model.Modalidade;
import br.com.bancoelas.model.TipoConta;
import br.com.bancoelas.model.TipoTransacao;
import br.com.bancoelas.model.Transacao;
import br.com.bancoelas.repository.ContaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Botão "Simular golpe" da apresentação: cria a transação típica do golpe que o
 * notebook encontrou (Pix de madrugada, conta de destino recém-criada, valor alto
 * em relação ao saldo, categoria "família" como no golpe do falso parente) para a
 * demonstração não depender da sorte. Com o modelo do notebook dá probabilidade 0,48.
 */
@Service
public class DemoService {

    static final String CONTA_VITIMA_PADRAO = "10001-1";
    static final LocalTime HORARIO_DO_GOLPE = LocalTime.of(2, 15);
    private static final BigDecimal PERCENTUAL_DO_SALDO = new BigDecimal("0.90");

    private final ContaRepository contaRepository;
    private final TransacaoService transacaoService;
    private final Clock relogio;

    public DemoService(ContaRepository contaRepository, TransacaoService transacaoService, Clock relogio) {
        this.contaRepository = contaRepository;
        this.transacaoService = transacaoService;
        this.relogio = relogio;
    }

    @Transactional
    public Transacao simularGolpe(Long contaOrigemId) {
        Conta vitima = contaOrigemId != null
                ? contaRepository.findById(contaOrigemId)
                    .orElseThrow(() -> new RecursoNaoEncontradoException("Conta " + contaOrigemId + " não encontrada"))
                : contaRepository.findByNumero(CONTA_VITIMA_PADRAO)
                    .orElseThrow(() -> new RecursoNaoEncontradoException(
                            "Conta de demonstração " + CONTA_VITIMA_PADRAO + " não encontrada. Informe contaOrigemId."));

        BigDecimal valor = vitima.getSaldo().multiply(PERCENTUAL_DO_SALDO).setScale(2, RoundingMode.DOWN)
                .min(vitima.getLimitePixNoturno());
        if (valor.signum() <= 0) {
            throw new RegraNegocioException("A conta " + vitima.getNumero()
                    + " não tem saldo ou limite de Pix noturno para a simulação.");
        }

        Conta golpista = contaRepository.save(new Conta(numeroLivre(), TipoConta.CORRENTE, BigDecimal.ZERO));

        TransacaoRequest pedido = new TransacaoRequest(vitima.getId(), golpista.getId(),
                TipoTransacao.TRANSFERENCIA, Modalidade.PIX, Categoria.FAMILIA, valor,
                "Simulação: golpe do falso parente");
        LocalDateTime madrugada = LocalDate.now(relogio).atTime(HORARIO_DO_GOLPE);
        return transacaoService.realizar(pedido, madrugada);
    }

    private String numeroLivre() {
        String numero;
        do {
            int base = ThreadLocalRandom.current().nextInt(90000, 100000);
            numero = base + "-" + ThreadLocalRandom.current().nextInt(10);
        } while (contaRepository.existsByNumero(numero));
        return numero;
    }
}
