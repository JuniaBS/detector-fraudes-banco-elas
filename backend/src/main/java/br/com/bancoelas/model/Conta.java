package br.com.bancoelas.model;

import jakarta.persistence.Column;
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

/**
 * MOLDE de entidade: copie este formato para novas entidades.
 */
@Entity
@Table(name = "contas")
public class Conta {

    /** Limite padrão do Modo Madrugada Protegida (Pix entre 0h e 4h). */
    public static final BigDecimal LIMITE_PIX_NOTURNO_PADRAO = new BigDecimal("1000.00");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Regra de negócio 1: não podem existir duas contas com o mesmo número. */
    @Column(nullable = false, unique = true, length = 20)
    private String numero;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoConta tipo;

    /** Dinheiro sempre em BigDecimal, nunca double. */
    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal saldo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusConta status;

    @Column(name = "data_criacao", nullable = false, updatable = false)
    private LocalDateTime dataCriacao;

    @ManyToOne
    @JoinColumn(name = "cliente_id")
    private Cliente cliente;

    /** Modo Madrugada Protegida: limite de Pix entre 0h e 4h (regra 10). */
    @Column(name = "limite_pix_noturno", precision = 15, scale = 2)
    private BigDecimal limitePixNoturno = LIMITE_PIX_NOTURNO_PADRAO;

    /** Construtor vazio exigido pelo JPA. */
    protected Conta() {
    }

    public Conta(String numero, TipoConta tipo, BigDecimal saldo) {
        this.numero = numero;
        this.tipo = tipo;
        this.saldo = saldo;
        this.status = StatusConta.ATIVA;
    }

    public Conta(String numero, TipoConta tipo, BigDecimal saldo, Cliente cliente) {
        this(numero, tipo, saldo);
        this.cliente = cliente;
    }

    @PrePersist
    void aoCriar() {
        if (dataCriacao == null) {
            dataCriacao = LocalDateTime.now();
        }
        if (status == null) {
            status = StatusConta.ATIVA;
        }
        if (limitePixNoturno == null) {
            limitePixNoturno = LIMITE_PIX_NOTURNO_PADRAO;
        }
    }

    public boolean isAtiva() {
        return status == StatusConta.ATIVA;
    }

    public Long getId() {
        return id;
    }

    /** Usado nos testes, para simular uma conta já salva. */
    public void setId(Long id) {
        this.id = id;
    }

    public String getNumero() {
        return numero;
    }

    public TipoConta getTipo() {
        return tipo;
    }

    public void setTipo(TipoConta tipo) {
        this.tipo = tipo;
    }

    public BigDecimal getSaldo() {
        return saldo;
    }

    public void setSaldo(BigDecimal saldo) {
        this.saldo = saldo;
    }

    public StatusConta getStatus() {
        return status;
    }

    public void setStatus(StatusConta status) {
        this.status = status;
    }

    public LocalDateTime getDataCriacao() {
        return dataCriacao;
    }

    /** Só para dados de exemplo e testes (contas antigas x contas recém-criadas). */
    public void setDataCriacao(LocalDateTime dataCriacao) {
        this.dataCriacao = dataCriacao;
    }

    public Cliente getCliente() {
        return cliente;
    }

    public void setCliente(Cliente cliente) {
        this.cliente = cliente;
    }

    public BigDecimal getLimitePixNoturno() {
        return limitePixNoturno == null ? LIMITE_PIX_NOTURNO_PADRAO : limitePixNoturno;
    }

    public void setLimitePixNoturno(BigDecimal limitePixNoturno) {
        this.limitePixNoturno = limitePixNoturno;
    }
}
