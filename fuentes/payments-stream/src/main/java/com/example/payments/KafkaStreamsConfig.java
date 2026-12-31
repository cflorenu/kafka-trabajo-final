package com.example.payments;

import org.apache.kafka.streams.KafkaStreams;
import org.apache.kafka.streams.errors.StreamsUncaughtExceptionHandler.StreamThreadExceptionResponse;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafkaStreams;
import org.springframework.kafka.config.StreamsBuilderFactoryBean;
import org.springframework.kafka.config.StreamsBuilderFactoryBeanConfigurer;

@Configuration
@EnableKafkaStreams
public class KafkaStreamsConfig {

    /** Ante un error inesperado se reemplaza el hilo en lugar de dejar el stream detenido. */
    @Bean
    StreamsBuilderFactoryBeanConfigurer replaceFailedThreads() {
        return factory -> factory.setStreamsUncaughtExceptionHandler(
                e -> StreamThreadExceptionResponse.REPLACE_THREAD);
    }

    /** /actuator/health solo responde UP cuando el stream esta procesando. */
    @Bean
    HealthIndicator kafkaStreamsHealthIndicator(StreamsBuilderFactoryBean factory) {
        return () -> {
            KafkaStreams streams = factory.getKafkaStreams();
            boolean running = streams != null && streams.state() == KafkaStreams.State.RUNNING;
            return (running ? Health.up() : Health.down()).build();
        };
    }
}
