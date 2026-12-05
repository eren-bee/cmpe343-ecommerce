package edu.khas.cmpe343.account;

import java.util.Objects;

/**
 * Stores the information of the currently logged-in user.
 *
 * @param id unique user ID
 * @param fullName user's first name and surname
 * @param role user's current role
 */
public record SessionUser(
    int id,
    String fullName,
    Role role
) {

    /**
     * Validates the session information.
     *
     * @param id unique user ID
     * @param fullName user's first name and surname
     * @param role user's current role
     */
    public SessionUser {

        if (id <= 0) {
            throw new IllegalArgumentException(
                "User ID must be positive."
            );
        }

        Objects.requireNonNull(fullName, "fullName");
        Objects.requireNonNull(role, "role");
    }

    /**
     * Checks whether the current user is an admin.
     *
     * @return true if the user is an admin
     */
    public boolean isAdmin() {
        return role == Role.ADMIN;
    }

    /**
     * Checks whether the current user is a seller.
     *
     * @return true if the user is a seller
     */
    public boolean isSeller() {
        return role == Role.SELLER;
    }
}
