package be.ugent.idlab.knows.dataio.access;

import be.ugent.idlab.knows.dataio.compression.Compression;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class FileStreamsTest {

    private static final class TrackedStream extends ByteArrayInputStream {
        private boolean closed;

        private TrackedStream(byte[] data) {
            super(data);
        }

        @Override
        public void close() throws IOException {
            closed = true;
            super.close();
        }
    }

    @Test
    public void theRawStreamIsClosedWhenDecompressionFails() {
        TrackedStream raw = new TrackedStream("[1]".getBytes(StandardCharsets.UTF_8));
        assertThrows(IOException.class, () -> FileStreams.utf8Content(raw, Compression.GZip, StandardCharsets.UTF_8));
        assertTrue(raw.closed);
    }

    @Test
    public void aUTF16StreamIsGivenInUTF8WithoutByteOrderMark() throws IOException {
        byte[] utf16 = "\uFEFFZo\u00eb".getBytes(StandardCharsets.UTF_16LE);
        try (InputStream in = FileStreams.utf8Content(new ByteArrayInputStream(utf16), Compression.None, StandardCharsets.UTF_16LE)) {
            assertArrayEquals("Zo\u00eb".getBytes(StandardCharsets.UTF_8), in.readAllBytes());
        }
    }
}
