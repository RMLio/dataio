package be.ugent.idlab.knows.dataio.exceptions;

import java.io.Serial;

/**
 * An exception thrown when a reference cannot be evaluated on a record,
 * such as a JSONPath or XPath expression with a syntax error.
 */
public class InvalidReferenceException extends RuntimeException {
    @Serial
    private static final long serialVersionUID = -3105876612946270187L;

    public InvalidReferenceException(String reference, String reason) {
        super(String.format("Invalid reference '%s': %s", reference, reason));
    }

    public InvalidReferenceException(String reference, Throwable cause) {
        super(String.format("Invalid reference '%s': %s", reference, cause.getMessage()), cause);
    }
}
