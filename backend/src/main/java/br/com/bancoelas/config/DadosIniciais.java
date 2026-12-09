package br.com.bancoelas.config;

import br.com.bancoelas.model.Categoria;
import br.com.bancoelas.model.Cliente;
import br.com.bancoelas.model.Conta;
import br.com.bancoelas.model.Modalidade;
import br.com.bancoelas.model.PerfilUsuario;
import br.com.bancoelas.model.StatusTransacao;
import br.com.bancoelas.model.TipoConta;
import br.com.bancoelas.model.TipoTransacao;
import br.com.bancoelas.model.Transacao;
import br.com.bancoelas.model.Usuario;
import br.com.bancoelas.repository.ClienteRepository;
import br.com.bancoelas.repository.ContaRepository;
import br.com.bancoelas.repository.TransacaoRepository;
import br.com.bancoelas.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Popula o banco com dados de exemplo quando ele está vazio, para todas testarem
 * com os mesmos dados (Swagger, front, assistente, demo). Não roda nos testes.
 *
 * Usuárias de teste:
 *   maria@bancoelas.com    / cliente123   CLIENTE (conta 10001-1, alvo da demo do golpe)
 *   ana@bancoelas.com      / cliente123   CLIENTE (conta 10002-2, limite noturno padrão)
 *   analista@bancoelas.com / analista123  ANALISTA
 *   admin@bancoelas.com    / admin123     ADMIN
 */
@Component
@Profile("!test")
public class DadosIniciais implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DadosIniciais.class);

    private final ContaRepository contaRepository;
    private final ClienteRepository clienteRepository;
    private final UsuarioRepository usuarioRepository;
    private final TransacaoRepository transacaoRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock relogio;

    public DadosIniciais(ContaRepository contaRepository, ClienteRepository clienteRepository,
                         UsuarioRepository usuarioRepository, TransacaoRepository transacaoRepository,
                         PasswordEncoder passwordEncoder, Clock relogio) {
        this.contaRepository = contaRepository;
        this.clienteRepository = clienteRepository;
        this.usuarioRepository = usuarioRepository;
        this.transacaoRepository = transacaoRepository;
        this.passwordEncoder = passwordEncoder;
        this.relogio = relogio;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (contaRepository.count() > 0) {
            return;
        }
        LocalDateTime agora = LocalDateTime.now(relogio);

        Cliente maria = cliente("Maria Souza", "12345678900", "maria@bancoelas.com", LocalDate.of(1958, 3, 10));
        Cliente ana = cliente("Ana Lima", "98765432100", "ana@bancoelas.com", LocalDate.of(1990, 7, 22));
        Cliente carla = cliente("Carla Dias", "11122233344", "carla@bancoelas.com", LocalDate.of(1985, 11, 5));
        Cliente julia = cliente("Júlia Rocha", "55566677788", "julia@bancoelas.com", LocalDate.of(2001, 1, 30));

        Conta contaMaria = conta("10001-1", TipoConta.CORRENTE, "5200.00", maria, agora.minusYears(8));
        // Maria aumentou o limite noturno: é o cenário do golpe que o modelo precisa pegar.
        contaMaria.setLimitePixNoturno(new BigDecimal("5000.00"));
        contaRepository.save(contaMaria);
        Conta contaAna = conta("10002-2", TipoConta.CORRENTE, "830.50", ana, agora.minusYears(3));
        Conta contaCarla = conta("10003-3", TipoConta.POUPANCA, "12000.00", carla, agora.minusYears(5));
        Conta contaJulia = conta("10004-4", TipoConta.CORRENTE, "150.00", julia, agora.minusMonths(10));

        usuario("maria@bancoelas.com", "cliente123", PerfilUsuario.CLIENTE, maria, null);
        usuario("ana@bancoelas.com", "cliente123", PerfilUsuario.CLIENTE, ana, null);
        usuario("analista@bancoelas.com", "analista123", PerfilUsuario.ANALISTA, null, "Bia Analista");
        usuario("admin@bancoelas.com", "admin123", PerfilUsuario.ADMIN, null, "Administração Banco Elas");

        // Histórico (já refletido nos saldos acima): dá contexto ao extrato e ao "destino_novo".
        transacao(null, contaAna, TipoTransacao.DEPOSITO, Modalidade.NAO_SE_APLICA, Categoria.SALARIO, "2500.00", agora.minusDays(10).withHour(9));
        transacao(contaMaria, contaAna, TipoTransacao.TRANSFERENCIA, Modalidade.PIX, Categoria.FAMILIA, "150.00", agora.minusDays(3).withHour(14));
        transacao(contaCarla, contaMaria, TipoTransacao.TRANSFERENCIA, Modalidade.TED, Categoria.FAMILIA, "300.00", agora.minusDays(5).withHour(11));
        transacao(contaJulia, null, TipoTransacao.SAQUE, Modalidade.NAO_SE_APLICA, Categoria.LAZER, "50.00", agora.minusDays(2).withHour(19));

        log.info("Dados iniciais criados: {} clientes, {} contas, {} usuários, {} transações",
                clienteRepository.count(), contaRepository.count(), usuarioRepository.count(), transacaoRepository.count());
    }

    private Cliente cliente(String nome, String cpf, String email, LocalDate nascimento) {
        Cliente c = new Cliente(nome, cpf, email, null);
        c.setDataNascimento(nascimento);
        return clienteRepository.save(c);
    }

    private Conta conta(String numero, TipoConta tipo, String saldo, Cliente dona, LocalDateTime criadaEm) {
        Conta conta = new Conta(numero, tipo, new BigDecimal(saldo), dona);
        conta.setDataCriacao(criadaEm);
        return contaRepository.save(conta);
    }

    private void usuario(String email, String senha, PerfilUsuario perfil, Cliente cliente, String nome) {
        Usuario u = new Usuario(email, passwordEncoder.encode(senha), perfil, cliente);
        u.setNome(nome);
        usuarioRepository.save(u);
    }

    private void transacao(Conta origem, Conta destino, TipoTransacao tipo, Modalidade modalidade,
                           Categoria categoria, String valor, LocalDateTime quando) {
        Transacao t = new Transacao(origem, destino, tipo, modalidade, categoria, new BigDecimal(valor), quando);
        t.setStatus(StatusTransacao.APROVADA);
        transacaoRepository.save(t);
    }
}
