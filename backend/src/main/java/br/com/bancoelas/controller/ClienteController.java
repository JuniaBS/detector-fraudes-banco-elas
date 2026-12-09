package br.com.bancoelas.controller;

import br.com.bancoelas.dto.ClienteRequestDTO;
import br.com.bancoelas.dto.ClienteResponse;
import br.com.bancoelas.dto.ContaResponse;
import br.com.bancoelas.service.ClienteService;
import br.com.bancoelas.service.ContaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/clientes")
@Tag(name = "Clientes", description = "Cadastro das clientes do Banco Elas")
public class ClienteController {

    private final ClienteService service;
    private final ContaService contaService;

    public ClienteController(ClienteService service, ContaService contaService) {
        this.service = service;
        this.contaService = contaService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Cadastrar cliente (CPF único, 18 anos ou mais)")
    public ClienteResponse criar(@Valid @RequestBody ClienteRequestDTO dto) {
        return ClienteResponse.de(service.criar(dto));
    }

    @GetMapping
    @Operation(summary = "Listar clientes (ANALISTA/ADMIN)")
    public List<ClienteResponse> listar() {
        return service.listar().stream().map(ClienteResponse::de).toList();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Buscar cliente (ANALISTA/ADMIN)")
    public ClienteResponse buscar(@PathVariable Long id) {
        return ClienteResponse.de(service.buscarPorId(id));
    }

    @GetMapping("/{id}/contas")
    @Operation(summary = "Contas da cliente (ANALISTA/ADMIN)")
    public List<ContaResponse> contas(@PathVariable Long id) {
        service.buscarPorId(id);
        return contaService.listarDoCliente(id);
    }
}
