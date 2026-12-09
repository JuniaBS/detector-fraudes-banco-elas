package br.com.bancoelas.service;

import br.com.bancoelas.dto.AlertaFraudeResponse;
import br.com.bancoelas.dto.ContaResponse;
import br.com.bancoelas.dto.TransacaoResponse;
import br.com.bancoelas.exception.RecursoNaoEncontradoException;
import br.com.bancoelas.exception.RegraNegocioException;
import br.com.bancoelas.model.Conta;
import br.com.bancoelas.model.StatusTransacao;
import br.com.bancoelas.model.Transacao;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Ferramentas (@Tool) que a Elô pode usar durante a conversa.
 * Uma instância por mensagem, presa a quem está logada: a cliente só
 * consegue consultar e mexer nas próprias contas.
 */
public class FerramentasElo {

    private final ContextoAcesso acesso;
    private final ContaService contaService;
    private final TransacaoService transacaoService;
    private final AlertaFraudeService alertaService;
    private final EmergenciaService emergenciaService;

    public FerramentasElo(ContextoAcesso acesso, ContaService contaService, TransacaoService transacaoService,
                          AlertaFraudeService alertaService, EmergenciaService emergenciaService) {
        this.acesso = acesso;
        this.contaService = contaService;
        this.transacaoService = transacaoService;
        this.alertaService = alertaService;
        this.emergenciaService = emergenciaService;
    }

    @Tool(description = "Lista as contas da cliente que está conversando: número, tipo, saldo, status e limite de Pix noturno.")
    public Object minhasContas() {
        return executar(() -> {
            if (!acesso.isCliente()) {
                return Map.of("aviso", "Quem está conversando é da equipe do banco, não uma cliente. Peça o número da conta.");
            }
            return contaService.listarDoCliente(acesso.clienteId());
        });
    }

    @Tool(description = "Consulta uma conta pelo número (ex.: 10001-1): saldo, status e limite de Pix noturno.")
    public Object consultarConta(@ToolParam(description = "Número da conta, ex.: 10001-1") String numeroConta) {
        return executar(() -> ContaResponse.de(contaPermitida(numeroConta)));
    }

    @Tool(description = "Consulta uma transação pelo id, com status e a lista 'motivos' que explica por que ela foi retida.")
    public Object consultarTransacao(@ToolParam(description = "Id da transação") Long transacaoId) {
        return executar(() -> {
            Transacao t = transacaoService.buscar(transacaoId);
            acesso.verificarTransacao(t);
            return TransacaoResponse.de(t);
        });
    }

    @Tool(description = "Lista as transações EM_ANALISE (retidas pelo antifraude) de uma conta, com os motivos.")
    public Object transacoesEmAnalise(@ToolParam(description = "Número da conta, ex.: 10001-1") String numeroConta) {
        return executar(() -> {
            Conta conta = contaPermitida(numeroConta);
            return transacaoService.extrato(conta.getId()).stream()
                    .filter(t -> t.getStatus() == StatusTransacao.EM_ANALISE)
                    .map(TransacaoResponse::de)
                    .toList();
        });
    }

    @Tool(description = "Lista os alertas de fraude de uma conta (probabilidade, motivos e status do alerta).")
    public Object listarAlertasDaConta(@ToolParam(description = "Número da conta, ex.: 10001-1") String numeroConta) {
        return executar(() -> {
            Conta conta = contaPermitida(numeroConta);
            List<AlertaFraudeResponse> alertas = alertaService.listarPorConta(conta.getId()).stream()
                    .map(AlertaFraudeResponse::de)
                    .toList();
            return alertas;
        });
    }

    @Tool(description = "Libera uma transação EM_ANALISE porque a própria cliente confirmou que foi ela quem fez. "
            + "Use SOMENTE depois que a cliente responder claramente que SIM, foi ela, nesta conversa.")
    public Object confirmarTransacaoPelaCliente(@ToolParam(description = "Id da transação em análise") Long transacaoId) {
        return executar(() -> {
            if (!acesso.isCliente()) {
                return Map.of("erro", "Somente a própria cliente pode confirmar a transação pelo chat. "
                        + "Analistas usam o painel de alertas.");
            }
            Transacao t = transacaoService.buscar(transacaoId);
            acesso.verificarConta(t.getContaOrigem());
            alertaService.liberarPelaTransacao(transacaoId);
            return TransacaoResponse.de(transacaoService.buscar(transacaoId));
        });
    }

    @Tool(description = "Botão 'Estou sofrendo um golpe': bloqueia a conta na hora e bloqueia as transações em análise. "
            + "Use quando a cliente disser que NÃO reconhece uma transação ou pedir o bloqueio, depois de confirmar com ela.")
    public Object acionarEmergencia(@ToolParam(description = "Número da conta a bloquear, ex.: 10001-1") String numeroConta) {
        return executar(() -> {
            if (!acesso.isCliente() && !acesso.isAdmin()) {
                return Map.of("erro", "O bloqueio de emergência é feito pela cliente ou por um administrador.");
            }
            Conta conta = contaPermitida(numeroConta);
            return emergenciaService.acionar(conta.getId());
        });
    }

    private Conta contaPermitida(String numeroConta) {
        Conta conta = contaService.buscarEntidadePorNumero(numeroConta == null ? "" : numeroConta.trim());
        acesso.verificarConta(conta);
        return conta;
    }

    /** Erros viram uma resposta que a Elô consegue explicar, em vez de derrubar o chat. */
    private static Object executar(Supplier<Object> acao) {
        try {
            return acao.get();
        } catch (RegraNegocioException | RecursoNaoEncontradoException | AccessDeniedException e) {
            return Map.of("erro", e.getMessage());
        }
    }
}
