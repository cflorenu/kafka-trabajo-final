package com.example.payments;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.concurrent.CompletableFuture;

import org.apache.kafka.common.errors.TimeoutException;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.KafkaException;
import org.springframework.kafka.core.KafkaTemplate;

class PaymentProducerTest {

    @SuppressWarnings("unchecked")
    private final KafkaTemplate<String, Object> template = mock(KafkaTemplate.class);
    private final PaymentProducer producer = new PaymentProducer(template, "payments");
    private final Payment payment = new Payment(1L, "1", BigDecimal.TEN, "A");

    @Test
    void traduceElErrorDeConexion() {
        when(template.send(any(), any(), any()))
                .thenThrow(new org.apache.kafka.common.KafkaException("Failed to construct kafka producer"));
        assertThatThrownBy(() -> producer.send(payment)).isInstanceOf(KafkaException.class);
    }

    @Test
    void traduceElErrorDeEnvio() {
        when(template.send(any(), any(), any()))
                .thenReturn(CompletableFuture.failedFuture(new TimeoutException("timeout")));
        assertThatThrownBy(() -> producer.send(payment)).isInstanceOf(KafkaException.class);
    }
}
