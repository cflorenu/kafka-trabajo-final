package com.example.payments;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;

import org.apache.kafka.clients.producer.RecordMetadata;
import org.apache.kafka.common.TopicPartition;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.kafka.KafkaException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(PaymentController.class)
class PaymentControllerTest {

    private static final String VALID =
            "{\"timestamp\":123123123,\"card_id\":\"12345678\",\"amount\":100.00,\"type\":\"A\"}";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private PaymentProducer producer;

    @Test
    void publicaUnPagoValido() throws Exception {
        when(producer.send(any())).thenReturn(
                new RecordMetadata(new TopicPartition("payments", 1), 7, 0, 0, 0, 0));

        mvc.perform(post("/api/v1/payments").contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.partition").value(1))
                .andExpect(jsonPath("$.offset").value(7));

        verify(producer).send(new Payment(123123123L, "12345678", new BigDecimal("100.00"), "A"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"timestamp\":1,\"card_id\":\"1\",\"amount\":10,\"type\":\"X\"}",
            "{\"timestamp\":1,\"card_id\":\"1\",\"amount\":10}",
            "{\"timestamp\":1,\"card_id\":\"1\",\"amount\":-10,\"type\":\"A\"}",
            "{\"timestamp\":1,\"card_id\":\"1\",\"amount\":0,\"type\":\"A\"}",
            "{\"timestamp\":1,\"card_id\":\"1\",\"amount\":1.999,\"type\":\"A\"}",
            "{\"timestamp\":1,\"card_id\":\" \",\"amount\":10,\"type\":\"A\"}",
            "{\"card_id\":\"1\",\"amount\":10,\"type\":\"A\"}",
            "{\"timestamp\":1,\"card_id\":\"1\",\"amount\":\"abc\",\"type\":\"A\"}",
            "no es json"
    })
    void rechazaDatosInvalidos(String body) throws Exception {
        mvc.perform(post("/api/v1/payments").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").isNotEmpty());
        verifyNoInteractions(producer);
    }

    @Test
    void devuelve503SiKafkaFalla() throws Exception {
        when(producer.send(any())).thenThrow(new KafkaException("caido"));
        mvc.perform(post("/api/v1/payments").contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isServiceUnavailable());
    }
}
