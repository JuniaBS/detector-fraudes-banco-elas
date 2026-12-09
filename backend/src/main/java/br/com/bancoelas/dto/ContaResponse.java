package br.com.bancoelas.dto;

import br.com.bancoelas.model.Conta;
import br.com.bancoelas.model.StatusConta;
import br.com.bancoelas.model.TipoConta;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * MOLDE de DTO de saída: é o que a API DEVOLVE.
 * Nunca devolva a entidade direto no controller, sempre converta para um Response.
 */
public record ContaResponse(
        Long id,
        String numero,
        TipoConta tipo,
        BigDecimal saldo,
        StatusConta status,
        LocalDateTime dataCriacao,
        ClienteResumo cliente,
        BigDecimal limitePixNoturno
) {

    public static ContaResponse de(Conta conta) {
        return new ContaResponse(
                conta.getId(),
                conta.getNumero(),
                conta.getTipo(),
                conta.getSaldo(),
                conta.getStatus(),
                conta.getDataCriacao(),
                ClienteResumo.de(conta.getCliente()),
                conta.getLimitePixNoturno()
        );
    }
}
