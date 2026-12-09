package br.com.bancoelas.service;

import br.com.bancoelas.dto.EmergenciaResponse;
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
import br.com.bancoelas.repository.UsuarioRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmergenciaServiceTest {

    @Mock private ContaRepository contaRepository;
    @Mock private TransacaoRepository transacaoRepository;
    @Mock private AlertaFraudeRepository alertaRepository;
    @Mock private UsuarioRepository usuarioRepository;
    @InjectMocks private EmergenciaService service;

    @Test
    @DisplayName("Regra 14: bloqueia a conta e as transações EM_ANALISE viram BLOQUEADA")
    void regra14() {
        Conta conta = new Conta("10001-1", TipoConta.CORRENTE, new BigDecimal("5200.00"));
        conta.setId(1L);
        Transacao retida = new Transacao(conta, null, TipoTransacao.TRANSFERENCIA, Modalidade.PIX, Categoria.OUTROS,
                new BigDecimal("4800.00"), LocalDateTime.now());
        retida.setId(10L);
        retida.setStatus(StatusTransacao.EM_ANALISE);
        AlertaFraude alerta = new AlertaFraude(retida, 0.87, List.of());

        when(contaRepository.findById(1L)).thenReturn(Optional.of(conta));
        when(transacaoRepository.findByContaOrigemIdAndStatus(1L, StatusTransacao.EM_ANALISE)).thenReturn(List.of(retida));
        when(alertaRepository.findByTransacaoId(10L)).thenReturn(Optional.of(alerta));

        EmergenciaResponse resposta = service.acionar(1L);

        assertThat(conta.getStatus()).isEqualTo(StatusConta.BLOQUEADA);
        assertThat(retida.getStatus()).isEqualTo(StatusTransacao.BLOQUEADA);
        assertThat(alerta.getStatus()).isEqualTo(StatusAlerta.CONFIRMADA);
        assertThat(resposta.transacoesBloqueadas()).isEqualTo(1);
        assertThat(resposta.mensagem()).contains("MED do Pix");
        assertThat(resposta.proximosPassos()).hasSize(3);
    }

    @Test
    @DisplayName("Conta encerrada não pode ser bloqueada")
    void contaEncerrada() {
        Conta conta = new Conta("10001-1", TipoConta.CORRENTE, BigDecimal.ZERO);
        conta.setStatus(StatusConta.ENCERRADA);
        when(contaRepository.findById(1L)).thenReturn(Optional.of(conta));

        assertThatThrownBy(() -> service.acionar(1L)).isInstanceOf(RegraNegocioException.class);
    }
}
