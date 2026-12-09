package br.com.bancoelas.dto;

public record LoginResponse(
        String token,
        String tipo,
        String perfil,
        String nome,
        String email
) {
}
