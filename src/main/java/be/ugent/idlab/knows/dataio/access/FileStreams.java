package be.ugent.idlab.knows.dataio.access;

import be.ugent.idlab.knows.dataio.compression.Compression;
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream;
import org.apache.commons.io.input.BOMInputStream;
import org.apache.commons.io.input.ReaderInputStream;
import org.tukaani.xz.XZInputStream;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PushbackReader;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.zip.GZIPInputStream;
import java.util.zip.ZipInputStream;

/**
 * Turns the raw bytes of a file into its content in UTF-8:
 * decompressed, without byte order mark, and transcoded from the file's encoding.
 */
final class FileStreams {

    private FileStreams() {
    }

    /**
     * Gives the content of a raw file stream in UTF-8.
     * A UTF-8 file is given byte for byte, without its byte order mark;
     * a file in another encoding is decoded and re-encoded as it is read.
     *
     * @param raw         the raw bytes of the file
     * @param compression the compression of the file
     * @param encoding    the encoding of the file
     * @return the content of the file in UTF-8
     * @throws IOException when the compressed stream cannot be opened;
     *                     {@code raw} is closed then
     */
    static InputStream utf8Content(InputStream raw, Compression compression, Charset encoding) throws IOException {
        try {
            InputStream content = BOMInputStream.builder()
                    .setInputStream(decompress(raw, compression))
                    .get();
            if (StandardCharsets.UTF_8.equals(encoding)) {
                return content;
            }
            return ReaderInputStream.builder()
                    .setReader(withoutByteOrderMark(new InputStreamReader(content, encoding)))
                    .setCharset(StandardCharsets.UTF_8)
                    .get();
        } catch (IOException | RuntimeException e) {
            try {
                raw.close();
            } catch (IOException closing) {
                e.addSuppressed(closing);
            }
            throw e;
        }
    }

    // a decoder for UTF-16BE or UTF-16LE keeps the byte order mark as a character
    private static PushbackReader withoutByteOrderMark(InputStreamReader reader) throws IOException {
        PushbackReader pushback = new PushbackReader(reader);
        int first = pushback.read();
        if (first != -1 && first != '\uFEFF') {
            pushback.unread(first);
        }
        return pushback;
    }

    private static InputStream decompress(InputStream in, Compression compression) throws IOException {
        return switch (compression) {
            case None -> in;
            case GZip -> new GZIPInputStream(in);
            case Zip -> firstEntry(new ZipInputStream(in));
            case XZ -> new XZInputStream(in);
            case Tar -> firstEntry(new TarArchiveInputStream(in));
            case TarXZ -> firstEntry(new TarArchiveInputStream(new XZInputStream(in)));
            case TarGZ -> firstEntry(new TarArchiveInputStream(new GZIPInputStream(in)));
        };
    }

    // the file to read is the first entry of the archive
    private static InputStream firstEntry(ZipInputStream zip) throws IOException {
        zip.getNextEntry();
        return zip;
    }

    private static InputStream firstEntry(TarArchiveInputStream tar) throws IOException {
        tar.getNextEntry();
        return tar;
    }
}
