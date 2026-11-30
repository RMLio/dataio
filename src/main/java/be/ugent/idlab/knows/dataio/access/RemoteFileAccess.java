package be.ugent.idlab.knows.dataio.access;

import be.ugent.idlab.knows.dataio.compression.Compression;

import java.io.IOException;
import java.io.InputStream;
import java.io.Serial;
import java.net.MalformedURLException;
import java.net.URL;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import static be.ugent.idlab.knows.dataio.utils.Utils.getHashOfString;
import static be.ugent.idlab.knows.dataio.utils.Utils.getInputStreamFromURL;

/**
 * This class represents access to a remote file.
 */
public class RemoteFileAccess implements Access {

    @Serial
    private static final long serialVersionUID = 2378460951243870113L;
    private final String location;
    private final String contentType;
    private final String encoding;
    private final Compression compression;

    public RemoteFileAccess(String location) {
        this(location, "");
    }

    /**
     * This constructor of RemoteFileAccess taking location and content type as arguments.
     *
     * @param location    the location of the remote file.
     * @param contentType the content type of the remote file.
     */
    public RemoteFileAccess(String location, String contentType) {
        this(location, contentType, StandardCharsets.UTF_8, Compression.None);
    }

    /**
     * Creates an access to a remote file with an encoding and compression.
     *
     * @param location    the location of the remote file.
     * @param contentType the content type of the remote file.
     * @param encoding    the encoding of the remote file.
     * @param compression the compression of the remote file.
     */
    public RemoteFileAccess(String location, String contentType, Charset encoding, Compression compression) {
        this.location = location;
        this.contentType = contentType;
        this.encoding = encoding.name();
        this.compression = compression;
    }

    /**
     * Gives the content of the remote file in UTF-8,
     * decompressed and transcoded from the file's encoding.
     *
     * @return the content of the remote file
     * @throws IOException when the file cannot be read
     */
    @Override
    public InputStream getInputStream() throws IOException {
        return FileStreams.utf8Content(getInputStreamFromURL(new URL(location), contentType), compression, getEncoding());
    }

    /**
     * Gives the encoding of the remote file.
     *
     * @return the encoding
     */
    public Charset getEncoding() {
        return Charset.forName(encoding);
    }

    /**
     * This method returns the datatypes of the file.
     * This method always returns null, because the datatypes can't be determined from a remote file for the moment.
     *
     * @return the datatypes of the file.
     */
    @Override
    public Map<String, String> getDataTypes() {
        return Map.of();
    }

    @Override
    public boolean equals(Object o) {
        if (o instanceof RemoteFileAccess access) {
            return location.equals(access.getLocation()) && contentType.equals(access.getContentType())
                    && encoding.equals(access.encoding) && compression == access.compression;
        } else {
            return false;
        }
    }

    @Override
    public int hashCode() {
        return getHashOfString(getLocation() + getContentType() + encoding + compression);
    }

    /**
     * The method returns the location of the remote file.
     *
     * @return the location.
     */
    public String getLocation() {
        return location;
    }

    /**
     * This method returns the content type of the remote file.
     *
     * @return the content type.
     */
    public String getContentType() {
        return contentType;
    }

    /**
     * Path to the resource the Access represents, be it the URL, remote address, filepath...
     */
    @Override
    public String getAccessPath() {
        return this.location;
    }
}
