package br.com.bancoelas.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Quem pode o quê (tabela do CONTRATO-API.md). A regra "cliente só mexe na própria
 * conta" fica no ContextoAcesso, porque depende do id da conta.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private static final String CLIENTE = "CLIENTE";
    private static final String ANALISTA = "ANALISTA";
    private static final String ADMIN = "ADMIN";

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final RespostasSegurancaJson respostasJson;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter, RespostasSegurancaJson respostasJson) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.respostasJson = respostasJson;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin())) // console do H2
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(erros -> erros
                        .authenticationEntryPoint(respostasJson)   // 401 no formato ErroResponse
                        .accessDeniedHandler(respostasJson))       // 403 no formato ErroResponse
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                .authorizeHttpRequests(auth -> auth

                        // Livres
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/api/auth/**", "/api/demo/**", "/error",
                                "/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**", "/h2-console/**")
                        .permitAll()

                        // Clientes: cadastro aberto (depois a cliente cria o acesso em /api/auth/cadastro)
                        .requestMatchers(HttpMethod.POST, "/api/clientes").permitAll()
                        .requestMatchers("/api/clientes/**").hasAnyRole(ANALISTA, ADMIN)

                        // Alertas: painel do analista
                        .requestMatchers("/api/alertas/**").hasAnyRole(ANALISTA, ADMIN)

                        // Botão de emergência e Madrugada Protegida: a própria cliente (ou ADMIN)
                        .requestMatchers("/api/emergencia/**").hasRole(CLIENTE)
                        .requestMatchers(HttpMethod.POST, "/api/contas/*/emergencia").hasAnyRole(CLIENTE, ADMIN)
                        .requestMatchers(HttpMethod.PATCH, "/api/contas/*/limite-noturno").hasAnyRole(CLIENTE, ADMIN)

                        // Contas: abrir e encerrar só ADMIN; bloquear/desbloquear ANALISTA e ADMIN
                        .requestMatchers(HttpMethod.POST, "/api/contas").hasRole(ADMIN)
                        .requestMatchers(HttpMethod.DELETE, "/api/contas/**").hasRole(ADMIN)
                        .requestMatchers(HttpMethod.PATCH, "/api/contas/*/status").hasAnyRole(ANALISTA, ADMIN)
                        .requestMatchers(HttpMethod.GET, "/api/contas/**").authenticated()

                        // Transações: cliente e ADMIN movimentam; consultas para todas as logadas
                        .requestMatchers(HttpMethod.POST, "/api/transacoes").hasAnyRole(CLIENTE, ADMIN)
                        .requestMatchers(HttpMethod.GET, "/api/transacoes/**").authenticated()

                        // Chat com a Elô: qualquer perfil logado
                        .requestMatchers("/api/chat/**").authenticated()

                        .anyRequest().authenticated()
                );

        return http.build();
    }
}
