package br.com.bancoelas.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Swagger em http://localhost:8080/swagger-ui.html
 * Botão "Authorize": faça login em /api/auth/login e cole só o token.
 */
@Configuration
public class OpenApiConfig {

    private static final String ESQUEMA = "bearerAuth";

    @Bean
    public OpenAPI apiBancoElas() {
        return new OpenAPI()
                .info(new Info()
                        .title("Banco Elas: Sistema Bancário Antifraude")
                        .version("1.0.0")
                        .description("Banco digital que protege a cliente contra golpes: contas, transações, "
                                + "detecção de fraude por Machine Learning e a assistente virtual Elô.\n\n"
                                + "Usuárias de teste: maria@bancoelas.com / cliente123 (CLIENTE), "
                                + "analista@bancoelas.com / analista123 (ANALISTA), admin@bancoelas.com / admin123 (ADMIN)."))
                .components(new Components().addSecuritySchemes(ESQUEMA, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(ESQUEMA));
    }
}
