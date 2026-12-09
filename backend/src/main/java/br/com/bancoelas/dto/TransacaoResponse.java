package br.com.bancoelas.dto;

import br.com.bancoelas.model.Categoria;
import br.com.bancoelas.model.Conta;
import br.com.bancoelas.model.Modalidade;
import br.com.bancoelas.model.StatusTransacao;
import br.com.bancoelas.model.TipoTransacao;
import br.com.bancoelas.model.Transacao;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Resposta de uma transação. "motivos" é o "Por que fui barrada?":
 * o front mostra a lista e a Elô lê a mesma lista.
 */
public record TransacaoResponse(
        Long id,
        String contaOrigem,
        String contaDestino,
        TipoTransacao tipo,
        Modalidade modalidade,
        Categoria categoria,
        BigDecimal valor,
        LocalDateTime dataHora,
        StatusTransacao status,
        Double probabilidadeFraude,
        List<String> motivos,
        String descricao,
        String mensagem
) {

    public static TransacaoResponse de(Transacao t) {
        return new TransacaoResponse(
                t.getId(),
                numero(t.getContaOrigem()),
                numero(t.getContaDestino()),
                t.getTipo(),
                t.getModalidade(),
                t.getCategoria(),
                t.getValor(),
                t.getDataHora(),
                t.getStatus(),
                t.getProbabilidadeFraude(),
                List.copyOf(t.getMotivos()),
                t.getDescricao(),
                mensagem(t.getStatus()));
    }

    private static String numero(Conta conta) {
        return conta == null ? null : conta.getNumero();
    }

    private static String mensagem(StatusTransacao status) {
        if (status == null) {
            return null;
        }
        return switch (status) {
            case APROVADA -> "Transação aprovada.";
            case EM_ANALISE -> "Transação retida para análise de segurança. Nenhum valor saiu da sua conta.";
            case BLOQUEADA -> "Transação bloqueada por suspeita de fraude.";
            case RECUSADA -> "Transação recusada.";
        };
    }
}
