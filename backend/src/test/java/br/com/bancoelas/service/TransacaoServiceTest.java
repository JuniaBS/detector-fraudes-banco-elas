package br.com.bancoelas.service;

import br.com.bancoelas.dto.ResultadoAnalise;
import br.com.bancoelas.dto.TransacaoRequest;
import br.com.bancoelas.exception.RecursoNaoEncontradoException;
import br.com.bancoelas.exception.RegraNegocioException;
import br.com.bancoelas.model.Conta;
import br.com.bancoelas.model.Modalidade;
import br.com.bancoelas.model.StatusConta;
import br.com.bancoelas.model.StatusTransacao;
import br.com.bancoelas.model.TipoConta;
import br.com.bancoelas.model.TipoTransacao;
import br.com.bancoelas.model.Transacao;
import br.com.bancoelas.repository.ContaRepository;
import br.com.bancoelas.repository.TransacaoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TransacaoServiceTest {

    private static final LocalDateTime TARDE = LocalDateTime.of(2026, 12, 6, 15, 0);
    private static final LocalDateTime MADRUGADA = LocalDateTime.of(2026, 12, 6, 2, 15);
    private static final ResultadoAnalise NORMAL = new ResultadoAnalise(false, 0.05, 0.3, List.of());

    @Mock private ContaRepository contaRepo;
    @Mock private TransacaoRepository transacaoRepo;
    @Mock private AnaliseFraudeService analise;
    @Mock private AlertaFraudeService alertas;

    private TransacaoService service;
    private Conta origem;
    private Conta destino;

    @BeforeEach
    void preparar() {
        service = new TransacaoService(contaRepo, transacaoRepo, analise, alertas, Clock.systemDefaultZone());
        origem = conta(1L, "10001-1", "1000.00");
        destino = conta(2L, "10002-2", "100.00");
        when(contaRepo.findById(1L)).thenReturn(Optional.of(origem));
        when(contaRepo.findById(2L)).thenReturn(Optional.of(destino));
        when(transacaoRepo.save(any(Transacao.class))).thenAnswer(inv -> inv.getArgument(0));
        when(analise.analisar(any())).thenReturn(NORMAL);
    }

    private static Conta conta(Long id, String numero, String saldo) {
        Conta c = new Conta(numero, TipoConta.CORRENTE, new BigDecimal(saldo));
        c.setId(id);
        return c;
    }

    private static TransacaoRequest pix(String valor) {
        return new TransacaoRequest(1L, 2L, TipoTransacao.TRANSFERENCIA, Modalidade.PIX, null, new BigDecimal(valor), null);
    }

    @Test
    @DisplayName("Transferência aprovada movimenta os dois saldos")
    void transferenciaAprovada() {
        Transacao t = service.realizar(pix("300.00"), TARDE);

        assertThat(t.getStatus()).isEqualTo(StatusTransacao.APROVADA);
        assertThat(origem.getSaldo()).isEqualByComparingTo("700.00");
        assertThat(destino.getSaldo()).isEqualByComparingTo("400.00");
        assertThat(t.getProbabilidadeFraude()).isEqualTo(0.05);
    }

    @Test
    @DisplayName("Transferência aceita o número da conta de destino no lugar do id")
    void transferenciaPeloNumeroDoDestino() {
        when(contaRepo.findByNumero("10002-2")).thenReturn(Optional.of(destino));
        TransacaoRequest r = new TransacaoRequest(1L, null, TipoTransacao.TRANSFERENCIA, Modalidade.PIX, null,
                new BigDecimal("100.00"), null, " 10002-2 ");

        Transacao t = service.realizar(r, TARDE);

        assertThat(t.getStatus()).isEqualTo(StatusTransacao.APROVADA);
        assertThat(destino.getSaldo()).isEqualByComparingTo("200.00");
    }

    @Test
    @DisplayName("Número de destino inexistente devolve 404")
    void numeroDoDestinoInexistente() {
        when(contaRepo.findByNumero("99999-9")).thenReturn(Optional.empty());
        TransacaoRequest r = new TransacaoRequest(1L, null, TipoTransacao.TRANSFERENCIA, Modalidade.PIX, null,
                new BigDecimal("100.00"), null, "99999-9");

        assertThatThrownBy(() -> service.realizar(r, TARDE))
                .isInstanceOf(RecursoNaoEncontradoException.class)
                .hasMessageContaining("99999-9");
    }

    @Test
    @DisplayName("Depósito soma no saldo e não passa pelo modelo")
    void deposito() {
        TransacaoRequest r = new TransacaoRequest(null, 2L, TipoTransacao.DEPOSITO, null, null, new BigDecimal("50.00"), null);

        Transacao t = service.realizar(r, TARDE);

        assertThat(t.getStatus()).isEqualTo(StatusTransacao.APROVADA);
        assertThat(destino.getSaldo()).isEqualByComparingTo("150.00");
        verifyNoInteractions(analise);
    }

    @Test
    @DisplayName("Saque desconta do saldo")
    void saque() {
        TransacaoRequest r = new TransacaoRequest(1L, null, TipoTransacao.SAQUE, null, null, new BigDecimal("200.00"), null);

        service.realizar(r, TARDE);

        assertThat(origem.getSaldo()).isEqualByComparingTo("800.00");
    }

    @Test
    @DisplayName("Regra 4: valor precisa ser maior que zero")
    void regra4ValorPositivo() {
        assertThatThrownBy(() -> service.realizar(pix("0.00"), TARDE))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("maior que zero");
    }

    @Test
    @DisplayName("Regra 5: não transfere mais do que o saldo")
    void regra5SaldoInsuficiente() {
        assertThatThrownBy(() -> service.realizar(pix("1000.01"), TARDE))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("Saldo insuficiente");
        assertThat(origem.getSaldo()).isEqualByComparingTo("1000.00");
    }

    @Test
    @DisplayName("Regra 5: não saca mais do que o saldo")
    void regra5SaqueSemSaldo() {
        TransacaoRequest r = new TransacaoRequest(1L, null, TipoTransacao.SAQUE, null, null, new BigDecimal("5000.00"), null);

        assertThatThrownBy(() -> service.realizar(r, TARDE))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("Saldo insuficiente");
    }

    @Test
    @DisplayName("Regra 6: origem e destino não podem ser a mesma conta")
    void regra6MesmaConta() {
        TransacaoRequest r = new TransacaoRequest(1L, 1L, TipoTransacao.TRANSFERENCIA, Modalidade.PIX, null, BigDecimal.TEN, null);

        assertThatThrownBy(() -> service.realizar(r, TARDE))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("não podem ser a mesma");
    }

    @Test
    @DisplayName("Regra 7: conta bloqueada não movimenta dinheiro")
    void regra7ContaBloqueada() {
        origem.setStatus(StatusConta.BLOQUEADA);

        assertThatThrownBy(() -> service.realizar(pix("10.00"), TARDE))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("bloqueada");
    }

    @Test
    @DisplayName("Regra 7: conta encerrada não recebe dinheiro")
    void regra7DestinoEncerrado() {
        destino.setStatus(StatusConta.ENCERRADA);

        assertThatThrownBy(() -> service.realizar(pix("10.00"), TARDE))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("encerrada");
    }

    @Test
    @DisplayName("Regra 10: Pix de madrugada acima do limite noturno é recusado com a mensagem combinada")
    void regra10MadrugadaProtegida() {
        assertThatCode(() -> service.realizar(pix("1000.00"), MADRUGADA.withHour(0)))
                .doesNotThrowAnyException();

        origem.setSaldo(new BigDecimal("5000.00"));
        assertThatThrownBy(() -> service.realizar(pix("1500.00"), MADRUGADA))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessage("Por segurança, Pix de madrugada está limitado a R$ 1.000,00. Ajuste seu limite ou tente após as 4h.");
    }

    @Test
    @DisplayName("Regra 10: às 4h o limite noturno não vale mais")
    void regra10DepoisDas4h() {
        origem.setSaldo(new BigDecimal("5000.00"));

        Transacao t = service.realizar(pix("1500.00"), MADRUGADA.withHour(4).withMinute(0));

        assertThat(t.getStatus()).isEqualTo(StatusTransacao.APROVADA);
    }

    @Test
    @DisplayName("Regra 10: o limite noturno vale só para Pix (TED de madrugada segue para o modelo)")
    void regra10NaoValeParaTed() {
        origem.setSaldo(new BigDecimal("5000.00"));
        TransacaoRequest ted = new TransacaoRequest(1L, 2L, TipoTransacao.TRANSFERENCIA, Modalidade.TED, null,
                new BigDecimal("1500.00"), null);

        assertThat(service.realizar(ted, MADRUGADA).getStatus()).isEqualTo(StatusTransacao.APROVADA);
    }

    @Test
    @DisplayName("Regra 10: a cliente pode aumentar o limite noturno")
    void regra10LimiteAjustado() {
        origem.setSaldo(new BigDecimal("5000.00"));
        origem.setLimitePixNoturno(new BigDecimal("2000.00"));

        assertThat(service.realizar(pix("1500.00"), MADRUGADA).getStatus()).isEqualTo(StatusTransacao.APROVADA);
    }

    @Test
    @DisplayName("Regra 11: transação suspeita fica EM_ANALISE, não movimenta o saldo e gera alerta")
    void regra11Suspeita() {
        ResultadoAnalise suspeita = new ResultadoAnalise(true, 0.87, 0.3, List.of("Primeira transferência para este destino"));
        when(analise.analisar(any())).thenReturn(suspeita);

        Transacao t = service.realizar(pix("900.00"), TARDE);

        assertThat(t.getStatus()).isEqualTo(StatusTransacao.EM_ANALISE);
        assertThat(t.getMotivos()).containsExactly("Primeira transferência para este destino");
        assertThat(origem.getSaldo()).isEqualByComparingTo("1000.00");
        assertThat(destino.getSaldo()).isEqualByComparingTo("100.00");
        verify(alertas).criar(t, suspeita);
    }

    @Test
    @DisplayName("Transferência precisa ser PIX ou TED")
    void modalidadeInvalida() {
        TransacaoRequest r = new TransacaoRequest(1L, 2L, TipoTransacao.TRANSFERENCIA, Modalidade.NAO_SE_APLICA, null, BigDecimal.TEN, null);

        assertThatThrownBy(() -> service.realizar(r, TARDE))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("PIX ou TED");
    }

    @Test
    @DisplayName("Conta inexistente devolve 404")
    void contaInexistente() {
        when(contaRepo.findById(99L)).thenReturn(Optional.empty());
        TransacaoRequest r = new TransacaoRequest(1L, 99L, TipoTransacao.TRANSFERENCIA, Modalidade.PIX, null, BigDecimal.TEN, null);

        assertThatThrownBy(() -> service.realizar(r, TARDE))
                .isInstanceOf(RecursoNaoEncontradoException.class);
        verify(transacaoRepo, never()).save(any());
    }

    @Test
    @DisplayName("Valor em reais no formato brasileiro")
    void formatoReais() {
        assertThat(TransacaoService.reais(new BigDecimal("1234567.5"))).isEqualTo("R$ 1.234.567,50");
    }
}
