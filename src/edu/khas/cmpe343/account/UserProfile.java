
package edu.khas.cmpe343.account;

import java.time.LocalDateTime;

/**
 * Represents a user's profile without the password hash.
 *
 * @param id unique user ID
 * @param username unique username
 * @param name user's first name
 * @param surname user's surname
 * @param fullName user's full name
 * @param email user's email address
 * @param role user's current role
 * @param sellerStatus seller application status
 * @param createdAt account creation date and time
 */
public record UserProfile(
    int id,
    String username,
    String name,
    String surname,
    String fullName,
    String email,
    Role role,
    SellerStatus sellerStatus,
    LocalDateTime createdAt
) {

    /**
     * Returns the current value of an editable profile field.
     *
     * @param field the profile field to read
     * @return the current value of the field
     */
    public String valueOf(ProfileField field) {
        return switch (field) {
            case USERNAME -> username;
            case NAME -> name;
            case SURNAME -> surname;
            case EMAIL -> email;
            case PASSWORD -> throw new IllegalArgumentException("Password is not a visible profile value.");
        };
    }

    /**
     * Creates a session object from the user profile.
     *
     * @return the session information of the user
     */
    public SessionUser toSessionUser() {
        return new SessionUser(id, fullName, role);
    }
}
