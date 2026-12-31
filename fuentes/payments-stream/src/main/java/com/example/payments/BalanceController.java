package com.example.payments;

import java.util.List;
import java.util.Map;

import org.apache.kafka.streams.errors.InvalidStateStoreException;
import org.apache.kafka.streams.errors.StreamsNotStartedException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BalanceController {

    private final BalanceService service;

    public BalanceController(BalanceService service) {
        this.service = service;
    }

    /** /search es la ruta del enunciado; /accounts es la que figura en el diagrama. */
    @GetMapping({"/api/v1/search", "/api/v1/accounts"})
    public List<Balance> search(@RequestParam(name = "card_id", required = false) String cardId) {
        return cardId == null || cardId.isBlank() ? service.findAll() : service.findByCardId(cardId);
    }

    @ExceptionHandler({InvalidStateStoreException.class, StreamsNotStartedException.class})
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    Map<String, String> storeNotReady() {
        return Map.of("error", "Los saldos aun no estan disponibles, intente nuevamente");
    }
}
