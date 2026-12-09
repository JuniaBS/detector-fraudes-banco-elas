package br.com.bancoelas.service;

import br.com.bancoelas.dto.ResultadoAnalise;
import br.com.bancoelas.model.Categoria;
import br.com.bancoelas.model.Cliente;
import br.com.bancoelas.model.Conta;
import br.com.bancoelas.model.Modalidade;
import br.com.bancoelas.model.StatusTransacao;
import br.com.bancoelas.model.TipoConta;
import br.com.bancoelas.model.TipoTransacao;
import br.com.bancoelas.model.Transacao;
import br.com.bancoelas.repository.TransacaoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/** A API Python é "mockada": nenhum teste depende dela estar no ar. */
class AnaliseFraudeHttpServiceTest {

    private static final LocalDateTime MADRUGADA = LocalDateTime.of(2026, 12, 6, 2, 15);

    private MockRestServiceServer servidorFalso;
    private AnaliseFraudeHttpService service;
    private Transacao golpe;

    @BeforeEach
    void preparar() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://ml");
        servidorFalso = MockRestServiceServer.bindTo(builder).build();

        TransacaoRepository repo = mock(TransacaoRepository.class);
        when(repo.existsByContaOrigemIdAndContaDestinoIdAndStatus(anyLong(), anyLong(), eq(StatusTransacao.APROVADA)))
                .thenReturn(false);
        when(repo.countByContaOrigemIdAndDataHoraAfter(anyLong(), any())).thenReturn(5L);

        service = new AnaliseFraudeHttpService(repo, builder.build(), 0.3);

        Cliente maria = new Cliente("Maria", "12345678900", "maria@email.com", null);
        maria.setDataNascimento(LocalDate.of(1958, 3, 10));
        Conta origem = new Conta("10001-1", TipoConta.CORRENTE, new BigDecimal("5200.00"), maria);
        origem.setId(1L);
        origem.setDataCriacao(MADRUGADA.minusYears(8));
        Conta destino = new Conta("98765-4", TipoConta.CORRENTE, BigDecimal.ZERO);
        destino.setId(2L);
        destino.setDataCriacao(MADRUGADA.minusDays(3));

        golpe = new Transacao(origem, destino, TipoTransacao.TRANSFERENCIA, Modalidade.PIX, Categoria.OUTROS,
                new BigDecimal("4800.00"), MADRUGADA);
    }

    @Test
    @DisplayName("Envia os campos do contrato P2 ↔ P3 e devolve os motivos quando é suspeita")
    void suspeita() {
        servidorFalso.expect(requestTo("http://ml/prever"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.data_hora").value("2026-12-06T02:15"))
                .andExpect(jsonPath("$.idade_cliente").value(68))
                .andExpect(jsonPath("$.tipo_conta").value("corrente"))
                .andExpect(jsonPath("$.tipo_transacao").value("transferencia"))
                .andExpect(jsonPath("$.modalidade").value("pix"))
                .andExpect(jsonPath("$.categoria").value("outros"))
                .andExpect(jsonPath("$.valor").value(4800.0))
                .andExpect(jsonPath("$.saldo_antes").value(5200.0))
                .andExpect(jsonPath("$.destino_novo").value("sim"))
                .andExpect(jsonPath("$.idade_conta_destino_dias").value(3))
                .andExpect(jsonPath("$.transacoes_24h").value(5))
                .andRespond(withSuccess("""
                        {"suspeita": true, "classificacao": "suspeita", "probabilidade": 0.87, "limiar": 0.3}
                        """, MediaType.APPLICATION_JSON));

        ResultadoAnalise resultado = service.analisar(golpe);

        servidorFalso.verify();
        assertThat(resultado.suspeita()).isTrue();
        assertThat(resultado.probabilidade()).isEqualTo(0.87);
        assertThat(resultado.motivos()).contains(
                "Transação feita de madrugada (entre 0h e 4h)",
                "Conta de destino criada há menos de 30 dias",
                "Primeira transferência para este destino");
    }

    @Test
    @DisplayName("Transação normal não traz motivos")
    void normal() {
        servidorFalso.expect(requestTo("http://ml/prever"))
                .andRespond(withSuccess("""
                        {"suspeita": false, "classificacao": "normal", "probabilidade": 0.02, "limiar": 0.3}
                        """, MediaType.APPLICATION_JSON));

        ResultadoAnalise resultado = service.analisar(golpe);

        assertThat(resultado.suspeita()).isFalse();
        assertThat(resultado.motivos()).isEmpty();
    }

    @Test
    @DisplayName("API Python fora do ar: não derruba, deixa em análise com o motivo combinado")
    void foraDoAr() {
        servidorFalso.expect(requestTo("http://ml/prever")).andRespond(withServerError());

        ResultadoAnalise resultado = service.analisar(golpe);

        assertThat(resultado.suspeita()).isTrue();
        assertThat(resultado.motivos()).first().isEqualTo("Análise automática indisponível");
    }
}
