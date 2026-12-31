package com.example.payments;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.apache.kafka.streams.KafkaStreams;
import org.apache.kafka.streams.StoreQueryParameters;
import org.apache.kafka.streams.errors.InvalidStateStoreException;
import org.apache.kafka.streams.state.QueryableStoreTypes;
import org.apache.kafka.streams.state.ReadOnlyKeyValueStore;
import org.springframework.kafka.config.StreamsBuilderFactoryBean;
import org.springframework.stereotype.Service;

/** Consulta la KTable. Asume una sola instancia: cada una solo ve sus propias particiones. */
@Service
public class BalanceService {

    private final StreamsBuilderFactoryBean factory;

    public BalanceService(StreamsBuilderFactoryBean factory) {
        this.factory = factory;
    }

    public List<Balance> findAll() {
        List<Balance> result = new ArrayList<>();
        try (var iterator = store().all()) {
            iterator.forEachRemaining(entry -> result.add(entry.value));
        }
        result.sort(Comparator.comparing(Balance::cardId));
        return result;
    }

    public List<Balance> findByCardId(String cardId) {
        Balance balance = store().get(cardId);
        return balance == null ? List.of() : List.of(balance);
    }

    private ReadOnlyKeyValueStore<String, Balance> store() {
        KafkaStreams streams = factory.getKafkaStreams();
        if (streams == null) {
            throw new InvalidStateStoreException("El stream no ha iniciado");
        }
        return streams.store(StoreQueryParameters.fromNameAndType(
                BalanceTopology.STORE, QueryableStoreTypes.keyValueStore()));
    }
}
