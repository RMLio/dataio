package be.ugent.idlab.knows.dataio.access;

import java.io.IOException;

/**
 * The messages of an open {@link MessageAccess}, one at a time.
 */
public interface MessageStream extends AutoCloseable {

    /**
     * Waits for the next message.
     *
     * @return the bytes of the next message,
     * or null once the source has ended or the stream is closed
     * @throws IOException          when reading from the source fails
     * @throws InterruptedException when the waiting thread is interrupted
     */
    byte[] next() throws IOException, InterruptedException;

    /**
     * Releases the connection.
     * Another thread may call it to stop a waiting {@link #next()}, which then returns null.
     */
    @Override
    void close();
}
