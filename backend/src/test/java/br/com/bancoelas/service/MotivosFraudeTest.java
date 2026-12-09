package br.com.bancoelas.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class MotivosFraudeTest {

    @Test
    @DisplayName("Golpe típico: todos os motivos aparecem, em português")
    void golpeTipico() {
        var motivos = MotivosFraude.gerar(LocalDateTime.of(2026, 12, 6, 2, 15), 3, true, 5,
                new BigDecimal("4800"), new BigDecimal("5200"));

        assertThat(motivos).containsExactly(
                "Transação feita de madrugada (entre 0h e 4h)",
                "Conta de destino criada há menos de 30 dias",
                "Primeira transferência para este destino",
                "Muitas transações nas últimas 24h",
                "Valor alto em relação ao saldo");
    }

    @Test
    @DisplayName("Transação comum não tem motivos")
    void transacaoComum() {
        var motivos = MotivosFraude.gerar(LocalDateTime.of(2026, 12, 6, 15, 0), 800, false, 1,
                new BigDecimal("50"), new BigDecimal("5200"));

        assertThat(motivos).isEmpty();
    }

    @Test
    @DisplayName("Sem conta de destino (-1) não conta como conta nova")
    void semDestino() {
        var motivos = MotivosFraude.gerar(LocalDateTime.of(2026, 12, 6, 15, 0), -1, false, 0,
                new BigDecimal("10"), new BigDecimal("5200"));

        assertThat(motivos).isEmpty();
    }
}
