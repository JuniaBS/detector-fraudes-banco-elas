package br.com.bancoelas.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

/**
 * Relógio da aplicação no fuso do Brasil: a Madrugada Protegida (0h às 4h)
 * precisa da hora de Brasília mesmo quando o servidor do deploy está em UTC.
 * Nos testes dá para trocar por um relógio fixo.
 */
@Configuration
public class RelogioConfig {

    @Bean
    public Clock relogio(@Value("${app.fuso-horario:America/Sao_Paulo}") String fuso) {
        return Clock.system(ZoneId.of(fuso));
    }
}
