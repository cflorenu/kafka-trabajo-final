package com.example.payments;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.Properties;

import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.apache.kafka.streams.StreamsBuilder;
import org.apache.kafka.streams.StreamsConfig;
import org.apache.kafka.streams.TestInputTopic;
import org.apache.kafka.streams.TestOutputTopic;
import org.apache.kafka.streams.TopologyTestDriver;
import org.apache.kafka.streams.errors.LogAndContinueExceptionHandler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class BalanceTopologyTest {

    @TempDir
    Path stateDir;

    private TopologyTestDriver driver;
    private TestInputTopic<String, String> payments;
    private TestOutputTopic<String, String> balances;

    @BeforeEach
    void setUp() {
        StreamsBuilder builder = new StreamsBuilder();
        new BalanceTopology("payments", "balances").build(builder);

        Properties props = new Properties();
        props.put(StreamsConfig.APPLICATION_ID_CONFIG, "test");
        props.put(StreamsConfig.BOOTSTRAP_SERVERS_CONFIG, "unused:9092");
        props.put(StreamsConfig.STATE_DIR_CONFIG, stateDir.toString());
        props.put(StreamsConfig.DEFAULT_DESERIALIZATION_EXCEPTION_HANDLER_CLASS_CONFIG, LogAndContinueExceptionHandler.class);

        driver = new TopologyTestDriver(builder.build(), props);
        payments = driver.createInputTopic("payments", new StringSerializer(), new StringSerializer());
        balances = driver.createOutputTopic("balances", new StringDeserializer(), new StringDeserializer());
    }

    @AfterEach
    void tearDown() {
        driver.close();
    }

    @Test
    void sumaAbonosYRestaConsumosPorTarjeta() {
        pay("12345678", "100.00", "A");
        pay("11223344", "10.00", "A");
        pay("12345678", "30.00", "C");

        assertThat(total("12345678")).isEqualTo(new BigDecimal("70.00"));
        assertThat(total("11223344")).isEqualTo(new BigDecimal("10.00"));
    }

    @Test
    void conservaLosDecimalesExactos() {
        pay("1", "0.10", "A");
        pay("1", "0.20", "A");
        assertThat(total("1")).isEqualTo(new BigDecimal("0.30"));
    }

    @Test
    void elSaldoPuedeSerNegativo() {
        pay("1", "50.00", "C");
        assertThat(total("1")).isEqualTo(new BigDecimal("-50.00"));
    }

    @Test
    void omiteMensajesInvalidosYSigueProcesando() {
        payments.pipeInput("1", "no es json");
        pay("1", "10.00", "X");
        payments.pipeInput("1", "{\"card_id\":\"1\",\"type\":\"A\"}");
        pay("1", "5.00", "A");
        assertThat(total("1")).isEqualTo(new BigDecimal("5.00"));
    }

    @Test
    void publicaElSaldoEnElTopicoDeSalida() {
        pay("12345678", "100.00", "A");
        var record = balances.readKeyValue();
        assertThat(record.key).isEqualTo("12345678");
        assertThat(record.value).isEqualTo("{\"card_id\":\"12345678\",\"total\":100.00}");
    }

    private void pay(String cardId, String amount, String type) {
        // Sin clave: comprueba que se agrupa por el card_id del mensaje.
        payments.pipeInput("{\"timestamp\":123123123,\"card_id\":\"%s\",\"amount\":%s,\"type\":\"%s\"}"
                .formatted(cardId, amount, type));
    }

    private BigDecimal total(String cardId) {
        return driver.<String, Balance>getKeyValueStore(BalanceTopology.STORE).get(cardId).total();
    }
}
