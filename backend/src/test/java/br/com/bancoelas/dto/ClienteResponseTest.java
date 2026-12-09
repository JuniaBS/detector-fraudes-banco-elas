package br.com.bancoelas.dto;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ClienteResponseTest {

    @Test
    void mascaraCpf() {
        assertThat(ClienteResponse.mascarar("12345678900")).isEqualTo("123.***.***-00");
    }
}
