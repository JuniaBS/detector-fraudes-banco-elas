
package br.com.bancoelas.controller;

import br.com.bancoelas.service.EmergenciaService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/emergencia")
public class EmergenciaController {

    private final EmergenciaService emergenciaService;

    public EmergenciaController(EmergenciaService emergenciaService) {
        this.emergenciaService = emergenciaService;
    }

    @PostMapping("/bloquear-conta")
    public ResponseEntity<String> bloquearConta(Authentication authentication) {

        int quantidade = emergenciaService.bloquearContas(
                authentication.getName());

        return ResponseEntity.ok(
                "Bloqueio emergencial realizado. Contas bloqueadas: "
                        + quantidade);
    }
}
