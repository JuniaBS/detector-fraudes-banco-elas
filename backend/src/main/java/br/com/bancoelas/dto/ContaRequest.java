package br.com.bancoelas.dto;

import br.com.bancoelas.model.TipoConta;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;

/**
 * MOLDE de DTO de entrada: é o que a API RECEBE.
 * As anotações de validação geram erro 400 com mensagem clara (ver GlobalExceptionHandler).
 */
public record ContaRequest(

        @Schema(example = "12345-6")
        @NotBlank(message = "O número da conta é obrigatório")
        @Pattern(regexp = "\\d{4,10}(-\\d)?", message = "O número da conta deve ter de 4 a 10 dígitos, com dígito verificador opcional (ex.: 12345-6)")
        String numero,

        @Schema(example = "CORRENTE")
        @NotNull(message = "O tipo da conta é obrigatório (CORRENTE ou POUPANCA)")
        TipoConta tipo,

        @Schema(example = "1500.00")
        @NotNull(message = "O saldo inicial é obrigatório")
        @DecimalMin(value = "0.00", message = "O saldo inicial não pode ser negativo")
        @Digits(integer = 13, fraction = 2, message = "O saldo deve ter no máximo 2 casas decimais")
        BigDecimal saldoInicial,

        @Schema(example = "1", description = "Id da cliente dona da conta")
        Long clienteId
) {
}
