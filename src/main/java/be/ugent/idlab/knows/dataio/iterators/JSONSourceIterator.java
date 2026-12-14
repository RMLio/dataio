package be.ugent.idlab.knows.dataio.iterators;

import be.ugent.idlab.knows.dataio.access.Access;
import be.ugent.idlab.knows.dataio.access.VirtualAccess;
import be.ugent.idlab.knows.dataio.record.JSONRecord;
import be.ugent.idlab.knows.dataio.record.Record;
import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.core.util.JsonParserDelegate;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ValueNode;
import com.jayway.jsonpath.Configuration;
import org.jsfr.json.JsonSurfer;
import org.jsfr.json.JsonSurferJackson;
import org.jsfr.json.ResumableParser;
import org.jsfr.json.SurfingConfiguration;

import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.TransformerException;
import java.io.IOException;
import java.io.InputStream;
import java.io.ObjectInputStream;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.sql.SQLException;
import java.util.Map;
import java.util.NoSuchElementException;

/**
 * This class is a JSONSourceIterator that allows the iteration of JSON data.
 */
public class JSONSourceIterator extends SourceIterator {
    private static final long serialVersionUID = 5727357114356164542L;
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final JsonSurfer SURFER = JsonSurferJackson.createSurfer(new JsonFactory() {
        @Override
        public JsonParser createParser(InputStream in) throws IOException {
            return new IntegralExponents(super.createParser(in));
        }
    });
    private Access access;
    private final String iterationPath;
    private transient ResumableParser parser;
    private transient SurfingConfiguration config;
    private transient InputStream inputStream;
    private transient String currentPath;
    private transient Object match = null;
    private boolean hasMatch = false;
    private int arrayIndex = 0;

    public JSONSourceIterator(Access access, String iterationPath) throws SQLException, IOException, ParserConfigurationException, TransformerException {
        this.access = access;
        // replace any occurences of .[ (e.g. $.[*]) with [ (such that we get $[*])
        this.iterationPath = iterationPath.replaceAll("\\.\\[", "[");
        this.bootstrap();
    }

    public JSONSourceIterator(String json, String iterationPath) throws SQLException, IOException, ParserConfigurationException, TransformerException {
        this(new VirtualAccess(json.getBytes()), iterationPath);
    }


    /**
     * This method returns a JSON document from an InputStream.
     *
     * @param stream the used InputStream.
     * @return a JSON document.
     */
    public static Object getDocumentFromStream(InputStream stream) {
        return Configuration.defaultConfiguration().jsonProvider().parse(stream, "utf-8");
    }

    /**
     * Instantiates transient fields. This code needs to be run both at construction time and after deserialization
     *
     * @throws IOException  can be thrown due to the consumption of the input stream. Same for SQLException.
     * @throws SQLException
     */
    private void bootstrap() throws SQLException, IOException, ParserConfigurationException, TransformerException {
        prepare();
        this.inputStream = access.getInputStream();
        this.parser = SURFER.createResumableParser(this.inputStream, this.config);
        this.parser.parse();
    }

    /**
     * Builds the surfing configuration, which compiles the iteration path. It does not
     * depend on the source, so it is built once however many sources this iterator is
     * pointed at. Its binding writes into this iterator's own state, which is why the
     * configuration belongs to a single iterator.
     */
    private void prepare() {
        if (this.config != null) {
            return;
        }

        this.config = SURFER
                .configBuilder()
                .bind(iterationPath, (value, context) -> {
                    this.match = value;
                    this.currentPath = context.getJsonPath();
                    this.hasMatch = true;
                    this.arrayIndex = context.getCurrentArrayIndex();
                    context.pause();
                })
                .build();
    }

    /**
     * Points this iterator at another source and restarts the iteration, keeping the
     * compiled iteration path.
     *
     * @param access the source to read next
     */
    @Override
    public void reset(Access access) throws SQLException, IOException, ParserConfigurationException, TransformerException {
        if (this.inputStream != null) {
            this.inputStream.close();
        }

        this.access = access;
        this.match = null;
        this.currentPath = null;
        this.hasMatch = false;
        this.arrayIndex = 0;
        bootstrap();
    }

    private void readObject(ObjectInputStream inputStream) throws Exception {
        inputStream.defaultReadObject();
        this.bootstrap();
    }

    @Override
    public boolean hasNext() {
        return hasMatch || this.parser.resume() && hasMatch;
    }

    @Override
    public Record next() {
        if (this.hasNext()) {
            Object match = this.match;
            String path = this.currentPath;
            this.match = null;
            this.currentPath = null;
            this.hasMatch = false;

            if (!(match instanceof ValueNode)) {
                match = MAPPER.convertValue(match, Map.class);
            }

            return new JSONRecord(match, this.iterationPath, path, this.arrayIndex);
        }

        throw new NoSuchElementException();
    }

    @Override
    public void close() throws IOException {
        this.inputStream.close();
    }

    /**
     * Reads a number with an exponent and without fraction, such as {@code 1e3}, as an integer,
     * as the JSON natural mapping types a number by its fraction.
     * Its value is integral and below 10^21, JSON-LD's bound for integers,
     * which also keeps a huge exponent from being expanded; else it stays a double.
     */
    private static class IntegralExponents extends JsonParserDelegate {
        private static final BigDecimal BOUND = BigDecimal.TEN.pow(21);
        private BigInteger integral;

        IntegralExponents(JsonParser parser) {
            super(parser);
        }

        @Override
        public JsonToken nextToken() throws IOException {
            JsonToken token = super.nextToken();
            integral = null;
            if (token == JsonToken.VALUE_NUMBER_FLOAT && getText().indexOf('.') < 0) {
                BigDecimal value;
                try {
                    value = getDecimalValue().stripTrailingZeros();
                } catch (IOException | ArithmeticException | NumberFormatException e) {
                    // an exponent beyond BigDecimal's range: the double it was
                    return token;
                }
                if (value.scale() <= 0 && value.abs().compareTo(BOUND) < 0) {
                    integral = value.toBigIntegerExact();
                    return JsonToken.VALUE_NUMBER_INT;
                }
            }
            return token;
        }

        @Override
        public NumberType getNumberType() throws IOException {
            return integral != null ? NumberType.BIG_INTEGER : super.getNumberType();
        }

        @Override
        public BigInteger getBigIntegerValue() throws IOException {
            return integral != null ? integral : super.getBigIntegerValue();
        }
    }
}
