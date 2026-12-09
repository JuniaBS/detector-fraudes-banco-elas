package br.com.bancoelas.controller;

import br.com.bancoelas.dto.EmergenciaResponse;
import br.com.bancoelas.service.EmergenciaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Atalho do botão de emergência: bloqueia TODAS as contas da cliente logada. */
@RestController
@RequestMapping("/api/emergencia")
@Tag(name = "Emergência", description = "Estou sofrendo um golpe")
public class EmergenciaController {

    private final EmergenciaService emergenciaService;

    public EmergenciaController(EmergenciaService emergenciaService) {
        this.emergenciaService = emergenciaService;
    }

    @PostMapping("/bloquear-conta")
    @Operation(summary = "Bloqueia todas as contas da cliente logada (CLIENTE)")
    public List<EmergenciaResponse> bloquearConta(Authentication authentication) {
        return emergenciaService.acionarTodasDoUsuario(authentication.getName());
    }
}
