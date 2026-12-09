package br.com.bancoelas.service;

import br.com.bancoelas.dto.LoginResponse;
import br.com.bancoelas.model.Usuario;
import br.com.bancoelas.repository.UsuarioRepository;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    static final String CREDENCIAIS_INVALIDAS = "E-mail ou senha inválidos.";

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    /** Credenciais erradas devolvem 401 (BadCredentialsException), nunca 500. */
    @Transactional(readOnly = true)
    public LoginResponse autenticar(String email, String senha) {
        Usuario usuario = usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new BadCredentialsException(CREDENCIAIS_INVALIDAS));

        if (!passwordEncoder.matches(senha, usuario.getSenha())) {
            throw new BadCredentialsException(CREDENCIAIS_INVALIDAS);
        }

        return new LoginResponse(
                jwtService.gerarToken(usuario),
                "Bearer",
                usuario.getPerfil().name(),
                usuario.getNome(),
                usuario.getEmail());
    }
}
