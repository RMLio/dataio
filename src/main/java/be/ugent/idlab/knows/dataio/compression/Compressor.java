package be.ugent.idlab.knows.dataio.compression;

import org.apache.tools.tar.TarEntry;
import org.apache.tools.tar.TarOutputStream;
import org.tukaani.xz.LZMA2Options;
import org.tukaani.xz.XZOutputStream;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.zip.GZIPOutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class Compressor {

    private final Compression compression;
    private final String compressedFileName;

    /**
     * Creates a new compressor.
     * @param compression           The type of compression.
     * @param compressedFileName    The name of the file entry to write in a zip or tar archive.
     */
    public Compressor(Compression compression, String compressedFileName) {
        this.compression = compression;
        this.compressedFileName = compressedFileName;
    }

    /**
     * Creates a new compressor.
     * @param compression           The type of compression.
     */
    public Compressor(Compression compression) {
        this(compression, null);
    }

    /**
     * Wraps the given OutputStream in a new compressed OutputStream, using the compression method set
     * in the constructor.
     * @param outputStream  The outputstream to compress.
     * @return              The wrapped outputstream, with compression.
     * @throws IOException
     */
    public OutputStream compress(OutputStream outputStream) throws IOException {
        return switch (this.compression) {
            case None -> outputStream;
            case GZip -> gzip(outputStream);
            case Zip -> zip(outputStream);
            case XZ -> xz(outputStream);
            case Tar -> tar(outputStream);
            case TarGZ -> tar(gzip(outputStream));
            case TarXZ -> tar(xz(outputStream));
        };
    }

    private OutputStream zip(OutputStream outputStream) throws IOException {
        if (compressedFileName == null) {
            throw new IOException("No name given for the archive entry. Please construct a Compressor with a non-null compressedFileName parameter.");
        }
        ZipOutputStream zip = new ZipOutputStream(outputStream);
        zip.putNextEntry(new ZipEntry(this.compressedFileName));
        return zip;
    }

    /**
     * A tar entry states its size before its content,
     * so the content is kept in memory and written as the one entry of the archive on close.
     */
    private OutputStream tar(OutputStream archive) throws IOException {
        if (compressedFileName == null) {
            throw new IOException("No name given for the archive entry. Please construct a Compressor with a non-null compressedFileName parameter.");
        }
        return new ByteArrayOutputStream() {
            private boolean closed;

            @Override
            public void close() throws IOException {
                if (closed) {
                    return;
                }
                closed = true;
                try (TarOutputStream tar = new TarOutputStream(archive)) {
                    // POSIX headers name entries longer than the 100 bytes of a plain tar header
                    tar.setLongFileMode(TarOutputStream.LONGFILE_POSIX);
                    TarEntry entry = new TarEntry(compressedFileName);
                    entry.setSize(size());
                    tar.putNextEntry(entry);
                    writeTo(tar);
                    tar.closeEntry();
                }
            }
        };
    }

    private OutputStream gzip(OutputStream outputStream) throws IOException {
        return new GZIPOutputStream(outputStream);
    }

    private OutputStream xz(OutputStream outputStream) throws IOException {
        return new XZOutputStream(outputStream, new LZMA2Options());
    }
}
