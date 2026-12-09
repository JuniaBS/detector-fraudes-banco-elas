package br.com.bancoelas.dto;

import br.com.bancoelas.model.Categoria;
import br.com.bancoelas.model.Modalidade;
import br.com.bancoelas.model.TipoTransacao;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Pedido de transação (POST /api/transacoes).
 * DEPOSITO usa só contaDestinoId · SAQUE usa só contaOrigemId · TRANSFERENCIA usa as duas.
 * Na transferência, o destino pode vir pelo número (contaDestinoNumero), como o front faz no Pix:
 * a cliente não enxerga as contas das outras pessoas, então não sabe o id delas.
 */
public record TransacaoRequest(

        @Schema(example = "1")
        Long contaOrigemId,

        @Schema(example = "2")
        Long contaDestinoId,

        @Schema(example = "TRANSFERENCIA")
        @NotNull(message = "O tipo é obrigatório (DEPOSITO, SAQUE ou TRANSFERENCIA)")
        TipoTransacao tipo,

        @Schema(example = "PIX", description = "PIX ou TED nas transferências (padrão PIX)")
        Modalidade modalidade,

        @Schema(example = "OUTROS", description = "Padrão OUTROS")
        Categoria categoria,

        /* Regra 4: valor maior que zero (400). */
        @Schema(example = "150.00")
        @NotNull(message = "O valor é obrigatório")
        @Positive(message = "O valor da transação deve ser maior que zero")
        @Digits(integer = 13, fraction = 2, message = "O valor deve ter no máximo 2 casas decimais")
        BigDecimal valor,

        @Schema(example = "Presente de aniversário")
        @Size(max = 255, message = "A descrição deve ter no máximo 255 caracteres")
        String descricao,

        @Schema(example = "10002-2", description = "Alternativa ao contaDestinoId: número da conta de destino")
        @Size(max = 20, message = "O número da conta deve ter no máximo 20 caracteres")
        String contaDestinoNumero
) {

    public TransacaoRequest(Long contaOrigemId, Long contaDestinoId, TipoTransacao tipo, Modalidade modalidade,
                            Categoria categoria, BigDecimal valor, String descricao) {
        this(contaOrigemId, contaDestinoId, tipo, modalidade, categoria, valor, descricao, null);
    }
}
