package be.ugent.idlab.knows.dataio.access;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.Serial;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.LinkedBlockingQueue;

/**
 * Access to the messages of a WebSocket endpoint, one message per complete text or binary WebSocket message.
 * A text message is given as its UTF-8 bytes.
 * The stream ends when the server closes the connection;
 * after a connection error, {@link MessageStream#next()} throws it once the received messages are read.
 */
public class WebSocketMessageAccess implements MessageAccess {
    @Serial
    private static final long serialVersionUID = -5513290385127743091L;
    private static final Logger log = LoggerFactory.getLogger(WebSocketMessageAccess.class);
    private static final HttpClient CLIENT = HttpClient.newHttpClient();

    private final String uri;
    private final Map<String, String> headers;

    /**
     * Creates an access to a WebSocket endpoint.
     *
     * @param uri     the WebSocket URI ({@code ws://} or {@code wss://})
     * @param headers the headers to include in the opening handshake
     */
    public WebSocketMessageAccess(String uri, Map<String, String> headers) {
        this.uri = uri;
        this.headers = Map.copyOf(headers);
    }

    @Override
    public MessageStream open() throws IOException {
        WebSocketMessageStream stream = new WebSocketMessageStream();
        WebSocket.Builder builder = CLIENT.newWebSocketBuilder();
        headers.forEach(builder::header);
        try {
            stream.webSocket = builder.buildAsync(URI.create(uri), stream).join();
        } catch (CompletionException e) {
            throw new IOException("Cannot connect to WebSocket " + uri, e.getCause());
        }
        return stream;
    }

    @Override
    public String getAccessPath() {
        return uri;
    }

    /**
     * Queues the complete messages that the WebSocket listener receives.
     * An empty array in the queue marks the end of the stream,
     * which a connection error ends with that error.
     */
    private final class WebSocketMessageStream implements MessageStream, WebSocket.Listener {
        private static final byte[] END = new byte[0];

        private final BlockingQueue<byte[]> queue = new LinkedBlockingQueue<>();
        private final StringBuilder text = new StringBuilder();
        private final ByteArrayOutputStream binary = new ByteArrayOutputStream();
        private volatile WebSocket webSocket;
        private volatile boolean ended;
        private volatile boolean closed;
        private volatile Throwable error;

        @Override
        public byte[] next() throws IOException, InterruptedException {
            if (!ended) {
                byte[] message = queue.take();
                if (message != END) {
                    return message;
                }
                ended = true;
                queue.add(END);
            }
            if (error != null) {
                throw new IOException("WebSocket error on " + uri, error);
            }
            return null;
        }

        @Override
        public void close() {
            closed = true;
            queue.add(END);
            if (webSocket != null) {
                webSocket.abort();
            }
        }

        @Override
        public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
            text.append(data);
            if (last) {
                queue.add(text.toString().getBytes(StandardCharsets.UTF_8));
                text.setLength(0);
            }
            return WebSocket.Listener.super.onText(webSocket, data, last);
        }

        @Override
        public CompletionStage<?> onBinary(WebSocket webSocket, ByteBuffer data, boolean last) {
            byte[] bytes = new byte[data.remaining()];
            data.get(bytes);
            binary.writeBytes(bytes);
            if (last) {
                queue.add(binary.toByteArray());
                binary.reset();
            }
            return WebSocket.Listener.super.onBinary(webSocket, data, last);
        }

        @Override
        public CompletionStage<?> onClose(WebSocket webSocket, int statusCode, String reason) {
            log.debug("WebSocket closed: {} code={} reason={}", uri, statusCode, reason);
            queue.add(END);
            return WebSocket.Listener.super.onClose(webSocket, statusCode, reason);
        }

        @Override
        public void onError(WebSocket webSocket, Throwable error) {
            log.debug("WebSocket error on {}: {}", uri, error.getMessage());
            if (!closed) {
                this.error = error;
            }
            queue.add(END);
        }
    }
}
