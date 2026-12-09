
package br.com.bancoelas.service;

import br.com.bancoelas.dto.CadastroUsuarioRequest;
import br.com.bancoelas.model.Cliente;
import br.com.bancoelas.model.PerfilUsuario;
import br.com.bancoelas.model.Usuario;
import br.com.bancoelas.repository.ClienteRepository;
import br.com.bancoelas.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class CadastroUsuarioService {

    private final ClienteRepository clienteRepository;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public CadastroUsuarioService(
            ClienteRepository clienteRepository,
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder) {
        this.clienteRepository = clienteRepository;
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public Usuario cadastrar(CadastroUsuarioRequest request) {

        Cliente cliente = clienteRepository.findByCpf(request.cpf())
                .orElseThrow(() ->
                        new RuntimeException("Cliente não encontrado."));

        if (usuarioRepository.existsByEmail(request.email())) {
            throw new RuntimeException("Este email já possui acesso.");
        }

        if (usuarioRepository.findAll().stream()
                .anyMatch(u -> u.getCliente() != null
                        && u.getCliente().getId().equals(cliente.getId()))) {
            throw new RuntimeException("Cliente já possui usuário.");
        }

        Usuario usuario = new Usuario(
                request.email(),
                passwordEncoder.encode(request.senha()),
                PerfilUsuario.CLIENTE,
                cliente
        );

        return usuarioRepository.save(usuario);
    }
}
