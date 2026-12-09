package br.com.bancoelas.dto;

import br.com.bancoelas.model.Cliente;

import java.time.LocalDate;
import java.time.Period;

/** Cliente sem expor o CPF inteiro. */
public record ClienteResponse(
        Long id,
        String nome,
        String cpf,
        Integer idade,
        String email,
        String telefone
) {

    public static ClienteResponse de(Cliente c) {
        return new ClienteResponse(
                c.getId(),
                c.getNome(),
                mascarar(c.getCpf()),
                c.getDataNascimento() == null ? null
                        : Period.between(c.getDataNascimento(), LocalDate.now()).getYears(),
                c.getEmail(),
                c.getTelefone());
    }

    /** 12345678900 -> 123.***.***-00 */
    static String mascarar(String cpf) {
        if (cpf == null || cpf.length() != 11) {
            return cpf;
        }
        return cpf.substring(0, 3) + ".***.***-" + cpf.substring(9);
    }
}
