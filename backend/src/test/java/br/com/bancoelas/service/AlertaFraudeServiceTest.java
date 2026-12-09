package br.com.bancoelas.service;

import br.com.bancoelas.exception.RegraNegocioException;
import br.com.bancoelas.model.AlertaFraude;
import br.com.bancoelas.model.Categoria;
import br.com.bancoelas.model.Conta;
import br.com.bancoelas.model.Modalidade;
import br.com.bancoelas.model.StatusAlerta;
import br.com.bancoelas.model.StatusConta;
import br.com.bancoelas.model.StatusTransacao;
import br.com.bancoelas.model.TipoConta;
import br.com.bancoelas.model.TipoTransacao;
import br.com.bancoelas.model.Transacao;
import br.com.bancoelas.repository.AlertaFraudeRepository;
import br.com.bancoelas.repository.ContaRepository;
import br.com.bancoelas.repository.TransacaoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AlertaFraudeServiceTest {

    @Mock private AlertaFraudeRepository alertaRepo;
    @Mock private TransacaoRepository transacaoRepo;
    @Mock private ContaRepository contaRepo;
    @InjectMocks private AlertaFraudeService service;

    private Conta origem;
    private Conta destino;
    private Transacao transacao;
    private AlertaFraude alerta;

    @BeforeEach
    void preparar() {
        origem = new Conta("10001-1", TipoConta.CORRENTE, new BigDecimal("5200.00"));
        destino = new Conta("98765-4", TipoConta.CORRENTE, BigDecimal.ZERO);
        transacao = new Transacao(origem, destino, TipoTransacao.TRANSFERENCIA, Modalidade.PIX, Categoria.OUTROS,
                new BigDecimal("4800.00"), LocalDateTime.of(2026, 12, 6, 2, 15));
        transacao.setId(10L);
        transacao.setStatus(StatusTransacao.EM_ANALISE);
        alerta = new AlertaFraude(transacao, 0.87, List.of("Transação feita de madrugada (entre 0h e 4h)"));
        when(alertaRepo.findById(3L)).thenReturn(Optional.of(alerta));
        when(alertaRepo.findByTransacaoId(10L)).thenReturn(Optional.of(alerta));
        when(alertaRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    @DisplayName("Confirmar fraude: transação BLOQUEADA e o dinheiro não sai")
    void confirmarFraude() {
        service.confirmarFraude(3L);

        assertThat(transacao.getStatus()).isEqualTo(StatusTransacao.BLOQUEADA);
        assertThat(alerta.getStatus()).isEqualTo(StatusAlerta.CONFIRMADA);
        assertThat(origem.getSaldo()).isEqualByComparingTo("5200.00");
    }

    @Test
    @DisplayName("Liberar: transação APROVADA e o saldo é movimentado")
    void liberar() {
        service.liberarTransacao(3L);

        assertThat(transacao.getStatus()).isEqualTo(StatusTransacao.APROVADA);
        assertThat(alerta.getStatus()).isEqualTo(StatusAlerta.DESCARTADA);
        assertThat(origem.getSaldo()).isEqualByComparingTo("400.00");
        assertThat(destino.getSaldo()).isEqualByComparingTo("4800.00");
    }

    @Test
    @DisplayName("Regra 12: alerta já analisado não pode ser analisado de novo")
    void regra12() {
        service.confirmarFraude(3L);

        assertThatThrownBy(() -> service.liberarTransacao(3L))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("já foi analisado");
        assertThat(origem.getSaldo()).isEqualByComparingTo("5200.00");
    }

    @Test
    @DisplayName("Foi você?: a cliente libera pela transação")
    void liberarPelaTransacao() {
        service.liberarPelaTransacao(10L);

        assertThat(transacao.getStatus()).isEqualTo(StatusTransacao.APROVADA);
    }

    @Test
    @DisplayName("Não libera transação se a conta foi bloqueada no meio do caminho")
    void naoLiberaComContaBloqueada() {
        origem.setStatus(StatusConta.BLOQUEADA);

        assertThatThrownBy(() -> service.liberarTransacao(3L))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("não está ativa");
    }
}
