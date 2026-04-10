package com.example.backend.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public class TransferRequest {

    @NotNull(message = "ID de origem é obrigatório")
    private Long fromId;

    @NotNull(message = "ID de destino é obrigatório")
    private Long toId;

    @NotNull(message = "Valor é obrigatório")
    @DecimalMin(value = "0.01", message = "Valor da transferência deve ser pelo menos 0.01")
    private BigDecimal amount;

    // ── Getters / Setters ──────────────────────────────────────────────────────

    public Long getFromId()              { return fromId; }
    public void setFromId(Long fromId)   { this.fromId = fromId; }

    public Long getToId()              { return toId; }
    public void setToId(Long toId)     { this.toId = toId; }

    public BigDecimal getAmount()                { return amount; }
    public void       setAmount(BigDecimal amt)  { this.amount = amt; }
}
