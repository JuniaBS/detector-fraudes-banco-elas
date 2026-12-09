package br.com.bancoelas.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public record LoginRequest(

        @Schema(example = "analista@bancoelas.com")
        @JsonAlias("login")
        @NotBlank(message = "O email é obrigatório")
        String email,

        @Schema(example = "analista123")
        @NotBlank(message = "A senha é obrigatória")
        String senha
) {
}
