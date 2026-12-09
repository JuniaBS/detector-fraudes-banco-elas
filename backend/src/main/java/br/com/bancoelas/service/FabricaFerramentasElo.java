package br.com.bancoelas.service;

import org.springframework.stereotype.Component;

/** Cria as ferramentas da Elô para quem está logada nesta requisição. */
@Component
public class FabricaFerramentasElo {

    private final ContaService contaService;
    private final TransacaoService transacaoService;
    private final AlertaFraudeService alertaService;
    private final EmergenciaService emergenciaService;

    public FabricaFerramentasElo(ContaService contaService, TransacaoService transacaoService,
                                 AlertaFraudeService alertaService, EmergenciaService emergenciaService) {
        this.contaService = contaService;
        this.transacaoService = transacaoService;
        this.alertaService = alertaService;
        this.emergenciaService = emergenciaService;
    }

    public FerramentasElo criar(ContextoAcesso acesso) {
        return new FerramentasElo(acesso, contaService, transacaoService, alertaService, emergenciaService);
    }
}
