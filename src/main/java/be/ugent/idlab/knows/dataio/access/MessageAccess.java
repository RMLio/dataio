package be.ugent.idlab.knows.dataio.access;

import java.io.IOException;
import java.io.Serializable;

/**
 * Access to an unbounded source of messages, such as a Kafka topic or a WebSocket.
 * Each message is a document of its own,
 * which the consumer parses with a format iterator,
 * e.g. {@code new JSONSourceIterator(new VirtualAccess(bytes), iterator)}.
 */
public interface MessageAccess extends Serializable {

    /**
     * Connects to the source.
     *
     * @return the stream of the source's messages
     * @throws IOException when the connection fails
     */
    MessageStream open() throws IOException;

    /**
     * Gives the location of the source.
     *
     * @return the location of the source, such as its URI or topic
     */
    String getAccessPath();
}
