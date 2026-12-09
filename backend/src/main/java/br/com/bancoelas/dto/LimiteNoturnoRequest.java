package br.com.bancoelas.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/** PATCH /api/contas/{id}/limite-noturno (Modo Madrugada Protegida). */
public record LimiteNoturnoRequest(

        @Schema(example = "500.00")
        @NotNull(message = "O limite noturno é obrigatório")
        @DecimalMin(value = "0.00", message = "O limite noturno não pode ser negativo")
        @DecimalMax(value = "100000.00", message = "O limite noturno pode ser de no máximo R$ 100.000,00")
        @Digits(integer = 13, fraction = 2, message = "O limite deve ter no máximo 2 casas decimais")
        BigDecimal limitePixNoturno
) {
}
