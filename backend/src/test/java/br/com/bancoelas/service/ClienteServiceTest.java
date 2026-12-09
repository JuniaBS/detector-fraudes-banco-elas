package br.com.bancoelas.service;

import br.com.bancoelas.dto.ClienteRequestDTO;
import br.com.bancoelas.exception.RecursoNaoEncontradoException;
import br.com.bancoelas.exception.RegraNegocioException;
import br.com.bancoelas.model.Cliente;
import br.com.bancoelas.repository.ClienteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClienteServiceTest {

    /** "Hoje" fixo: 06/12/2026. */
    private static final Clock HOJE = Clock.fixed(Instant.parse("2026-12-06T15:00:00Z"), ZoneId.of("UTC"));

    @Mock
    private ClienteRepository repo;

    private ClienteService service;

    @BeforeEach
    void preparar() {
        service = new ClienteService(repo, HOJE);
    }

    private static ClienteRequestDTO pedido(LocalDate nascimento) {
        return new ClienteRequestDTO("Maria Souza", "12345678900", "maria@email.com", nascimento, null);
    }

    @Test
    @DisplayName("Cadastra cliente maior de idade")
    void cadastra() {
        when(repo.save(any(Cliente.class))).thenAnswer(inv -> inv.getArgument(0));

        Cliente c = service.criar(pedido(LocalDate.of(1958, 3, 10)));

        assertThat(c.getNome()).isEqualTo("Maria Souza");
    }

    @Test
    @DisplayName("Regra 8: CPF é único")
    void regra8CpfUnico() {
        when(repo.existsByCpf("12345678900")).thenReturn(true);

        assertThatThrownBy(() -> service.criar(pedido(LocalDate.of(1958, 3, 10))))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("CPF");
        verify(repo, never()).save(any());
    }

    @Test
    @DisplayName("Regra 9: menor de 18 anos não abre conta")
    void regra9MenorDeIdade() {
        assertThatThrownBy(() -> service.criar(pedido(LocalDate.of(2008, 12, 7))))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("18 anos");
        verify(repo, never()).save(any());
    }

    @Test
    @DisplayName("Regra 9: quem faz 18 anos hoje já pode")
    void regra9FazDezoitoHoje() {
        when(repo.save(any(Cliente.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThat(service.criar(pedido(LocalDate.of(2008, 12, 6)))).isNotNull();
    }

    @Test
    @DisplayName("Cliente inexistente devolve 404")
    void inexistente() {
        when(repo.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.buscarPorId(9L)).isInstanceOf(RecursoNaoEncontradoException.class);
    }
}
