
package edu.khas.cmpe343.account;

/**
 * Represents an error that occurs during database operations.
 */
public class DataAccessException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates a database access exception.
     *
     * @param message description of the error
     * @param cause original cause of the error
     */
    public DataAccessException(
        String message,
        Throwable cause
    ) {
        super(message, cause);
    }
}
