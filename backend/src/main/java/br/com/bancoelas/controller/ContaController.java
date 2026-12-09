package br.com.bancoelas.controller;

import br.com.bancoelas.dto.ContaRequest;
import br.com.bancoelas.dto.ContaResponse;
import br.com.bancoelas.dto.EmergenciaResponse;
import br.com.bancoelas.dto.LimiteNoturnoRequest;
import br.com.bancoelas.dto.StatusContaRequest;
import br.com.bancoelas.dto.TransacaoResponse;
import br.com.bancoelas.model.Conta;
import br.com.bancoelas.service.AcessoService;
import br.com.bancoelas.service.ContaService;
import br.com.bancoelas.service.ContextoAcesso;
import br.com.bancoelas.service.EmergenciaService;
import br.com.bancoelas.service.TransacaoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * MOLDE de controller: só recebe, valida (@Valid) e repassa para o service.
 * Nada de regra de negócio aqui (a checagem "é a conta dela?" fica no ContextoAcesso).
 */
@RestController
@RequestMapping("/api/contas")
@Tag(name = "Contas", description = "Cadastro e situação das contas do Banco Elas")
public class ContaController {

    private final ContaService contaService;
    private final TransacaoService transacaoService;
    private final EmergenciaService emergenciaService;
    private final AcessoService acessoService;

    public ContaController(ContaService contaService, TransacaoService transacaoService,
                           EmergenciaService emergenciaService, AcessoService acessoService) {
        this.contaService = contaService;
        this.transacaoService = transacaoService;
        this.emergenciaService = emergenciaService;
        this.acessoService = acessoService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Abrir uma nova conta (ADMIN)")
    public ContaResponse criar(@RequestBody @Valid ContaRequest request) {
        return contaService.criar(request);
    }

    @GetMapping
    @Operation(summary = "Listar contas (cliente vê só as suas)")
    public List<ContaResponse> listar() {
        ContextoAcesso acesso = acessoService.contextoAtual();
        return acesso.isCliente() ? contaService.listarDoCliente(acesso.clienteId()) : contaService.listar();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Buscar conta pelo id")
    public ContaResponse buscarPorId(@PathVariable Long id) {
        return ContaResponse.de(contaPermitida(id));
    }

    @GetMapping("/numero/{numero}")
    @Operation(summary = "Buscar conta pelo número")
    public ContaResponse buscarPorNumero(@PathVariable String numero) {
        Conta conta = contaService.buscarEntidadePorNumero(numero);
        acessoService.contextoAtual().verificarConta(conta);
        return ContaResponse.de(conta);
    }

    @GetMapping("/{id}/transacoes")
    @Operation(summary = "Extrato da conta (mais recentes primeiro)")
    public List<TransacaoResponse> extrato(@PathVariable Long id) {
        contaPermitida(id);
        return transacaoService.extrato(id).stream().map(TransacaoResponse::de).toList();
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Bloquear ou desbloquear uma conta (ANALISTA/ADMIN)")
    public ContaResponse alterarStatus(@PathVariable Long id, @RequestBody @Valid StatusContaRequest request) {
        return contaService.alterarStatus(id, request.status());
    }

    @PatchMapping("/{id}/limite-noturno")
    @Operation(summary = "Modo Madrugada Protegida: ajustar o limite de Pix entre 0h e 4h")
    public ContaResponse alterarLimiteNoturno(@PathVariable Long id, @RequestBody @Valid LimiteNoturnoRequest request) {
        contaPermitida(id);
        return contaService.alterarLimiteNoturno(id, request.limitePixNoturno());
    }

    @PostMapping("/{id}/emergencia")
    @Operation(summary = "Estou sofrendo um golpe: bloqueia a conta e as transações em análise")
    public EmergenciaResponse emergencia(@PathVariable Long id) {
        contaPermitida(id);
        return emergenciaService.acionar(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Encerrar uma conta (só com saldo zerado, ADMIN)")
    public void encerrar(@PathVariable Long id) {
        contaService.encerrar(id);
    }

    private Conta contaPermitida(Long id) {
        Conta conta = contaService.buscarEntidade(id);
        acessoService.contextoAtual().verificarConta(conta);
        return conta;
    }
}
