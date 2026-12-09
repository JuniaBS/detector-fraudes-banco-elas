package br.com.bancoelas.controller;

import br.com.bancoelas.dto.ChatRequest;
import br.com.bancoelas.dto.ChatResponse;
import br.com.bancoelas.service.AcessoService;
import br.com.bancoelas.service.ChatService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoint do chat com a assistente virtual Elô.
 */
@RestController
@RequestMapping("/api/chat")
@Tag(name = "Assistente Elô", description = "Chat com a assistente de segurança do Banco Elas")
public class ChatController {

    private final ChatService chatService;
    private final AcessoService acessoService;

    public ChatController(ChatService chatService, AcessoService acessoService) {
        this.chatService = chatService;
        this.acessoService = acessoService;
    }

    @PostMapping
    @Operation(summary = "Enviar mensagem para a assistente Elô")
    public ChatResponse conversar(@RequestBody @Valid ChatRequest request) {
        return chatService.conversar(request, acessoService.contextoAtual());
    }
}
