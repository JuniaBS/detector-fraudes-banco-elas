package br.com.bancoelas.dto;

import br.com.bancoelas.model.Cliente;

/** Dona da conta, resumida para a ContaResponse. */
public record ClienteResumo(Long id, String nome) {

    public static ClienteResumo de(Cliente cliente) {
        return cliente == null ? null : new ClienteResumo(cliente.getId(), cliente.getNome());
    }
}
