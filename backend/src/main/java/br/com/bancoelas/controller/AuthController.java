package br.com.bancoelas.controller;

import br.com.bancoelas.dto.CadastroUsuarioRequest;
import br.com.bancoelas.dto.LoginRequest;
import br.com.bancoelas.dto.LoginResponse;
import br.com.bancoelas.service.AuthService;
import br.com.bancoelas.service.CadastroUsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Autenticação", description = "Login com JWT")
public class AuthController {

    private final AuthService authService;
    private final CadastroUsuarioService cadastroUsuarioService;

    public AuthController(AuthService authService, CadastroUsuarioService cadastroUsuarioService) {
        this.authService = authService;
        this.cadastroUsuarioService = cadastroUsuarioService;
    }

    @PostMapping("/login")
    @Operation(summary = "Login: devolve o token para usar em Authorization: Bearer <token>")
    public LoginResponse login(@RequestBody @Valid LoginRequest request) {
        return authService.autenticar(request.email(), request.senha());
    }

    @PostMapping("/cadastro")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Criar o acesso (perfil CLIENTE) de uma cliente já cadastrada")
    public void cadastrar(@Valid @RequestBody CadastroUsuarioRequest request) {
        cadastroUsuarioService.cadastrar(request);
    }
}
