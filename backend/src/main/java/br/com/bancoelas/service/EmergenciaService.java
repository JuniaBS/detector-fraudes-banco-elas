
package br.com.bancoelas.service;

import br.com.bancoelas.exception.RegraNegocioException;
import br.com.bancoelas.model.PerfilUsuario;
import br.com.bancoelas.model.StatusConta;
import br.com.bancoelas.repository.ContaRepository;
import br.com.bancoelas.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EmergenciaService {

    private final UsuarioRepository usuarioRepository;
    private final ContaRepository contaRepository;

    public EmergenciaService(
            UsuarioRepository usuarioRepository,
            ContaRepository contaRepository) {
        this.usuarioRepository = usuarioRepository;
        this.contaRepository = contaRepository;
    }

    @Transactional
    public int bloquearContas(String email) {

        var usuario = usuarioRepository.findByEmail(email)
                .orElseThrow(() ->
                        new RegraNegocioException("Usuário não encontrado."));

        if (usuario.getPerfil() != PerfilUsuario.CLIENTE) {
            throw new RegraNegocioException(
                    "Somente clientes podem solicitar bloqueio emergencial.");
        }

        if (usuario.getCliente() == null) {
            throw new RegraNegocioException(
                    "Usuário não possui cliente vinculado.");
        }

        var contas = contaRepository.findByClienteId(
                usuario.getCliente().getId());

        if (contas.isEmpty()) {
            throw new RegraNegocioException(
                    "Nenhuma conta vinculada ao cliente foi encontrada.");
        }

        int quantidade = 0;

        for (var conta : contas) {
            if (conta.getStatus() != StatusConta.ENCERRADA
                    && conta.getStatus() != StatusConta.BLOQUEADA) {
                conta.setStatus(StatusConta.BLOQUEADA);
                quantidade++;
            }
        }

        return quantidade;
    }
}
