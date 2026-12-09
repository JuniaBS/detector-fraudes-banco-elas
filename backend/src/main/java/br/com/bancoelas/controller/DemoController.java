package br.com.bancoelas.controller;

import br.com.bancoelas.dto.TransacaoResponse;
import br.com.bancoelas.model.StatusTransacao;
import br.com.bancoelas.model.Transacao;
import br.com.bancoelas.service.DemoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/demo")
@Tag(name = "Demonstração", description = "Atalhos para a apresentação")
public class DemoController {

    private final DemoService demoService;

    public DemoController(DemoService demoService) {
        this.demoService = demoService;
    }

    @PostMapping("/simular-golpe")
    @Operation(summary = "Simula o golpe típico: Pix às 2h15 para uma conta recém-criada, com 90% do saldo",
            description = "Sem contaOrigemId usa a conta 10001-1 dos dados iniciais.")
    public ResponseEntity<TransacaoResponse> simularGolpe(@RequestParam(required = false) Long contaOrigemId) {
        Transacao transacao = demoService.simularGolpe(contaOrigemId);
        HttpStatus status = transacao.getStatus() == StatusTransacao.EM_ANALISE ? HttpStatus.ACCEPTED : HttpStatus.CREATED;
        return ResponseEntity.status(status).body(TransacaoResponse.de(transacao));
    }
}
