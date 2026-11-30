package be.ugent.idlab.knows.dataio.access;

import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.KafkaException;
import org.apache.kafka.common.errors.WakeupException;
import org.apache.kafka.common.serialization.ByteArrayDeserializer;

import java.io.IOException;
import java.io.Serial;
import java.time.Duration;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Access to the messages of a Kafka topic.
 * The consumer reads the topic from its earliest offset when its group has no committed offset,
 * so messages published before it starts are read too,
 * and commits its offsets automatically.
 */
public class KafkaMessageAccess implements MessageAccess {
    @Serial
    private static final long serialVersionUID = 6203942481927340165L;

    private final String bootstrapServers;
    private final String topic;
    private final String groupId;
    private final Map<String, String> properties;

    /**
     * Creates an access to a Kafka topic.
     *
     * @param bootstrapServers the Kafka servers to connect to, as {@code host:port[,host:port...]}
     * @param topic            the topic to read
     * @param groupId          the consumer group, or null for a random one
     * @param properties       extra consumer properties, which override the defaults
     */
    public KafkaMessageAccess(String bootstrapServers, String topic, String groupId, Map<String, String> properties) {
        this.bootstrapServers = bootstrapServers;
        this.topic = topic;
        this.groupId = groupId;
        this.properties = Map.copyOf(properties);
    }

    @Override
    public MessageStream open() {
        Properties config = new Properties();
        config.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        config.put(ConsumerConfig.GROUP_ID_CONFIG, groupId == null ? "dataio-" + UUID.randomUUID() : groupId);
        config.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        config.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, "true");
        config.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, ByteArrayDeserializer.class.getName());
        config.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, ByteArrayDeserializer.class.getName());
        config.putAll(properties);
        KafkaConsumer<byte[], byte[]> consumer = new KafkaConsumer<>(config);
        consumer.subscribe(List.of(topic));
        return new KafkaMessageStream(consumer);
    }

    @Override
    public String getAccessPath() {
        return bootstrapServers + "/" + topic;
    }

    /**
     * The polled messages of a consumer.
     * A KafkaConsumer belongs to one thread,
     * so close() wakes a waiting next() and leaves closing the consumer to the thread that holds it.
     */
    private static final class KafkaMessageStream implements MessageStream {
        private static final Duration POLL_TIMEOUT = Duration.ofSeconds(1);

        private final KafkaConsumer<byte[], byte[]> consumer;
        private final ReentrantLock lock = new ReentrantLock();
        private Iterator<ConsumerRecord<byte[], byte[]>> polled = Collections.emptyIterator();
        private volatile boolean closed;
        private boolean consumerClosed;

        private KafkaMessageStream(KafkaConsumer<byte[], byte[]> consumer) {
            this.consumer = consumer;
        }

        @Override
        public byte[] next() throws IOException {
            lock.lock();
            try {
                while (!closed) {
                    while (polled.hasNext()) {
                        byte[] value = polled.next().value();
                        if (value != null) {
                            return value;
                        }
                    }
                    polled = consumer.poll(POLL_TIMEOUT).iterator();
                }
            } catch (WakeupException e) {
                // close() woke the waiting poll
            } catch (KafkaException e) {
                throw new IOException(e);
            } finally {
                if (closed) {
                    closeConsumer();
                }
                lock.unlock();
            }
            return null;
        }

        @Override
        public void close() {
            closed = true;
            consumer.wakeup();
            if (lock.tryLock()) {
                try {
                    closeConsumer();
                } finally {
                    lock.unlock();
                }
            }
        }

        private void closeConsumer() {
            if (!consumerClosed) {
                consumerClosed = true;
                consumer.close();
            }
        }
    }
}
