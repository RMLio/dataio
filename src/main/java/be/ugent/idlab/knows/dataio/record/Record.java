package be.ugent.idlab.knows.dataio.record;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import be.ugent.idlab.knows.dataio.exceptions.InvalidReferenceException;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * A representation of a source that can be used for a mapping
 * Every source contains references to values. This is done differently per Source type.
 */
public abstract class Record {
    public final Logger logger = LoggerFactory.getLogger(this.getClass());

    /**
     * This method returns the objects for a reference in the source.
     *
     * @param reference the reference for which objects need to be returned.
     * @return a list of objects for the reference.
     */
    public abstract RecordValue get(String reference);

    /**
     * Gives the elements of a reference's result on this record, in result order,
     * each with its natural datatype.
     * A null element (a JSON null, an SQL NULL) is left out,
     * and a reference without result (a missing path, column or key) gives the empty list.
     * An element without lexical form, such as a JSON object or array,
     * is {@link NaturalValue#noLexicalForm()}.
     * <p>
     * This implementation is based on {@link #get(String)}:
     * a {@code Collection} result gives one element per member, any other result one element.
     * An element's datatype is {@link #getDataType(String)} when that is given
     * (an RDB column's datatype, for instance),
     * and otherwise follows from its Java type, see {@link NaturalValue#of(Object)}.
     *
     * @param reference the reference to evaluate
     * @return the elements of the reference's result
     * @throws InvalidReferenceException when the reference cannot be evaluated
     */
    public List<NaturalValue> getValues(String reference) {
        RecordValue result = get(reference);
        if (result.isError()) {
            throw new InvalidReferenceException(reference, result.getMessage());
        }
        if (!result.isOk()) {
            return List.of();
        }
        String datatype = getDataType(reference);
        Collection<?> elements = result.getValue() instanceof Collection<?> collection
                ? collection : Collections.singletonList(result.getValue());
        List<NaturalValue> values = new ArrayList<>(elements.size());
        for (Object element : elements) {
            if (element != null) {
                NaturalValue value = NaturalValue.of(element);
                values.add(datatype == null || datatype.isEmpty() || !value.hasLexicalForm()
                        ? value : new NaturalValue(value.lexicalForm(), datatype));
            }
        }
        return values;
    }

    /**
     * One result of a query on a record: its value, and the record of its node,
     * on which further queries are evaluated.
     *
     * @param value the result's natural value;
     *              {@link NaturalValue#noLexicalForm()} for a JSON object or array
     * @param node  the record of the result's node,
     *              or null for a value without node, such as a CSV field
     */
    public record Result(NaturalValue value, Record node) {
    }

    /**
     * Gives the results of a query on this record, in result order,
     * each with its node where the format has nodes:
     * the elements of a JSONPath query's result, the items of an XPath query's.
     * A null result is left out, and a query without result gives the empty list.
     * <p>
     * This implementation gives the values of {@link #getValues(String)}, without nodes.
     *
     * @param query the query to evaluate
     * @return the results of the query
     * @throws InvalidReferenceException when the query cannot be evaluated
     */
    public List<Result> iterate(String query) {
        return getValues(query).stream().map(value -> new Result(value, null)).toList();
    }

    public Map<String, String> getDataTypes() {
        return null;
    }

    /**
     * This method returns the datatype of a reference in the source.
     *
     * @param value the reference for which the datatype needs to be returned.
     * @return the IRI of the datatype.
     */
    public String getDataType(String value) {
        return null;
    }
}
