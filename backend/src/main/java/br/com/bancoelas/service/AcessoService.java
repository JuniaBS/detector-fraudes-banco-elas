package br.com.bancoelas.service;

import br.com.bancoelas.model.PerfilUsuario;
import br.com.bancoelas.model.Usuario;
import br.com.bancoelas.repository.UsuarioRepository;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Descobre, a partir do token JWT, quem está chamando a API. */
@Service
public class AcessoService {

    private final UsuarioRepository usuarioRepository;

    public AcessoService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional(readOnly = true)
    public ContextoAcesso contextoAtual() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            throw new InsufficientAuthenticationException("Faça login para continuar.");
        }

        PerfilUsuario perfil = auth.getAuthorities().stream()
                .map(a -> a.getAuthority().replace("ROLE_", ""))
                .filter(nome -> nome.equals("CLIENTE") || nome.equals("ANALISTA") || nome.equals("ADMIN"))
                .map(PerfilUsuario::valueOf)
                .findFirst()
                .orElseThrow(() -> new InsufficientAuthenticationException("Perfil de acesso inválido."));

        Long clienteId = null;
        if (perfil == PerfilUsuario.CLIENTE) {
            clienteId = usuarioRepository.findByEmail(auth.getName())
                    .map(Usuario::getCliente)
                    .map(cliente -> cliente.getId())
                    .orElse(null);
        }
        return new ContextoAcesso(auth.getName(), perfil, clienteId);
    }
}
