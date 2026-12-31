package com.example.payments;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonProperty;

/** Saldo actual de una tarjeta. */
public record Balance(@JsonProperty("card_id") String cardId, BigDecimal total) {

    public static Balance empty() {
        return new Balance(null, new BigDecimal("0.00"));
    }

    public Balance apply(Payment payment) {
        return new Balance(payment.cardId(), total.add(payment.signedAmount()));
    }
}
