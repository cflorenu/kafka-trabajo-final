package com.example.payments;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** Pago recibido por la API. type: A = abono, C = consumo. */
public record Payment(
        @NotNull @Positive Long timestamp,
        @JsonProperty("card_id") @NotBlank @Size(max = 64) String cardId,
        @NotNull @Positive @Digits(integer = 12, fraction = 2) BigDecimal amount,
        @NotNull @Pattern(regexp = "[AC]", message = "debe ser A (abono) o C (consumo)") String type) {
}
