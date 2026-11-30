package be.ugent.idlab.knows.dataio.access;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import be.ugent.idlab.knows.dataio.compression.Compression;
import be.ugent.idlab.knows.dataio.utils.Utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * A remote file is read through its redirects,
 * as a w3id.org IRI redirects from http to https.
 */
public class RemoteFileAccessTest {

    private HttpServer server;

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/old", exchange -> {
            exchange.getResponseHeaders().add("Location", "/new");
            exchange.sendResponseHeaders(301, -1);
            exchange.close();
        });
        server.createContext("/file", exchange -> {
            exchange.getResponseHeaders().add("Location", "file:///etc/passwd");
            exchange.sendResponseHeaders(302, -1);
            exchange.close();
        });
        server.createContext("/elsewhere", exchange -> {
            exchange.getResponseHeaders().add("Location",
                    "http://127.0.0.1:" + server.getAddress().getPort() + "/authorization");
            exchange.sendResponseHeaders(302, -1);
            exchange.close();
        });
        server.createContext("/here", exchange -> {
            exchange.getResponseHeaders().add("Location", "/authorization");
            exchange.sendResponseHeaders(302, -1);
            exchange.close();
        });
        server.createContext("/authorization", exchange -> {
            String authorization = String.valueOf(exchange.getRequestHeaders().getFirst("Authorization"));
            byte[] body = authorization.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(body);
            }
        });
        server.createContext("/new", exchange -> {
            byte[] body = "[1]".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(body);
            }
        });
        server.start();
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    @Test
    void aRedirectIsFollowed() throws Exception {
        String url = "http://localhost:" + server.getAddress().getPort() + "/old";
        try (InputStream in = new RemoteFileAccess(url, "application/json").getInputStream()) {
            assertEquals("[1]", new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
    }

    private String read(String host, String path) throws IOException {
        URL url = new URL("http://" + host + ":" + server.getAddress().getPort() + path);
        try (InputStream in = Utils.getInputStreamFromURL(url, "text/plain", Map.of("Authorization", "secret"))) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void aRedirectToAnotherSchemeIsRefused() {
        assertThrows(IOException.class, () -> read("localhost", "/file"));
    }

    @Test
    void theHeadersGoToTheOriginalHostOnly() throws Exception {
        assertEquals("secret", read("localhost", "/here"));
        assertEquals("null", read("localhost", "/elsewhere"));
    }

    @Test
    void theEncodingAndCompressionTakePartInEquality() {
        String url = "http://localhost/data.json";
        RemoteFileAccess plain = new RemoteFileAccess(url, "application/json");
        assertEquals(plain, new RemoteFileAccess(url, "application/json", StandardCharsets.UTF_8, Compression.None));
        assertEquals(plain.hashCode(), new RemoteFileAccess(url, "application/json", StandardCharsets.UTF_8, Compression.None).hashCode());
        assertNotEquals(plain, new RemoteFileAccess(url, "application/json", StandardCharsets.UTF_16, Compression.None));
        assertNotEquals(plain, new RemoteFileAccess(url, "application/json", StandardCharsets.UTF_8, Compression.GZip));
    }
}
