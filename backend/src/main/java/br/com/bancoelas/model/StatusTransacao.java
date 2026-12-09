package br.com.bancoelas.model;

/**
 * Situação de uma transação (ver CONTRATO-API.md).
 * <ul>
 *   <li>APROVADA: saldo movimentado.</li>
 *   <li>EM_ANALISE: retida pelo antifraude, o saldo NÃO foi movimentado (regra 11).</li>
 *   <li>BLOQUEADA: fraude confirmada pelo analista ou bloqueio de emergência (regra 14).</li>
 *   <li>RECUSADA: não aprovada (reservado para recusas registradas).</li>
 * </ul>
 */
public enum StatusTransacao {
    APROVADA,
    EM_ANALISE,
    BLOQUEADA,
    RECUSADA
}
