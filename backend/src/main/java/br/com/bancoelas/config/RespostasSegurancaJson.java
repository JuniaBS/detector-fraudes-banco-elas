package br.com.bancoelas.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerExceptionResolver;

/**
 * Os erros 401/403 do Spring Security acontecem antes do controller, então o
 * GlobalExceptionHandler não os veria. Aqui repassamos para ele, para que saiam
 * no mesmo formato ErroResponse de todas as outras rotas.
 */
@Component
public class RespostasSegurancaJson implements AuthenticationEntryPoint, AccessDeniedHandler {

    static final String SEM_LOGIN = "Faça login para continuar: envie o token no cabeçalho Authorization: Bearer <token>.";

    private final HandlerExceptionResolver resolver;

    public RespostasSegurancaJson(@Qualifier("handlerExceptionResolver") HandlerExceptionResolver resolver) {
        this.resolver = resolver;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException ex) {
        Object erroDoToken = request.getAttribute(JwtAuthenticationFilter.ATRIBUTO_ERRO);
        String mensagem = erroDoToken != null ? erroDoToken.toString() : SEM_LOGIN;
        resolver.resolveException(request, response, null, new InsufficientAuthenticationException(mensagem, ex));
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException ex) {
        resolver.resolveException(request, response, null, ex);
    }
}
