package be.ugent.idlab.knows.dataio.export;

import be.ugent.idlab.knows.dataio.compression.Compression;
import be.ugent.idlab.knows.dataio.compression.Compressor;

import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

/**
 * A class to handle writing to file.
 */
public class FileExport implements Export {

    private final String filePath;
    private final Compression compression;
    private final String compressedFileName;


    /**
     * Creates an instance with a given file path without applying compression.
     * @param filePath              The path to the output file.
     */
    public FileExport(String filePath) {
        this(filePath, Compression.None);
    }

    /**
     * Creates an instance with a given file path and compression configuration.
     * The entry of a zip or tar archive is named after the file, without its archive extension,
     * so {@code dump.nq.zip} holds {@code dump.nq}.
     * @param filePath              The path to the output file.
     * @param compression           The type of compression to apply.
     */
    public FileExport(String filePath, Compression compression) {
        this(filePath, compression, archives(compression) ? entryName(filePath) : null);
    }

    /**
     * Creates an instance with a given file path and compression configuration.
     * @param filePath              The path to the output file.
     * @param compression           The type of compression to apply.
     * @param compressedFileName    The name of the file entry in an archive.
     */
    public FileExport(String filePath, Compression compression, String compressedFileName) {
        this.filePath = filePath;
        this.compression = compression;
        this.compressedFileName = compressedFileName;
    }

    private static boolean archives(Compression compression) {
        return compression == Compression.Zip || compression == Compression.Tar
                || compression == Compression.TarGZ || compression == Compression.TarXZ;
    }

    /**
     * Gives the name of the entry that an archive at a path holds: its file name without the archive extension, such
     * as {@code dump.nq} for {@code out/dump.nq.zip}. A writer that writes the archive elsewhere first, to move it
     * into place once complete, names the entry after the final path with it.
     *
     * @param filePath the path of the archive
     * @return the name of its entry
     */
    public static String entryName(String filePath) {
        Path file = Path.of(filePath).getFileName();
        String name = file == null ? filePath : file.toString();
        for (String extension : List.of(".tar.gz", ".tgz", ".tar.xz", ".tar", ".zip")) {
            if (name.toLowerCase(Locale.ROOT).endsWith(extension) && name.length() > extension.length()) {
                return name.substring(0, name.length() - extension.length());
            }
        }
        return name;
    }

    @Override
    public OutputStream getOutputStream() throws Exception {
        OutputStream out = new FileOutputStream(filePath);
        try {
            return new Compressor(this.compression, this.compressedFileName).compress(out);
        } catch (IOException e) {
            out.close();
            throw e;
        }
    }
}
