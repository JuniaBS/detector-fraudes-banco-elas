
package br.com.bancoelas.controller;

import br.com.bancoelas.dto.LoginRequest;
import br.com.bancoelas.dto.LoginResponse;
import br.com.bancoelas.dto.CadastroUsuarioRequest;
import br.com.bancoelas.service.AuthService;
import br.com.bancoelas.service.CadastroUsuarioService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final CadastroUsuarioService cadastroUsuarioService;

    public AuthController(
            AuthService authService,
            CadastroUsuarioService cadastroUsuarioService) {
        this.authService = authService;
        this.cadastroUsuarioService = cadastroUsuarioService;
    }

    @PostMapping("/login")
    public LoginResponse login(@RequestBody LoginRequest request) {
        return authService.autenticar(
                request.email(),
                request.senha()
        );
    }

    @PostMapping("/cadastro")
    public ResponseEntity<Void> cadastrar(
            @Valid @RequestBody CadastroUsuarioRequest request) {

        cadastroUsuarioService.cadastrar(request);

        return ResponseEntity.status(HttpStatus.CREATED).build();
    }
}
