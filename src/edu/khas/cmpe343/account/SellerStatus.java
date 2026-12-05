
package edu.khas.cmpe343.account;

/**
 * Defines the possible statuses of a seller application.
 */
public enum SellerStatus {

    /** No application submitted. */
    NONE,
    /** Waiting for an administrator. */
    PENDING,
    /** Seller privileges granted. */
    APPROVED,
    /** Application declined. */
    REJECTED;

    /**
     * Converts a database value into a seller status.
     *
     * @param value seller status from the database
     * @return corresponding seller status
     */
    public static SellerStatus fromDatabase(String value) {

        if (value == null) {
            throw new IllegalStateException(
                "Seller status cannot be null."
            );
        }

        return SellerStatus.valueOf(
            value.trim().toUpperCase(java.util.Locale.ROOT)
        );
    }
}
