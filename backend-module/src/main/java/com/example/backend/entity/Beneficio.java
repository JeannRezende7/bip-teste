package com.example.backend.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

@Entity
@Table(name = "BENEFICIO")
public class Beneficio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Nome é obrigatório")
    @Column(nullable = false, length = 100)
    private String nome;

    @Column(length = 255)
    private String descricao;

    @NotNull(message = "Valor é obrigatório")
    @DecimalMin(value = "0.00", inclusive = false, message = "Valor deve ser positivo")
    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal valor;

    @Column(nullable = false)
    private Boolean ativo = Boolean.TRUE;

    /**
     * Campo de versão para Optimistic Locking.
     * O JPA incrementa automaticamente a cada update.
     * Se dois updates concorrentes tentarem alterar o mesmo registro,
     * o segundo lançará OptimisticLockException → rollback automático.
     */
    @Version
    @Column(nullable = false)
    private Long version = 0L;

    // ── Construtores ───────────────────────────────────────────────────────────

    public Beneficio() {}

    public Beneficio(String nome, String descricao, BigDecimal valor, Boolean ativo) {
        this.nome      = nome;
        this.descricao = descricao;
        this.valor     = valor;
        this.ativo     = ativo;
    }

    // ── Getters / Setters ──────────────────────────────────────────────────────

    public Long getId()                { return id; }
    public void setId(Long id)         { this.id = id; }

    public String getNome()              { return nome; }
    public void   setNome(String nome)   { this.nome = nome; }

    public String getDescricao()                   { return descricao; }
    public void   setDescricao(String descricao)   { this.descricao = descricao; }

    public BigDecimal getValor()                 { return valor; }
    public void       setValor(BigDecimal valor) { this.valor = valor; }

    public Boolean getAtivo()              { return ativo; }
    public void    setAtivo(Boolean ativo) { this.ativo = ativo; }

    public Long getVersion()               { return version; }
    public void setVersion(Long version)   { this.version = version; }
}
