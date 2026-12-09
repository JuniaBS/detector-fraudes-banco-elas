package br.com.bancoelas.controller;

import br.com.bancoelas.dto.AlertaFraudeResponse;
import br.com.bancoelas.model.StatusAlerta;
import br.com.bancoelas.service.AlertaFraudeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/alertas")
@Tag(name = "Alertas de fraude", description = "Painel do analista (ANALISTA/ADMIN)")
public class AlertaFraudeController {

    private final AlertaFraudeService service;

    public AlertaFraudeController(AlertaFraudeService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Listar alertas. Filtro opcional: ?status=PENDENTE")
    public List<AlertaFraudeResponse> listar(@RequestParam(required = false) StatusAlerta status) {
        return service.listar(status).stream().map(AlertaFraudeResponse::de).toList();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detalhe de um alerta")
    public AlertaFraudeResponse buscar(@PathVariable Long id) {
        return AlertaFraudeResponse.de(service.buscar(id));
    }

    @PostMapping("/{id}/confirmar")
    @Operation(summary = "É fraude: a transação vira BLOQUEADA")
    public AlertaFraudeResponse confirmar(@PathVariable Long id) {
        return AlertaFraudeResponse.de(service.confirmarFraude(id));
    }

    @PostMapping("/{id}/liberar")
    @Operation(summary = "Não é fraude: a transação vira APROVADA e movimenta o saldo")
    public AlertaFraudeResponse liberar(@PathVariable Long id) {
        return AlertaFraudeResponse.de(service.liberarTransacao(id));
    }
}
