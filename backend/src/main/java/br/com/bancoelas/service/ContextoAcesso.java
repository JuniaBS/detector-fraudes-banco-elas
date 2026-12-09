package br.com.bancoelas.service;

import br.com.bancoelas.model.Conta;
import br.com.bancoelas.model.PerfilUsuario;
import br.com.bancoelas.model.Transacao;
import org.springframework.security.access.AccessDeniedException;

/**
 * Quem está usando a API agora. CLIENTE só enxerga e movimenta as próprias contas;
 * ANALISTA e ADMIN enxergam tudo (a tabela de perfis por rota fica no SecurityConfig).
 */
public record ContextoAcesso(String email, PerfilUsuario perfil, Long clienteId) {

    static final String SEM_PERMISSAO = "Você só pode acessar as suas próprias contas.";

    public boolean isCliente() {
        return perfil == PerfilUsuario.CLIENTE;
    }

    public boolean isAdmin() {
        return perfil == PerfilUsuario.ADMIN;
    }

    public boolean podeVerConta(Conta conta) {
        if (!isCliente()) {
            return true;
        }
        return conta != null && conta.getCliente() != null && clienteId != null
                && clienteId.equals(conta.getCliente().getId());
    }

    /** Lança 403 se a cliente tentar mexer numa conta que não é dela. */
    public void verificarConta(Conta conta) {
        if (!podeVerConta(conta)) {
            throw new AccessDeniedException(SEM_PERMISSAO);
        }
    }

    public void verificarTransacao(Transacao transacao) {
        if (!isCliente()) {
            return;
        }
        if (podeVerConta(transacao.getContaOrigem()) || podeVerConta(transacao.getContaDestino())) {
            return;
        }
        throw new AccessDeniedException(SEM_PERMISSAO);
    }
}
