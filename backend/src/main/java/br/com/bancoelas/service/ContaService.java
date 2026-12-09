package br.com.bancoelas.service;

import br.com.bancoelas.dto.ContaRequest;
import br.com.bancoelas.dto.ContaResponse;
import br.com.bancoelas.exception.RecursoNaoEncontradoException;
import br.com.bancoelas.exception.RegraNegocioException;
import br.com.bancoelas.model.Cliente;
import br.com.bancoelas.model.Conta;
import br.com.bancoelas.model.StatusConta;
import br.com.bancoelas.repository.ClienteRepository;
import br.com.bancoelas.repository.ContaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class ContaService {

    private final ContaRepository contaRepository;
    private final ClienteRepository clienteRepository;

    public ContaService(ContaRepository contaRepository, ClienteRepository clienteRepository) {
        this.contaRepository = contaRepository;
        this.clienteRepository = clienteRepository;
    }

    @Transactional
    public ContaResponse criar(ContaRequest request) {
        if (contaRepository.existsByNumero(request.numero())) {
            throw new RegraNegocioException("Já existe uma conta com o número " + request.numero());
        }

        Cliente cliente = null;
        if (request.clienteId() != null) {
            cliente = clienteRepository.findById(request.clienteId())
                    .orElseThrow(() -> new RecursoNaoEncontradoException(
                            "Cliente " + request.clienteId() + " não encontrada"));
        }

        Conta conta = new Conta(request.numero(), request.tipo(), request.saldoInicial(), cliente);
        return ContaResponse.de(contaRepository.save(conta));
    }

    @Transactional(readOnly = true)
    public List<ContaResponse> listar() {
        return contaRepository.findAll().stream().map(ContaResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public List<ContaResponse> listarDoCliente(Long clienteId) {
        if (clienteId == null) {
            return List.of();
        }
        return contaRepository.findByClienteId(clienteId).stream().map(ContaResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public ContaResponse buscarPorId(Long id) {
        return ContaResponse.de(buscarEntidade(id));
    }

    @Transactional(readOnly = true)
    public ContaResponse buscarPorNumero(String numero) {
        return ContaResponse.de(buscarEntidadePorNumero(numero));
    }

    @Transactional(readOnly = true)
    public Conta buscarEntidadePorNumero(String numero) {
        return contaRepository.findByNumero(numero)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Conta " + numero + " não encontrada"));
    }

    @Transactional
    public ContaResponse alterarStatus(Long id, StatusConta novoStatus) {
        Conta conta = buscarEntidade(id);

        if (conta.getStatus() == StatusConta.ENCERRADA) {
            throw new RegraNegocioException("Conta encerrada não pode ser reativada nem bloqueada");
        }
        if (novoStatus == StatusConta.ENCERRADA) {
            throw new RegraNegocioException("Para encerrar a conta use DELETE /api/contas/{id}");
        }

        conta.setStatus(novoStatus);
        contaRepository.save(conta);
        return ContaResponse.de(conta);
    }

    /** Modo Madrugada Protegida: a cliente ajusta o limite de Pix entre 0h e 4h. */
    @Transactional
    public ContaResponse alterarLimiteNoturno(Long id, BigDecimal novoLimite) {
        Conta conta = buscarEntidade(id);
        if (conta.getStatus() == StatusConta.ENCERRADA) {
            throw new RegraNegocioException("Conta encerrada não pode ter o limite alterado");
        }
        if (novoLimite == null || novoLimite.signum() < 0) {
            throw new RegraNegocioException("O limite noturno não pode ser negativo");
        }
        conta.setLimitePixNoturno(novoLimite);
        contaRepository.save(conta);
        return ContaResponse.de(conta);
    }

    @Transactional
    public void encerrar(Long id) {
        Conta conta = buscarEntidade(id);

        if (conta.getSaldo().compareTo(BigDecimal.ZERO) != 0) {
            throw new RegraNegocioException(
                    "A conta só pode ser encerrada com saldo zerado. Saldo atual: R$ " + conta.getSaldo());
        }

        conta.setStatus(StatusConta.ENCERRADA);
        contaRepository.save(conta);
    }

    @Transactional(readOnly = true)
    public Conta buscarEntidade(Long id) {
        return contaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Conta " + id + " não encontrada"));
    }
}
