package com.example.payments;

import java.util.Map;
import java.util.TreeMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.kafka.KafkaException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    public record ApiError(String error, Map<String, String> fields) {
    }

    @ExceptionHandler
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    ApiError invalidFields(MethodArgumentNotValidException e) {
        Map<String, String> fields = new TreeMap<>();
        e.getFieldErrors().forEach(f -> fields.put(
                f.getField().equals("cardId") ? "card_id" : f.getField(), f.getDefaultMessage()));
        return new ApiError("Datos invalidos", fields);
    }

    @ExceptionHandler
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    ApiError unreadableBody(HttpMessageNotReadableException e) {
        return new ApiError("El cuerpo no es un JSON valido", Map.of());
    }

    @ExceptionHandler
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    ApiError kafkaUnavailable(KafkaException e) {
        log.error("Error publicando en Kafka", e);
        return new ApiError("Kafka no esta disponible, intente nuevamente", Map.of());
    }
}
