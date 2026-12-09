package br.com.bancoelas.dto;

public record LoginResponse(
    String email,
    String perfil,
    String token
) {
}