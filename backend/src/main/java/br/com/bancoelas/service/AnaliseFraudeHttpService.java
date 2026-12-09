package br.com.bancoelas.service;

import br.com.bancoelas.dto.ResultadoAnalise;
import br.com.bancoelas.model.Conta;
import br.com.bancoelas.model.StatusTransacao;
import br.com.bancoelas.model.Transacao;
import br.com.bancoelas.repository.TransacaoRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Chama a API Python do modelo (POST {app.ml.url}/prever) montando os campos
 * do contrato P2 ↔ P3. Se a API estiver fora do ar, a transação NÃO cai:
 * fica em análise com o motivo "Análise automática indisponível".
 */
@Service
public class AnaliseFraudeHttpService implements AnaliseFraudeService {

    static final String MOTIVO_INDISPONIVEL = "Análise automática indisponível";
    static final String MOTIVO_MODELO = "Padrão parecido com golpes já identificados pelo modelo";

    private static final Logger log = LoggerFactory.getLogger(AnaliseFraudeHttpService.class);

    private final RestClient restClient;
    private final double limiar;
    private final TransacaoRepository transacaoRepo;

    @Autowired
    public AnaliseFraudeHttpService(
            TransacaoRepository transacaoRepo,
            @Value("${app.ml.url:http://localhost:8000}") String url,
            @Value("${app.ml.limiar:0.3}") double limiar) {
        this(transacaoRepo, criarCliente(url), limiar);
    }

    /** Usado nos testes, com um RestClient falso. */
    AnaliseFraudeHttpService(TransacaoRepository transacaoRepo, RestClient restClient, double limiar) {
        this.transacaoRepo = transacaoRepo;
        this.restClient = restClient;
        this.limiar = limiar;
    }

    private static RestClient criarCliente(String url) {
        SimpleClientHttpRequestFactory fabrica = new SimpleClientHttpRequestFactory();
        fabrica.setConnectTimeout(Duration.ofSeconds(3));
        fabrica.setReadTimeout(Duration.ofSeconds(10));
        return RestClient.builder().baseUrl(url).requestFactory(fabrica).build();
    }

    @Override
    public ResultadoAnalise analisar(Transacao t) {
        LocalDateTime momento = (t.getDataHora() != null ? t.getDataHora() : LocalDateTime.now())
                .truncatedTo(ChronoUnit.SECONDS);
        Conta origem = t.getContaOrigem();
        Conta destino = t.getContaDestino();

        long idadeContaDestinoDias = -1;
        if (destino != null && destino.getDataCriacao() != null) {
            idadeContaDestinoDias = Math.max(0, ChronoUnit.DAYS.between(destino.getDataCriacao(), momento));
        }

        int idadeCliente = 40; // usado só se a conta não tiver cliente com data de nascimento
        Conta principal = t.getContaPrincipal();
        if (principal != null && principal.getCliente() != null && principal.getCliente().getDataNascimento() != null) {
            idadeCliente = (int) ChronoUnit.YEARS.between(principal.getCliente().getDataNascimento(), LocalDate.from(momento));
        }

        boolean destinoNovo = origem != null && destino != null
                && !transacaoRepo.existsByContaOrigemIdAndContaDestinoIdAndStatus(
                        origem.getId(), destino.getId(), StatusTransacao.APROVADA);

        long transacoes24h = origem == null ? 0
                : transacaoRepo.countByContaOrigemIdAndDataHoraAfter(origem.getId(), momento.minusHours(24));

        var saldoAntes = principal == null ? java.math.BigDecimal.ZERO : principal.getSaldo();

        Map<String, Object> corpo = new LinkedHashMap<>();
        corpo.put("data_hora", momento.toString());
        corpo.put("idade_cliente", idadeCliente);
        corpo.put("tipo_conta", principal == null ? "corrente" : principal.getTipo().name().toLowerCase());
        corpo.put("tipo_transacao", t.getTipo().name().toLowerCase());
        corpo.put("modalidade", t.getModalidade().name().toLowerCase());
        corpo.put("categoria", t.getCategoria().name().toLowerCase());
        corpo.put("valor", t.getValor());
        corpo.put("saldo_antes", saldoAntes);
        corpo.put("destino_novo", destinoNovo ? "sim" : "nao");
        corpo.put("idade_conta_destino_dias", idadeContaDestinoDias);
        corpo.put("transacoes_24h", transacoes24h);
        corpo.put("limiar", limiar);

        List<String> motivos = MotivosFraude.gerar(momento, idadeContaDestinoDias, destinoNovo,
                transacoes24h, t.getValor(), saldoAntes);

        try {
            Map<?, ?> resposta = restClient.post()
                    .uri("/prever")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(corpo)
                    .retrieve()
                    .body(Map.class);

            if (resposta == null) {
                throw new IllegalStateException("resposta vazia da API de ML");
            }
            boolean suspeita = Boolean.TRUE.equals(resposta.get("suspeita"));
            double probabilidade = ((Number) resposta.get("probabilidade")).doubleValue();
            double limiarResposta = resposta.get("limiar") instanceof Number n ? n.doubleValue() : limiar;

            if (!suspeita) {
                return new ResultadoAnalise(false, probabilidade, limiarResposta, List.of());
            }
            if (motivos.isEmpty()) {
                motivos = List.of(MOTIVO_MODELO);
            }
            return new ResultadoAnalise(true, probabilidade, limiarResposta, motivos);
        } catch (Exception erro) {
            log.warn("API de ML indisponível ({}). Transação fica em análise.", erro.getMessage());
            List<String> comAviso = new ArrayList<>();
            comAviso.add(MOTIVO_INDISPONIVEL);
            comAviso.addAll(motivos);
            return new ResultadoAnalise(true, 0.0, limiar, comAviso);
        }
    }
}
