package com.example.backend.exception;

import java.math.BigDecimal;

public class InsufficientBalanceException extends RuntimeException {
    public InsufficientBalanceException(BigDecimal available, BigDecimal requested) {
        super(String.format("Saldo insuficiente. Disponível: %.2f, Solicitado: %.2f",
                available, requested));
    }
}
