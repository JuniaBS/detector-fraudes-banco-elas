package br.com.bancoelas.service;

import br.com.bancoelas.dto.EmergenciaResponse;
import br.com.bancoelas.model.Categoria;
import br.com.bancoelas.model.Cliente;
import br.com.bancoelas.model.Conta;
import br.com.bancoelas.model.Modalidade;
import br.com.bancoelas.model.PerfilUsuario;
import br.com.bancoelas.model.StatusTransacao;
import br.com.bancoelas.model.TipoConta;
import br.com.bancoelas.model.TipoTransacao;
import br.com.bancoelas.model.Transacao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FerramentasEloTest {

    private final ContaService contas = mock(ContaService.class);
    private final TransacaoService transacoes = mock(TransacaoService.class);
    private final AlertaFraudeService alertas = mock(AlertaFraudeService.class);
    private final EmergenciaService emergencia = mock(EmergenciaService.class);

    private Conta contaMaria;
    private Conta contaAna;

    @BeforeEach
    void preparar() {
        Cliente maria = new Cliente("Maria", "12345678900", "maria@bancoelas.com", null);
        maria.setId(1L);
        Cliente ana = new Cliente("Ana", "98765432100", "ana@bancoelas.com", null);
        ana.setId(2L);
        contaMaria = new Conta("10001-1", TipoConta.CORRENTE, new BigDecimal("5200.00"), maria);
        contaMaria.setId(1L);
        contaAna = new Conta("10002-2", TipoConta.CORRENTE, new BigDecimal("830.50"), ana);
        contaAna.setId(2L);
        when(contas.buscarEntidadePorNumero("10001-1")).thenReturn(contaMaria);
        when(contas.buscarEntidadePorNumero("10002-2")).thenReturn(contaAna);
    }

    private FerramentasElo ferramentasDa(PerfilUsuario perfil, Long clienteId) {
        return new FerramentasElo(new ContextoAcesso("x@bancoelas.com", perfil, clienteId),
                contas, transacoes, alertas, emergencia);
    }

    @Test
    @DisplayName("A cliente não consegue consultar a conta de outra pessoa pela Elô")
    void naoVeContaDeOutra() {
        Object resposta = ferramentasDa(PerfilUsuario.CLIENTE, 1L).consultarConta("10002-2");

        assertThat(resposta).isInstanceOf(Map.class);
        assertThat(((Map<?, ?>) resposta).get("erro").toString()).contains("suas próprias contas");
    }

    @Test
    @DisplayName("Foi você? Sim: a Elô libera a transação da própria cliente")
    void confirmaTransacao() {
        Transacao t = new Transacao(contaMaria, contaAna, TipoTransacao.TRANSFERENCIA, Modalidade.PIX,
                Categoria.OUTROS, BigDecimal.TEN, LocalDateTime.now());
        t.setId(10L);
        t.setStatus(StatusTransacao.EM_ANALISE);
        when(transacoes.buscar(10L)).thenReturn(t);

        ferramentasDa(PerfilUsuario.CLIENTE, 1L).confirmarTransacaoPelaCliente(10L);

        verify(alertas).liberarPelaTransacao(10L);
    }

    @Test
    @DisplayName("Foi você? A cliente não libera transação de outra pessoa")
    void naoConfirmaTransacaoDeOutra() {
        Transacao t = new Transacao(contaAna, contaMaria, TipoTransacao.TRANSFERENCIA, Modalidade.PIX,
                Categoria.OUTROS, BigDecimal.TEN, LocalDateTime.now());
        when(transacoes.buscar(11L)).thenReturn(t);

        ferramentasDa(PerfilUsuario.CLIENTE, 1L).confirmarTransacaoPelaCliente(11L);

        verify(alertas, never()).liberarPelaTransacao(any());
    }

    @Test
    @DisplayName("Foi você? Não: a Elô aciona a emergência da conta da cliente")
    void acionaEmergencia() {
        when(emergencia.acionar(1L)).thenReturn(new EmergenciaResponse(1L, "10001-1", null, 1,
                EmergenciaResponse.MENSAGEM, EmergenciaResponse.PROXIMOS_PASSOS));

        Object resposta = ferramentasDa(PerfilUsuario.CLIENTE, 1L).acionarEmergencia("10001-1");

        assertThat(resposta).isInstanceOf(EmergenciaResponse.class);
    }

    @Test
    @DisplayName("Analista não aciona emergência pelo chat")
    void analistaNaoAcionaEmergencia() {
        ferramentasDa(PerfilUsuario.ANALISTA, null).acionarEmergencia("10001-1");

        verify(emergencia, never()).acionar(any());
    }
}
