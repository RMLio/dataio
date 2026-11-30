package be.ugent.idlab.knows.dataio.utils;

import net.snowflake.client.jdbc.internal.google.api.client.http.HttpResponseException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.ServerSocket;
import java.net.URL;
import java.net.URLEncoder;
import java.net.http.HttpConnectTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Map;

/**
 * General static utility functions
 */
public class Utils {

    private static final Logger logger = LoggerFactory.getLogger(Utils.class);

    public static InputStream getInputStreamFromURL(URL url, String contentType) throws IOException {
        return getInputStreamFromURL(url, contentType, Collections.emptyMap());
    }

    /** The most redirects that {@link #getInputStreamFromURL(URL, String, Map)} follows. */
    private static final int MAX_REDIRECTS = 5;

    /**
     * Opens a URL with an HTTP GET.
     * It follows redirects itself, also from http to https,
     * which HttpURLConnection leaves to its caller.
     * It refuses a redirect to a URL that is not http(s) and one from https to http,
     * and sends {@code headers} to the original host only.
     *
     * @param url         the URL
     * @param contentType the media type to accept
     * @param headers     the request headers
     * @return the body of the response
     * @throws IOException when the URL can't be read, redirects more than five times,
     *                     or redirects to a URL it refuses
     */
    public static InputStream getInputStreamFromURL(URL url, String contentType, Map<String, String> headers) throws IOException {
        checkHttp(url);
        String host = url.getHost();
        for (int redirects = 0; redirects <= MAX_REDIRECTS; redirects++) {
            if (!url.getHost().equalsIgnoreCase(host)) {
                // the caller's headers, such as Authorization or Cookie, are meant for the original host
                headers = Collections.emptyMap();
            }
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setInstanceFollowRedirects(false);
            connection.setRequestMethod("GET");
            if (contentType != null && !contentType.isEmpty()) {
                connection.setRequestProperty("Accept", contentType);
            }
            // Set encoding if not set before
            if (!headers.containsKey("charset")) {
                connection.setRequestProperty("charset", "utf-8");
            }
            // Apply all headers
            headers.forEach((name, value) -> {
                logger.debug("{}: {}", name, value);
                connection.setRequestProperty(name, value);
            });
            logger.debug("trying to connect");
            connection.connect();
            int status = connection.getResponseCode();
            if (status == 401) throw new IOException("HTTP 401: Not Authenticated");
            String location = connection.getHeaderField("Location");
            if (status >= 300 && status < 400 && location != null) {
                connection.disconnect();
                URL target = new URL(url, location);
                checkHttp(target);
                if (url.getProtocol().equalsIgnoreCase("https") && target.getProtocol().equalsIgnoreCase("http")) {
                    throw new IOException("refused redirect from " + url + " to " + target + ": a downgrade from https to http");
                }
                url = target;
                continue;
            }
            logger.debug("getting inputstream");
            return connection.getInputStream();
        }
        throw new IOException("more than " + MAX_REDIRECTS + " redirects from " + url);
    }

    private static void checkHttp(URL url) throws IOException {
        String protocol = url.getProtocol().toLowerCase();
        if (!protocol.equals("http") && !protocol.equals("https")) {
            throw new IOException("refused URL " + url + ": only http and https are read");
        }
    }

    public static String getURLParamsString(Map<String, String> params) {
        StringBuilder result = new StringBuilder();

        for (Map.Entry<String, String> entry : params.entrySet()) {
            result.append(URLEncoder.encode(entry.getKey(), StandardCharsets.UTF_8));
            result.append("=");
            result.append(URLEncoder.encode(entry.getValue(), StandardCharsets.UTF_8));
            result.append("&");
        }

        String resultString = result.toString();
        return !resultString.isEmpty()
                ? resultString.substring(0, resultString.length() - 1) // remove final '&'
                : resultString;
    }

    public static String hashCode(String s) {
        int hash = 0;
        for (int i = 0; i < s.toCharArray().length; i++) {
            hash += s.toCharArray()[i] * 31 ^ (s.toCharArray().length - 1 - i);
        }
        return Integer.toString(Math.abs(hash));
    }

    public static int getHashOfString(String str) {
        int hash = 7;

        for (int i = 0; i < str.length(); i++) {
            hash = hash * 31 + str.charAt(i);
        }

        return hash;
    }

    public static int getFreePortNumber() throws IOException {
        ServerSocket temp = new ServerSocket(0);
        temp.setReuseAddress(true);
        int portNumber = temp.getLocalPort();
        temp.close();
        return portNumber;
    }
}
