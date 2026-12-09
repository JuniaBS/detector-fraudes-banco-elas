package br.com.bancoelas.model;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Movimentação de dinheiro. Tem todos os campos que o modelo de ML precisa
 * (contrato P2 ↔ P3 do plano).
 * <ul>
 *   <li>DEPOSITO: só conta de destino.</li>
 *   <li>SAQUE: só conta de origem.</li>
 *   <li>TRANSFERENCIA: origem e destino, modalidade PIX ou TED.</li>
 * </ul>
 */
@Entity
@Table(name = "transacoes")
public class Transacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "conta_origem_id")
    private Conta contaOrigem;

    @ManyToOne
    @JoinColumn(name = "conta_destino_id")
    private Conta contaDestino;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoTransacao tipo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Modalidade modalidade = Modalidade.NAO_SE_APLICA;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Categoria categoria = Categoria.OUTROS;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal valor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusTransacao status;

    /** Probabilidade de fraude devolvida pelo modelo (null quando não passou pela análise). */
    @Column(name = "probabilidade_fraude")
    private Double probabilidadeFraude;

    /** "Por que fui barrada?": motivos em português, um por linha no banco. */
    @Convert(converter = MotivosConverter.class)
    @Column(length = 2000)
    private List<String> motivos = new ArrayList<>();

    @Column(length = 255)
    private String descricao;

    @Column(name = "data_hora", nullable = false, updatable = false)
    private LocalDateTime dataHora;

    public Transacao() {
    }

    public Transacao(Conta contaOrigem, Conta contaDestino, TipoTransacao tipo, Modalidade modalidade,
                     Categoria categoria, BigDecimal valor, LocalDateTime dataHora) {
        this.contaOrigem = contaOrigem;
        this.contaDestino = contaDestino;
        this.tipo = tipo;
        this.modalidade = modalidade;
        this.categoria = categoria;
        this.valor = valor;
        this.dataHora = dataHora;
    }

    @PrePersist
    void aoCriar() {
        if (dataHora == null) {
            dataHora = LocalDateTime.now();
        }
        if (status == null) {
            status = StatusTransacao.APROVADA;
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Conta getContaOrigem() { return contaOrigem; }
    public void setContaOrigem(Conta contaOrigem) { this.contaOrigem = contaOrigem; }

    public Conta getContaDestino() { return contaDestino; }
    public void setContaDestino(Conta contaDestino) { this.contaDestino = contaDestino; }

    public TipoTransacao getTipo() { return tipo; }
    public void setTipo(TipoTransacao tipo) { this.tipo = tipo; }

    public Modalidade getModalidade() { return modalidade; }
    public void setModalidade(Modalidade modalidade) { this.modalidade = modalidade; }

    public Categoria getCategoria() { return categoria; }
    public void setCategoria(Categoria categoria) { this.categoria = categoria; }

    public BigDecimal getValor() { return valor; }
    public void setValor(BigDecimal valor) { this.valor = valor; }

    public StatusTransacao getStatus() { return status; }
    public void setStatus(StatusTransacao status) { this.status = status; }

    public Double getProbabilidadeFraude() { return probabilidadeFraude; }
    public void setProbabilidadeFraude(Double probabilidadeFraude) { this.probabilidadeFraude = probabilidadeFraude; }

    public List<String> getMotivos() { return motivos; }
    public void setMotivos(List<String> motivos) { this.motivos = motivos == null ? new ArrayList<>() : new ArrayList<>(motivos); }

    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }

    public LocalDateTime getDataHora() { return dataHora; }
    public void setDataHora(LocalDateTime dataHora) { this.dataHora = dataHora; }

    /** Conta "dona" da transação: a origem, ou o destino no caso de depósito. */
    public Conta getContaPrincipal() {
        return contaOrigem != null ? contaOrigem : contaDestino;
    }
}
