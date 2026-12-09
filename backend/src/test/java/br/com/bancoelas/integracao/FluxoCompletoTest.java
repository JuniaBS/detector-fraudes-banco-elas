package br.com.bancoelas.integracao;

import br.com.bancoelas.dto.ResultadoAnalise;
import br.com.bancoelas.model.Cliente;
import br.com.bancoelas.model.Conta;
import br.com.bancoelas.model.PerfilUsuario;
import br.com.bancoelas.model.TipoConta;
import br.com.bancoelas.model.Usuario;
import br.com.bancoelas.repository.AlertaFraudeRepository;
import br.com.bancoelas.repository.ClienteRepository;
import br.com.bancoelas.repository.ContaRepository;
import br.com.bancoelas.repository.TransacaoRepository;
import br.com.bancoelas.repository.UsuarioRepository;
import br.com.bancoelas.service.AnaliseFraudeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * Teste de ponta a ponta com a aplicação rodando de verdade (HTTP + segurança + banco H2):
 * login → transação suspeita → alerta → analista libera. O modelo de ML é "mockado".
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class FluxoCompletoTest {

    @LocalServerPort private int porta;

    @Autowired private ClienteRepository clienteRepository;
    @Autowired private ContaRepository contaRepository;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private TransacaoRepository transacaoRepository;
    @Autowired private AlertaFraudeRepository alertaRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @MockitoBean private AnaliseFraudeService analiseFraudeService;

    private RestClient http;
    private Long contaMaria;
    private Long contaAna;

    @BeforeEach
    void preparar() {
        alertaRepository.deleteAll();
        transacaoRepository.deleteAll();
        usuarioRepository.deleteAll();
        contaRepository.deleteAll();
        clienteRepository.deleteAll();

        Cliente maria = new Cliente("Maria Souza", "12345678900", "maria@teste.com", null);
        maria.setDataNascimento(LocalDate.of(1958, 3, 10));
        maria = clienteRepository.save(maria);
        Cliente ana = new Cliente("Ana Lima", "98765432100", "ana@teste.com", null);
        ana.setDataNascimento(LocalDate.of(1990, 7, 22));
        ana = clienteRepository.save(ana);

        Conta cm = new Conta("10001-1", TipoConta.CORRENTE, new BigDecimal("5200.00"), maria);
        cm.setDataCriacao(LocalDateTime.now().minusYears(5));
        contaMaria = contaRepository.save(cm).getId();
        Conta ca = new Conta("10002-2", TipoConta.CORRENTE, new BigDecimal("100.00"), ana);
        ca.setDataCriacao(LocalDateTime.now().minusYears(2));
        contaAna = contaRepository.save(ca).getId();

        usuarioRepository.save(new Usuario("maria@teste.com", passwordEncoder.encode("cliente123"), PerfilUsuario.CLIENTE, maria));
        usuarioRepository.save(new Usuario("analista@teste.com", passwordEncoder.encode("analista123"), PerfilUsuario.ANALISTA, null));

        http = RestClient.builder().baseUrl("http://localhost:" + porta).build();
    }

    private String login(String email, String senha) {
        return (String) chamar("POST", "/api/auth/login", null, Map.of("email", email, "senha", senha))
                .getBody().get("token");
    }

    @SuppressWarnings("unchecked")
    private ResponseEntity<Map> chamar(String metodo, String rota, String token, Object corpo) {
        RestClient.RequestBodySpec req = http.method(org.springframework.http.HttpMethod.valueOf(metodo)).uri(rota)
                .contentType(MediaType.APPLICATION_JSON);
        if (token != null) {
            req.header("Authorization", "Bearer " + token);
        }
        if (corpo != null) {
            req.body(corpo);
        }
        return req.retrieve().onStatus(HttpStatusCode::isError, (r, s) -> { }).toEntity(Map.class);
    }

    @SuppressWarnings("unchecked")
    private ResponseEntity<List> listar(String rota, String token) {
        return http.get().uri(rota).header("Authorization", "Bearer " + token)
                .retrieve().onStatus(HttpStatusCode::isError, (r, s) -> { }).toEntity(List.class);
    }

    @Test
    @DisplayName("Login → Pix suspeito (202, motivos) → alerta pendente → analista libera → saldo movimentado")
    void fluxoTransacaoSuspeita() {
        when(analiseFraudeService.analisar(any())).thenReturn(new ResultadoAnalise(true, 0.87, 0.3,
                List.of("Primeira transferência para este destino", "Valor alto em relação ao saldo")));

        String tokenMaria = login("maria@teste.com", "cliente123");
        ResponseEntity<Map> transacao = chamar("POST", "/api/transacoes", tokenMaria, Map.of(
                "contaOrigemId", contaMaria, "contaDestinoId", contaAna, "tipo", "TRANSFERENCIA",
                "modalidade", "TED", "valor", 4800.00));

        assertThat(transacao.getStatusCode().value()).isEqualTo(202);
        assertThat(transacao.getBody().get("status")).isEqualTo("EM_ANALISE");
        assertThat((List<String>) transacao.getBody().get("motivos")).contains("Primeira transferência para este destino");
        assertThat(contaRepository.findById(contaMaria).orElseThrow().getSaldo()).isEqualByComparingTo("5200.00");

        String tokenAnalista = login("analista@teste.com", "analista123");
        List<Map<String, Object>> alertas = listar("/api/alertas?status=PENDENTE", tokenAnalista).getBody();
        assertThat(alertas).hasSize(1);
        Number alertaId = (Number) alertas.get(0).get("id");

        ResponseEntity<Map> liberado = chamar("POST", "/api/alertas/" + alertaId + "/liberar", tokenAnalista, null);
        assertThat(liberado.getStatusCode().value()).isEqualTo(200);
        assertThat(contaRepository.findById(contaMaria).orElseThrow().getSaldo()).isEqualByComparingTo("400.00");
        assertThat(contaRepository.findById(contaAna).orElseThrow().getSaldo()).isEqualByComparingTo("4900.00");

        // Regra 12: não analisa de novo
        ResponseEntity<Map> denovo = chamar("POST", "/api/alertas/" + alertaId + "/confirmar", tokenAnalista, null);
        assertThat(denovo.getStatusCode().value()).isEqualTo(422);
    }

    @Test
    @DisplayName("Transação aprovada devolve 201 e aparece no extrato")
    void transacaoAprovada() {
        when(analiseFraudeService.analisar(any())).thenReturn(new ResultadoAnalise(false, 0.01, 0.3, List.of()));
        String token = login("maria@teste.com", "cliente123");

        ResponseEntity<Map> r = chamar("POST", "/api/transacoes", token, Map.of(
                "contaOrigemId", contaMaria, "contaDestinoId", contaAna, "tipo", "TRANSFERENCIA",
                "modalidade", "TED", "valor", 100.00));

        assertThat(r.getStatusCode().value()).isEqualTo(201);
        assertThat(listar("/api/contas/" + contaMaria + "/transacoes", token).getBody()).hasSize(1);
    }

    @Test
    @DisplayName("Regra 4: valor zero devolve 400 com o campo")
    void valorZero() {
        String token = login("maria@teste.com", "cliente123");

        ResponseEntity<Map> r = chamar("POST", "/api/transacoes", token, Map.of(
                "contaOrigemId", contaMaria, "contaDestinoId", contaAna, "tipo", "TRANSFERENCIA", "valor", 0));

        assertThat(r.getStatusCode().value()).isEqualTo(400);
        assertThat((Map<String, String>) r.getBody().get("campos")).containsKey("valor");
    }

    @Test
    @DisplayName("Sem token: 401 no formato ErroResponse")
    void semToken() {
        ResponseEntity<Map> r = chamar("GET", "/api/contas", null, null);

        assertThat(r.getStatusCode().value()).isEqualTo(401);
        assertThat(r.getBody().get("mensagem").toString()).contains("Faça login");
        assertThat(r.getBody().get("caminho")).isEqualTo("/api/contas");
    }

    @Test
    @DisplayName("Token inválido: 401 com mensagem de sessão expirada")
    void tokenInvalido() {
        ResponseEntity<Map> r = chamar("GET", "/api/contas", "token-falso", null);

        assertThat(r.getStatusCode().value()).isEqualTo(401);
        assertThat(r.getBody().get("mensagem").toString()).contains("token inválido");
    }

    @Test
    @DisplayName("Senha errada: 401, nunca 500")
    void senhaErrada() {
        ResponseEntity<Map> r = chamar("POST", "/api/auth/login", null, Map.of("email", "maria@teste.com", "senha", "errada"));

        assertThat(r.getStatusCode().value()).isEqualTo(401);
    }

    @Test
    @DisplayName("Regra 13: cliente não acessa alertas (403 no formato ErroResponse)")
    void clienteNaoVeAlertas() {
        ResponseEntity<Map> r = chamar("GET", "/api/alertas", login("maria@teste.com", "cliente123"), null);

        assertThat(r.getStatusCode().value()).isEqualTo(403);
        assertThat(r.getBody().get("mensagem")).isEqualTo("Seu perfil não tem permissão para esta ação.");
    }

    @Test
    @DisplayName("Cliente só vê as próprias contas")
    void clienteSoVeAsSuas() {
        String token = login("maria@teste.com", "cliente123");

        assertThat(listar("/api/contas", token).getBody()).hasSize(1);
        assertThat(chamar("GET", "/api/contas/" + contaAna, token, null).getStatusCode().value()).isEqualTo(403);
        assertThat(chamar("POST", "/api/transacoes", token, Map.of("contaOrigemId", contaAna, "contaDestinoId", contaMaria,
                "tipo", "TRANSFERENCIA", "valor", 10)).getStatusCode().value()).isEqualTo(403);
    }

    @Test
    @DisplayName("Regra 14: 'Estou sofrendo um golpe' bloqueia a conta e a transação em análise")
    void emergencia() {
        when(analiseFraudeService.analisar(any())).thenReturn(new ResultadoAnalise(true, 0.9, 0.3, List.of("x")));
        String token = login("maria@teste.com", "cliente123");
        Number transacaoId = (Number) chamar("POST", "/api/transacoes", token, Map.of("contaOrigemId", contaMaria,
                "contaDestinoId", contaAna, "tipo", "TRANSFERENCIA", "modalidade", "TED", "valor", 4800)).getBody().get("id");

        ResponseEntity<Map> r = chamar("POST", "/api/contas/" + contaMaria + "/emergencia", token, null);

        assertThat(r.getStatusCode().value()).isEqualTo(200);
        assertThat(r.getBody().get("status")).isEqualTo("BLOQUEADA");
        assertThat(r.getBody().get("transacoesBloqueadas")).isEqualTo(1);
        assertThat(chamar("GET", "/api/transacoes/" + transacaoId, token, null).getBody().get("status")).isEqualTo("BLOQUEADA");
        // Regra 7: conta bloqueada não movimenta mais
        assertThat(chamar("POST", "/api/transacoes", token, Map.of("contaOrigemId", contaMaria, "contaDestinoId", contaAna,
                "tipo", "TRANSFERENCIA", "valor", 10)).getStatusCode().value()).isEqualTo(422);
    }

    @Test
    @DisplayName("Simular golpe (demo) não precisa de login e cria um Pix de madrugada em análise")
    void simularGolpe() {
        when(analiseFraudeService.analisar(any())).thenReturn(new ResultadoAnalise(true, 0.87, 0.3, List.of("x")));
        Conta c = contaRepository.findById(contaMaria).orElseThrow();
        c.setLimitePixNoturno(new BigDecimal("5000.00"));
        contaRepository.save(c);

        ResponseEntity<Map> r = chamar("POST", "/api/demo/simular-golpe?contaOrigemId=" + contaMaria, null, null);

        assertThat(r.getStatusCode().value()).isEqualTo(202);
        assertThat(r.getBody().get("modalidade")).isEqualTo("PIX");
        assertThat(r.getBody().get("dataHora").toString()).contains("T02:15");
        assertThat(((Number) r.getBody().get("valor")).doubleValue()).isEqualTo(4680.0);
    }
}
