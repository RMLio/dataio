package be.ugent.idlab.knows.dataio.access;

import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

@Tag("docker")
@Testcontainers(disabledWithoutDocker = true)
public class KafkaMessageAccessTest {

    @Container
    private static final KafkaContainer KAFKA = new KafkaContainer("apache/kafka:3.9.1");

    @Test
    public void testReadsMessagesPublishedBeforeOpening() throws Exception {
        String topic = "people";
        Map<String, Object> config = Map.of(
                ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers(),
                ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, ByteArraySerializer.class,
                ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, ByteArraySerializer.class);
        byte[] first = "{\"name\": \"Venus\"}".getBytes(StandardCharsets.UTF_8);
        byte[] second = "{\"name\": \"Mars\"}".getBytes(StandardCharsets.UTF_8);
        try (KafkaProducer<byte[], byte[]> producer = new KafkaProducer<>(config)) {
            producer.send(new ProducerRecord<>(topic, first)).get();
            producer.send(new ProducerRecord<>(topic, null)).get(); // a tombstone, which is skipped
            producer.send(new ProducerRecord<>(topic, second)).get();
        }

        MessageAccess access = new KafkaMessageAccess(KAFKA.getBootstrapServers(), topic, null, Map.of());
        try (MessageStream stream = access.open()) {
            assertArrayEquals(first, stream.next());
            assertArrayEquals(second, stream.next());

            Thread closer = new Thread(stream::close);
            closer.start();
            assertNull(stream.next());
            closer.join();
        }
    }
}
