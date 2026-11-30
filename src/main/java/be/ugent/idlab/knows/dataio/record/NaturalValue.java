package be.ugent.idlab.knows.dataio.record;

import be.ugent.idlab.knows.dataio.utils.NAMESPACES;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigInteger;
import java.util.Collection;
import java.util.Map;

/**
 * One element of a reference's result on a record,
 * as a lexical form with its natural datatype.
 * An element without lexical form, such as a JSON object or array,
 * has both fields null.
 *
 * @param lexicalForm the lexical form of the element
 * @param datatype    the full IRI of the element's XSD datatype, such as {@code http://www.w3.org/2001/XMLSchema#integer}
 */
public record NaturalValue(String lexicalForm, String datatype) implements Serializable {
    @Serial
    private static final long serialVersionUID = 4127318539624011437L;

    private static final NaturalValue NO_LEXICAL_FORM = new NaturalValue(null, null);

    /**
     * Gives the element without lexical form.
     *
     * @return a NaturalValue with both fields null
     */
    public static NaturalValue noLexicalForm() {
        return NO_LEXICAL_FORM;
    }

    /**
     * Gives the natural value of a non-null Java value by its type:
     * a String is an xsd:string, an Integer, Long or BigInteger an xsd:integer,
     * any other Number an xsd:double and a Boolean an xsd:boolean;
     * a Map or Collection has no lexical form;
     * any other value is its {@code toString} as an xsd:string.
     *
     * @param value a non-null value
     * @return the natural value of {@code value}
     */
    public static NaturalValue of(Object value) {
        if (value instanceof String) {
            return new NaturalValue((String) value, NAMESPACES.STRING);
        }
        if (value instanceof Integer || value instanceof Long || value instanceof BigInteger) {
            return new NaturalValue(value.toString(), NAMESPACES.INTEGER);
        }
        if (value instanceof Number) {
            return new NaturalValue(value.toString(), NAMESPACES.DOUBLE);
        }
        if (value instanceof Boolean) {
            return new NaturalValue(value.toString(), NAMESPACES.BOOLEAN);
        }
        if (value instanceof Map || value instanceof Collection) {
            return NO_LEXICAL_FORM;
        }
        return new NaturalValue(value.toString(), NAMESPACES.STRING);
    }

    /**
     * Tells whether this element has a lexical form.
     *
     * @return {@code true} unless the element is a JSON object, array or another structure
     */
    public boolean hasLexicalForm() {
        return lexicalForm != null;
    }
}
