package br.com.bancoelas.repository;

import br.com.bancoelas.model.StatusTransacao;
import br.com.bancoelas.model.Transacao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface TransacaoRepository extends JpaRepository<Transacao, Long> {

    /** Extrato: tudo que saiu ou entrou na conta, mais recente primeiro. */
    @Query("""
            select t from Transacao t
            where t.contaOrigem.id = :contaId or t.contaDestino.id = :contaId
            order by t.dataHora desc
            """)
    List<Transacao> extratoDaConta(@Param("contaId") Long contaId);

    /** Transações de várias contas (cliente vendo só as suas). */
    @Query("""
            select t from Transacao t
            where t.contaOrigem.id in :contaIds or t.contaDestino.id in :contaIds
            order by t.dataHora desc
            """)
    List<Transacao> doContas(@Param("contaIds") Collection<Long> contaIds);

    List<Transacao> findByStatusOrderByDataHoraDesc(StatusTransacao status);

    List<Transacao> findAllByOrderByDataHoraDesc();

    List<Transacao> findByContaOrigemIdAndStatus(Long contaOrigemId, StatusTransacao status);

    /** Campo "transacoes_24h" do modelo. */
    long countByContaOrigemIdAndDataHoraAfter(Long contaOrigemId, LocalDateTime desde);

    /** Campo "destino_novo" do modelo: a origem já transferiu (com sucesso) para esse destino? */
    boolean existsByContaOrigemIdAndContaDestinoIdAndStatus(Long origemId, Long destinoId, StatusTransacao status);
}
