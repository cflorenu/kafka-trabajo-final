package com.example.payments;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {

    public record PaymentAccepted(String status, String topic, int partition, long offset) {
    }

    private final PaymentProducer producer;

    public PaymentController(PaymentProducer producer) {
        this.producer = producer;
    }

    /** 202: el pago ya esta en Kafka y el stream actualiza el saldo de forma asincrona. */
    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public PaymentAccepted create(@Valid @RequestBody Payment payment) {
        var metadata = producer.send(payment);
        return new PaymentAccepted("ACCEPTED", metadata.topic(), metadata.partition(), metadata.offset());
    }
}
