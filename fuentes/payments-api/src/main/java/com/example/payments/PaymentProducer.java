package com.example.payments;

import java.util.concurrent.CompletionException;

import org.apache.kafka.clients.producer.RecordMetadata;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.KafkaException;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
public class PaymentProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final String topic;

    public PaymentProducer(KafkaTemplate<String, Object> kafkaTemplate,
            @Value("${app.topic.payments}") String topic) {
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
    }

    /** Usa card_id como clave: los pagos de una tarjeta van a la misma particion y en orden. */
    public RecordMetadata send(Payment payment) {
        try {
            return kafkaTemplate.send(topic, payment.cardId(), payment).join().getRecordMetadata();
        } catch (CompletionException e) {
            throw new KafkaException("No se pudo publicar el pago", e.getCause());
        } catch (org.apache.kafka.common.KafkaException e) {
            // El cliente de Kafka la lanza directamente si no puede ni conectarse al broker.
            throw new KafkaException("No se pudo conectar con Kafka", e);
        }
    }
}
