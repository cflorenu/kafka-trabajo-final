package com.example.payments;

import org.apache.kafka.common.serialization.Serde;
import org.apache.kafka.common.serialization.Serdes;
import org.apache.kafka.common.utils.Bytes;
import org.apache.kafka.streams.StreamsBuilder;
import org.apache.kafka.streams.kstream.Consumed;
import org.apache.kafka.streams.kstream.Grouped;
import org.apache.kafka.streams.kstream.KTable;
import org.apache.kafka.streams.kstream.Materialized;
import org.apache.kafka.streams.kstream.Produced;
import org.apache.kafka.streams.state.KeyValueStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.support.serializer.JsonSerde;
import org.springframework.stereotype.Component;

/** payments -> agrupar por card_id -> KTable de saldos -> balances. */
@Component
public class BalanceTopology {

    public static final String STORE = "card-balances";

    private static final Logger log = LoggerFactory.getLogger(BalanceTopology.class);

    private final String paymentsTopic;
    private final String balancesTopic;

    public BalanceTopology(@Value("${app.topic.payments}") String paymentsTopic,
            @Value("${app.topic.balances}") String balancesTopic) {
        this.paymentsTopic = paymentsTopic;
        this.balancesTopic = balancesTopic;
    }

    @Autowired
    public void build(StreamsBuilder builder) {
        Serde<String> stringSerde = Serdes.String();
        Serde<Payment> paymentSerde = new JsonSerde<>(Payment.class).ignoreTypeHeaders().noTypeInfo();
        Serde<Balance> balanceSerde = new JsonSerde<>(Balance.class).ignoreTypeHeaders().noTypeInfo();

        KTable<String, Balance> balances = builder
                .stream(paymentsTopic, Consumed.with(stringSerde, paymentSerde))
                .filter((key, payment) -> {
                    boolean valid = payment != null && payment.isValid();
                    if (!valid) {
                        log.warn("Pago invalido omitido");
                    }
                    return valid;
                })
                .groupBy((key, payment) -> payment.cardId(), Grouped.with(stringSerde, paymentSerde))
                .aggregate(
                        Balance::empty,
                        (cardId, payment, balance) -> balance.apply(payment),
                        Materialized.<String, Balance, KeyValueStore<Bytes, byte[]>>as(STORE)
                                .withKeySerde(stringSerde)
                                .withValueSerde(balanceSerde));

        balances.toStream().to(balancesTopic, Produced.with(stringSerde, balanceSerde));
    }
}
