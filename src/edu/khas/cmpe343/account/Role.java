
package edu.khas.cmpe343.account;

/**
 * Defines the available user roles in the system.
 */
public enum Role {

    /** Shops and can apply for seller privileges. */
    CUSTOMER,
    /** Shops and manages own products. */
    SELLER,
    /** Reviews applications and views system data. */
    ADMIN;

    /**
     * Converts a database value into a user role.
     *
     * @param value role value from the database
     * @return corresponding user role
     */
    public static Role fromDatabase(String value) {

        if (value == null) {
            throw new IllegalStateException("Role cannot be null.");
        }

        return Role.valueOf(
            value.trim().toUpperCase(java.util.Locale.ROOT)
        );
    }

    /**
     * Checks whether the role can use customer operations.
     *
     * @return true for all current roles
     */
    public boolean hasCustomerOperations() {
        return true;
    }
}
