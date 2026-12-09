package br.com.bancoelas.dto;

import br.com.bancoelas.model.StatusConta;

import java.util.List;

/** Resposta do botão "Estou sofrendo um golpe". */
public record EmergenciaResponse(
        Long contaId,
        String numero,
        StatusConta status,
        int transacoesBloqueadas,
        String mensagem,
        List<String> proximosPassos
) {

    public static final List<String> PROXIMOS_PASSOS = List.of(
            "Registre um boletim de ocorrência.",
            "Peça a devolução pelo MED do Pix no app em até 80 dias.",
            "Troque suas senhas e não atenda ligações pedindo códigos.");

    public static final String MENSAGEM =
            "Conta bloqueada. Registre um B.O. e peça o MED do Pix no app em até 80 dias.";
}
