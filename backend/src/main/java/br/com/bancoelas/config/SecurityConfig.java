
package br.com.bancoelas.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {

        http
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session ->
                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )
            .addFilterBefore(
                jwtAuthenticationFilter,
                UsernamePasswordAuthenticationFilter.class
            )
            .authorizeHttpRequests(auth -> auth

                // Rotas públicas
                .requestMatchers(
                    "/api/auth/**",
                    "/swagger-ui/**",
                    "/swagger-ui.html",
                    "/v3/api-docs/**",
                    "/h2-console/**"
                ).permitAll()

                // Cadastro inicial de clientes
                .requestMatchers(HttpMethod.POST, "/api/clientes")
                .permitAll()

                // Emergência: somente CLIENTE
                .requestMatchers("/api/emergencia/**")
                .hasRole("CLIENTE")

                // Alertas: ANALISTA e ADMIN
                .requestMatchers("/api/alertas/**")
                .hasAnyRole("ANALISTA", "ADMIN")

                // Listagem de contas: ANALISTA e ADMIN
                .requestMatchers(HttpMethod.GET, "/api/contas")
                .hasAnyRole("ANALISTA", "ADMIN")

                // Alteração de status: ANALISTA e ADMIN
                .requestMatchers(HttpMethod.PATCH, "/api/contas/**")
                .hasAnyRole("ANALISTA", "ADMIN")

                // Encerramento: somente ADMIN
                .requestMatchers(HttpMethod.DELETE, "/api/contas/**")
                .hasRole("ADMIN")

                .anyRequest().authenticated()
            );

        return http.build();
    }
}
