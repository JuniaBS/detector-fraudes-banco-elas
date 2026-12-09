package br.com.bancoelas.dto;

public record LoginRequest(
    String email,
    String senha
) {
}