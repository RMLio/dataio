package be.ugent.idlab.knows.dataio.iterators.csvw;


import be.ugent.idlab.knows.dataio.utils.NewCSVNullInjector;
import org.simpleflatmapper.lightningcsv.CsvParser;

import java.io.Serial;
import java.io.Serializable;
import java.nio.charset.Charset;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;

/**
 * Class representing a configuration for parsing of CSVW files.
 * Use {@link CSVWConfigurationBuilder#build()} for creating this class.<br>
 * In the current implementation, we support:
 * <ul>
 * <li> custom delimiter, ',' by default </li>
 * <li> custom escape character, '"' by default </li>
 * <li> trimming whitespace off of the values, "false" by default </li>
 * <li> custom quote characters, '"' by default </li>
 * <li> custom comment prefix, "#" by default </li>
 * <li> skipping the header, "false" by default </li>
 * <li> custom header, by default an empty list </li>
 * <li> a collection of null fields: by default empty </li>
 * <li> rejecting a row whose field count differs from the header's, "false" by default </li>
 * </ul>
 * As such, the default configuration parses regular CSV files.
 */
public final class CSVWConfiguration implements Serializable {
    @Serial
    private static final long serialVersionUID = -5750213407136895070L;
    public static CSVWConfiguration DEFAULT = CSVWConfiguration.builder().build();
    private final char delimiter;
    private final char escapeCharacter;
    private final String trim;
    private final char quoteCharacter;
    private final boolean skipHeader;
    private final String commentPrefix;
    private final List<String> header;
    private final Collection<String> nulls;
    private final String encoding;
    private final boolean strictRowLength;

    CSVWConfiguration(char delimiter, char escapeCharacter, String trim, char quoteCharacter, boolean skipHeader, String commentPrefix, List<String> header, Collection<String> nulls, Charset encoding, boolean strictRowLength) {
        // opencsv parser options
        this.delimiter = delimiter;
        this.escapeCharacter = escapeCharacter;
        this.quoteCharacter = quoteCharacter;

        // rest of the dialect that need to be built and checked by hand
        this.trim = trim;
        this.skipHeader = skipHeader;
        this.commentPrefix = commentPrefix;
        this.header = header;

        Collection<String> nullValues = new HashSet<>(nulls);
        nullValues.add(NewCSVNullInjector.NULL_VALUE); // add our special null value

        this.nulls = nullValues;
        this.encoding = encoding.name();
        this.strictRowLength = strictRowLength;
    }

    public static CSVWConfigurationBuilder builder() {
        return new CSVWConfigurationBuilder();
    }

    public char getDelimiter() {
        return delimiter;
    }

    public char getEscapeCharacter() {
        return escapeCharacter;
    }

    public String getTrim() {
        return trim;
    }

    public char getQuoteCharacter() {
        return quoteCharacter;
    }

    public boolean isSkipHeader() {
        return skipHeader;
    }

    public String getCommentPrefix() {
        return commentPrefix;
    }

    public List<String> getHeader() {
        return header;
    }

    /**
     * Tells whether a row whose field count differs from the header's is an {@link be.ugent.idlab.knows.dataio.exceptions.UnequalHeaderRowLengthException},
     * as RFC 4180 has every line contain the same number of fields; otherwise a missing field is null and an extra one is ignored.
     *
     * @return {@code true} if such a row is rejected
     */
    public boolean isStrictRowLength() {
        return strictRowLength;
    }

    public Collection<String> getNulls() {
        return this.nulls;
    }

    public Charset getEncoding() {
        return Charset.forName(encoding);
    }

    public CsvParser.DSL getSFMParser(int bufferSize) {
        return CsvParser
                .separator(this.delimiter)
                .escape(this.escapeCharacter)
                .quote(this.quoteCharacter)
                .bufferSize(bufferSize);
    }
}
