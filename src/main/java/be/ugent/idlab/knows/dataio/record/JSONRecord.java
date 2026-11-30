package be.ugent.idlab.knows.dataio.record;

import be.ugent.idlab.knows.dataio.exceptions.InvalidReferenceException;
import com.fasterxml.jackson.databind.node.NullNode;
import com.fasterxml.jackson.databind.node.ValueNode;
import com.jayway.jsonpath.Configuration;
import com.jayway.jsonpath.InvalidPathException;
import com.jayway.jsonpath.JsonPath;
import com.jayway.jsonpath.JsonPathException;
import com.jayway.jsonpath.PathNotFoundException;
import com.jayway.jsonpath.spi.json.JsonSmartJsonProvider;
import com.jayway.jsonpath.spi.mapper.JsonSmartMappingProvider;
import org.jsfr.json.compiler.JsonPathCompiler;
import org.jsfr.json.path.PathOperator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * This class is a specific implementation of a source for JSON.
 * Every source corresponds with a JSON object in a data source.
 */
public class JSONRecord extends Record {

    // getValues uses a configuration of its own, so that JsonPath's global defaults do not apply
    private static final Configuration CONFIGURATION = Configuration.builder()
            .jsonProvider(new JsonSmartJsonProvider())
            .mappingProvider(new JsonSmartMappingProvider())
            .build();
    private static final Map<String, JsonPath> PATHS = new ConcurrentHashMap<>();

    private final Object document; // JSON object
    private final String tag; // the iterator used to obtain this.document
    private final String path; // the specific path taken to arrive at this.document
    private final int index; // the index in an array this element is at
    protected Logger logger = LoggerFactory.getLogger(this.getClass());
    private List<String> compiledPath;

    /**
     * Creates a JSONRecord, containing a (sub)document of the original.
     * @param document  The JSON object obtained.
     * @param tag       The high level JSONPath (`iterator` in RML speak) used to obtain this document object.
     */
    public JSONRecord(Object document, String tag) {
        this(document, tag, "");
    }

    /**
     * Creates a JSONRecord, containing a (sub)document of the original.
     * @param document  The JSON object obtained.
     * @param tag       The high level JSONPath (`iterator` in RML speak) used to obtain this document object.
     * @param path      A sub-path used to obtain this document object. E.g. the last segment of a JSONPath
     */
    public JSONRecord(Object document, String tag, String path) {
        this(document, tag, path, -1);
    }

    /**
     * Creates a JSONRecord, containing a (sub)document of the original.
     * @param document  The JSON object obtained.
     * @param tag       The high level JSONPath (`iterator` in RML speak) used to obtain this document object.
     * @param path      A sub-path used to obtain this document object. E.g. the last segment of a JSONPath
     * @param index     If this record is an element of an array, the index of the record in that array.
     */
    public JSONRecord(Object document, String tag, String path, int index) {
        this.document = document;
        this.tag = tag;
        this.path = path;
        this.index = index;
    }

    /**
     * This method returns the objects for a reference (JSONPath) in the record.
     *
     * @param reference the reference for which objects need to be returned.
     * @return a list of objects for the reference.
     */
    @Override
    public RecordValue get(String reference) {
        if (reference.startsWith("\\_")) {
            return processMagicProperty(reference);
        }

        // if JSONPath was so specific that it reduced the document to a single entry, only acceptable reference is @
        if (reference.trim().equals("@")) {
            if (document instanceof NullNode) {
                return RecordValue.empty();
            } else if (document instanceof ValueNode) {
                String v = ((ValueNode) this.document).asText();
                return RecordValue.ok(v);
            }
        }

        reference = normalize(reference);

        try {
            Object result = JsonPath.read(this.document, reference);
            if (result == null) {
                return RecordValue.empty();
            } else {
                return RecordValue.ok(result);
            }
        } catch (PathNotFoundException e) {
            String message = "JSONPath '" + this.path + reference + "': " + e.getMessage();
            logger.warn(message, e);
            return RecordValue.notFound(message);
        } catch (JsonPathException | IllegalArgumentException e) {
            String message = "JSONPath '" + this.path + reference + "': " + e.getMessage();
            logger.warn(message, e);
            return RecordValue.error(message);
        }
    }

    /**
     * Gives the elements of the JSONPath reference's result on this record's document:
     * the one result of a definite path (an array or object result has no lexical form),
     * or each element of an indefinite path's result list
     * (one value when the path ends in a function, such as {@code length()}).
     * The reference is normalized as in {@link #get(String)}.
     * A missing path gives the empty list.
     *
     * @param reference the JSONPath reference to evaluate
     * @return the elements of the reference's result
     * @throws InvalidReferenceException when the reference is no valid JSONPath,
     *                                   or its function fails on this document
     */
    @Override
    public List<NaturalValue> getValues(String reference) {
        if (reference.startsWith("\\_")) {
            return super.getValues(reference);
        }
        List<Object> elements = elements(reference);
        List<NaturalValue> values = new ArrayList<>(elements.size());
        for (Object element : elements) {
            values.add(NaturalValue.of(element));
        }
        return values;
    }

    /**
     * Gives the results of a JSONPath query on this record's document, as {@link #getValues(String)} evaluates it,
     * each with the record of its element.
     *
     * @param query the JSONPath query to evaluate
     * @return the results of the query
     * @throws InvalidReferenceException when the query is no valid JSONPath,
     *                                   or its function fails on this document
     */
    @Override
    public List<Result> iterate(String query) {
        if (query.startsWith("\\_")) {
            return super.iterate(query);
        }
        List<Object> elements = elements(query);
        List<Result> results = new ArrayList<>(elements.size());
        for (Object element : elements) {
            results.add(new Result(NaturalValue.of(element), new JSONRecord(element, tag)));
        }
        return results;
    }

    /** The non-null elements of a JSONPath reference's result on this record's document. */
    private List<Object> elements(String reference) {
        Object root = this.document;
        if (root instanceof ValueNode node) {
            // an iterator that matched a single value gives that value as the document
            root = node.isNull() ? null
                    : node.isNumber() ? node.numberValue()
                    : node.isBoolean() ? (Object) node.booleanValue()
                    : node.asText();
        }
        if (root == null) {
            return List.of();
        }
        String normalized = reference.trim().equals("@") ? "$" : normalize(reference);
        Object result;
        JsonPath path;
        try {
            path = PATHS.computeIfAbsent(normalized, JsonPath::compile);
            result = path.read(root, CONFIGURATION);
        } catch (PathNotFoundException e) {
            return List.of();
        } catch (JsonPathException e) {
            // an invalid path, or a function that fails on this document, such as min() on an empty array
            throw new InvalidReferenceException(reference, e);
        }
        // an indefinite path ending in a function, such as $..pets.length(), gives one value
        List<?> elements = !path.isDefinite() && result instanceof List<?> list ? list : Collections.singletonList(result);
        List<Object> nonNull = new ArrayList<>(elements.size());
        for (Object element : elements) {
            if (element != null) {
                nonNull.add(element);
            }
        }
        return nonNull;
    }

    /**
     * Normalizes a JSONPath reference:
     * surrounding double quotes are stripped,
     * a reference containing a space is bracketed unless it starts with {@code $} or {@code [},
     * and a reference without {@code $} is prefixed with {@code $} or {@code $.}.
     */
    private static String normalize(String reference) {
        if (reference.startsWith("\"") && reference.endsWith("\"")) {
            reference = reference.substring(1, reference.length() - 1);
        }
        if (!reference.startsWith("$") && !reference.startsWith("[") && reference.contains(" ")) {
            reference = String.format("['%s']", reference);
        }
        if (!reference.contains("$")) {
            reference = reference.startsWith(".") ? String.format("$%s", reference) : String.format("$.%s", reference);
        }
        return reference;
    }

    private RecordValue processMagicProperty(String reference) {
        if (reference.startsWith("\\_PATH")) {
            return processPath(reference);
        } else {
            return RecordValue.error(String.format("Unknown magic property %s", reference));
        }
    }

    /**
     * Processes the magic property _PATH.
     * This property is the reverse path taken to arrive at the Source.
     * Referencing _PATH returns whole path, indexing (e.g. _PATH[0]) will return a specific index.
     *
     * @param reference reference of form _PATH[{index}]
     * @return the specific path, possibly indexed.
     */
    private RecordValue processPath(String reference) {
        if (this.path.isEmpty()) {
            return RecordValue.empty(); // early empty return if no specific path was given
        }

        // ensure path is only compiled ONCE
        if (this.compiledPath == null) {
            compilePath();
        }

        Pattern pattern = Pattern.compile("_PATH\\[(\\d+)]");
        Matcher matcher = pattern.matcher(reference);
        if (matcher.find()) {
            return processPathIndex(Integer.parseInt(matcher.group(1)));
        }

        return constructPath();
    }

    /**
     * Constructs the path in the "[{reverse path}] format.
     *
     * @return magic property _PATH in required format.
     */
    private RecordValue constructPath() {
        StringBuilder builder = new StringBuilder();
        builder.append("[");
        builder.append(this.compiledPath.get(0));
        for (int i = 1; i < this.compiledPath.size(); i++) {
            builder.append(",");
            builder.append(this.compiledPath.get(i));
        }

        builder.append("]");

        return RecordValue.ok(builder.toString());
    }

    /**
     * Compiles path and makes it ready for processing.
     * This is done due to the specific path being passed around as a String
     */
    private void compilePath() {
        org.jsfr.json.path.JsonPath jsonPath = JsonPathCompiler.compile(this.path);
        this.compiledPath = new ArrayList<>();

        for (int i = jsonPath.pathDepth() - 1; i >= 0; i--) {
            PathOperator operator = jsonPath.get(i);
            String operatorString = operator.toString();
            if (operator.getType().equals(PathOperator.Type.ARRAY)) { // something like [X]
                int length = operatorString.length();
                this.compiledPath.add(operatorString.substring(1, length - 1)); // X
            } else if (operator.getType().equals(PathOperator.Type.OBJECT)) { // something like .X
                this.compiledPath.add(operatorString.substring(1)); // X
            }
        }
    }

    /**
     * Processes _PATH property with a specific index
     *
     * @param index index in path
     * @return the element at _PATH[index]
     */
    private RecordValue processPathIndex(int index) {
        return RecordValue.ok(this.compiledPath.get(index));
    }

    public String getTag() {
        return tag;
    }

    public int getIndex() {
        return index;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        JSONRecord that = (JSONRecord) o;
        return path.equals(that.path) && document.equals(that.document);
    }

    @Override
    public int hashCode() {
        return Objects.hash(super.hashCode(), path, document);
    }
}
