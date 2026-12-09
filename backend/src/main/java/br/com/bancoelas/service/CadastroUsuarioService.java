package br.com.bancoelas.service;

import br.com.bancoelas.dto.CadastroUsuarioRequest;
import br.com.bancoelas.exception.RecursoNaoEncontradoException;
import br.com.bancoelas.exception.RegraNegocioException;
import br.com.bancoelas.model.Cliente;
import br.com.bancoelas.model.PerfilUsuario;
import br.com.bancoelas.model.Usuario;
import br.com.bancoelas.repository.ClienteRepository;
import br.com.bancoelas.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Cria o acesso (perfil CLIENTE) de uma cliente que já foi cadastrada. */
@Service
public class CadastroUsuarioService {

    private final ClienteRepository clienteRepository;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public CadastroUsuarioService(ClienteRepository clienteRepository,
                                  UsuarioRepository usuarioRepository,
                                  PasswordEncoder passwordEncoder) {
        this.clienteRepository = clienteRepository;
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public Usuario cadastrar(CadastroUsuarioRequest request) {
        Cliente cliente = clienteRepository.findByCpf(request.cpf())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Nenhuma cliente cadastrada com este CPF."));

        if (usuarioRepository.existsByEmail(request.email())) {
            throw new RegraNegocioException("Este email já possui acesso.");
        }
        if (usuarioRepository.existsByClienteId(cliente.getId())) {
            throw new RegraNegocioException("Esta cliente já possui acesso.");
        }

        Usuario usuario = new Usuario(request.email(), passwordEncoder.encode(request.senha()),
                PerfilUsuario.CLIENTE, cliente);
        return usuarioRepository.save(usuario);
    }
}
