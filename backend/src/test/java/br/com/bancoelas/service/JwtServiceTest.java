package br.com.bancoelas.service;

import br.com.bancoelas.model.PerfilUsuario;
import br.com.bancoelas.model.Usuario;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String SEGREDO = "segredo-de-teste-com-mais-de-32-caracteres";

    private final JwtService jwt = new JwtService(SEGREDO, 120);
    private final Usuario analista = new Usuario("analista@bancoelas.com", "x", PerfilUsuario.ANALISTA, null);

    @Test
    @DisplayName("Gera token com email e perfil e consegue ler de volta")
    void geraELe() {
        String token = jwt.gerarToken(analista);

        assertThat(jwt.validarToken(token)).isTrue();
        assertThat(jwt.extrairEmail(token)).isEqualTo("analista@bancoelas.com");
        assertThat(jwt.extrairPerfil(token)).isEqualTo("ANALISTA");
    }

    @Test
    @DisplayName("Token assinado com outro segredo é inválido")
    void outroSegredo() {
        String token = new JwtService("outro-segredo-tambem-com-mais-de-32-caracteres", 120).gerarToken(analista);

        assertThat(jwt.validarToken(token)).isFalse();
    }

    @Test
    @DisplayName("Token expirado é inválido")
    void expirado() {
        String token = new JwtService(SEGREDO, -1).gerarToken(analista);

        assertThat(jwt.validarToken(token)).isFalse();
    }

    @Test
    @DisplayName("Aceita segredo em Base64")
    void base64() {
        String base64 = Base64.getEncoder().encodeToString(SEGREDO.getBytes());

        assertThat(new JwtService(base64, 120).gerarToken(analista)).isNotBlank();
    }

    @Test
    @DisplayName("Segredo curto ou vazio impede a aplicação de subir, com mensagem clara")
    void segredoCurto() {
        assertThatThrownBy(() -> new JwtService("curto", 120)).hasMessageContaining("32");
        assertThatThrownBy(() -> new JwtService("", 120)).hasMessageContaining("JWT_SECRET");
    }
}
