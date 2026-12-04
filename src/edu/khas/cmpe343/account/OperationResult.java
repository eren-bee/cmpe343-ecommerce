
package edu.khas.cmpe343.account;

/**
 * Represents the result of an account operation.
 *
 * @param success whether the operation was successful
 * @param message the result message shown to the user
 */
public record OperationResult(
    boolean success,
    String message
) {

    /**
     * Creates a successful operation result.
     *
     * @param message success message
     * @return successful operation result
     */
    public static OperationResult ok(String message) {

        return new OperationResult(true, message);
    }

    /**
     * Creates a failed operation result.
     *
     * @param message failure message
     * @return failed operation result
     */
    public static OperationResult fail(String message) {

        return new OperationResult(false, message);
    }
}
