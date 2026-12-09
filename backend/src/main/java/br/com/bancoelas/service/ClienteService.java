package br.com.bancoelas.service;

import br.com.bancoelas.dto.ClienteRequestDTO;
import br.com.bancoelas.exception.RecursoNaoEncontradoException;
import br.com.bancoelas.exception.RegraNegocioException;
import br.com.bancoelas.model.Cliente;
import br.com.bancoelas.repository.ClienteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.Period;
import java.util.List;

@Service
public class ClienteService {

    static final int IDADE_MINIMA = 18;

    private final ClienteRepository repo;
    private final Clock relogio;

    public ClienteService(ClienteRepository repo, Clock relogio) {
        this.repo = repo;
        this.relogio = relogio;
    }

    @Transactional
    public Cliente criar(ClienteRequestDTO dto) {
        // Regra 8
        if (repo.existsByCpf(dto.cpf())) {
            throw new RegraNegocioException("Já existe uma cliente com este CPF.");
        }
        if (repo.existsByEmail(dto.email())) {
            throw new RegraNegocioException("Já existe uma cliente com este email.");
        }
        // Regra 9
        if (dto.dataNascimento() == null
                || Period.between(dto.dataNascimento(), LocalDate.now(relogio)).getYears() < IDADE_MINIMA) {
            throw new RegraNegocioException("A cliente precisa ter " + IDADE_MINIMA + " anos ou mais para abrir conta.");
        }

        Cliente c = new Cliente();
        c.setNome(dto.nome());
        c.setCpf(dto.cpf());
        c.setEmail(dto.email());
        c.setDataNascimento(dto.dataNascimento());
        c.setTelefone(dto.telefone());
        return repo.save(c);
    }

    @Transactional(readOnly = true)
    public List<Cliente> listar() {
        return repo.findAll();
    }

    @Transactional(readOnly = true)
    public Cliente buscarPorId(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Cliente " + id + " não encontrada."));
    }
}
