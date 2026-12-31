package com.example.payments;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;

/** Mensaje del topico payments. type: A = abono, C = consumo. */
public record Payment(
        Long timestamp,
        @JsonProperty("card_id") String cardId,
        BigDecimal amount,
        String type) {

    /** El topico tambien puede recibir mensajes que no pasaron por la API. */
    @JsonIgnore
    public boolean isValid() {
        return cardId != null && !cardId.isBlank()
                && amount != null && amount.signum() > 0
                && ("A".equals(type) || "C".equals(type));
    }

    /** Abono suma, consumo resta. */
    public BigDecimal signedAmount() {
        return "A".equals(type) ? amount : amount.negate();
    }
}
