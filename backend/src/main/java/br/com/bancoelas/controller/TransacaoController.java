package br.com.bancoelas.controller;

import br.com.bancoelas.dto.TransacaoRequest;
import br.com.bancoelas.dto.TransacaoResponse;
import br.com.bancoelas.model.StatusTransacao;
import br.com.bancoelas.model.Transacao;
import br.com.bancoelas.service.AcessoService;
import br.com.bancoelas.service.ContaService;
import br.com.bancoelas.service.ContextoAcesso;
import br.com.bancoelas.service.TransacaoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/transacoes")
@Tag(name = "Transações", description = "Depósitos, saques, Pix e TED com análise antifraude")
public class TransacaoController {

    private final TransacaoService service;
    private final ContaService contaService;
    private final AcessoService acessoService;

    public TransacaoController(TransacaoService service, ContaService contaService, AcessoService acessoService) {
        this.service = service;
        this.contaService = contaService;
        this.acessoService = acessoService;
    }

    @PostMapping
    @Operation(summary = "Realizar depósito, saque ou transferência",
            description = "Devolve 201 se APROVADA e 202 se ficou EM_ANALISE (com a lista de motivos).")
    public ResponseEntity<TransacaoResponse> realizar(@RequestBody @Valid TransacaoRequest request) {
        ContextoAcesso acesso = acessoService.contextoAtual();
        Long contaResponsavel = service.contaResponsavelId(request);
        if (contaResponsavel != null) {
            acesso.verificarConta(contaService.buscarEntidade(contaResponsavel));
        }

        Transacao transacao = service.realizar(request);
        HttpStatus status = transacao.getStatus() == StatusTransacao.EM_ANALISE ? HttpStatus.ACCEPTED : HttpStatus.CREATED;
        return ResponseEntity.status(status).body(TransacaoResponse.de(transacao));
    }

    @GetMapping
    @Operation(summary = "Listar transações (cliente vê só as suas). Filtro opcional: ?status=EM_ANALISE")
    public List<TransacaoResponse> listar(@RequestParam(required = false) StatusTransacao status) {
        ContextoAcesso acesso = acessoService.contextoAtual();
        List<Transacao> transacoes = acesso.isCliente()
                ? service.listarDoCliente(acesso.clienteId(), status)
                : service.listar(status);
        return transacoes.stream().map(TransacaoResponse::de).toList();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detalhe de uma transação, com os motivos da retenção")
    public TransacaoResponse buscar(@PathVariable Long id) {
        Transacao transacao = service.buscar(id);
        acessoService.contextoAtual().verificarTransacao(transacao);
        return TransacaoResponse.de(transacao);
    }
}
