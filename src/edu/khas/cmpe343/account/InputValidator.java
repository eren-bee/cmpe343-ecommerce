
package edu.khas.cmpe343.account;

import java.text.Normalizer;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Validates user registration and profile information.
 */
public final class InputValidator {

    /** Minimum username length. */
    public static final int USERNAME_MIN = 3;
    /** Maximum username length. */
    public static final int USERNAME_MAX = 30;

    /** Maximum first name or surname length. */
    public static final int NAME_MAX = 50;

    /** Maximum email length. */
    public static final int EMAIL_MAX = 100;

    /** Minimum new password length. */
    public static final int PASSWORD_MIN = 8;
    /** Maximum new password length. */
    public static final int PASSWORD_MAX = 64;

    private static final Pattern USERNAME =
        Pattern.compile("^[A-Za-z0-9_.]+$");

    private static final Pattern PERSON_NAME =
        Pattern.compile("^\\p{L}+(?:[ '\\-]\\p{L}+)*$");

    private static final Pattern EMAIL =
        Pattern.compile(
            "^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9\\-]+"
            + "(?:\\.[A-Za-z0-9\\-]+)*\\.[A-Za-z]{2,}$"
        );

    /**
     * Prevents creation of utility class instances.
     */
    private InputValidator() {
    }

    /**
     * Validates a username.
     *
     * @param username the entered username
     * @return an error message or an empty Optional
     */
    public static Optional<String> username(String username) {

        if (username == null || username.isBlank()) {

            return Optional.of(
                "Username cannot be empty."
            );
        }

        if (username.length() < USERNAME_MIN
            || username.length() > USERNAME_MAX) {

            return Optional.of(
                "Username must be 3-30 characters long."
            );
        }

        if (!USERNAME.matcher(username).matches()
                || username.codePoints().noneMatch(Character::isLetterOrDigit)) {

            return Optional.of(
                "Username may contain only English letters, "
                + "digits, underscores and dots, with at least one letter or digit."
            );
        }

        return Optional.empty();
    }

    /**
     * Validates a first name or surname.
     *
     * @param value the entered name
     * @param fieldName the name of the field
     * @return an error message or an empty Optional
     */
    public static Optional<String> personName(
        String value,
        String fieldName
    ) {

        if (value == null || value.isBlank()) {

            return Optional.of(
                fieldName + " cannot be empty."
            );
        }

        if (value.length() > NAME_MAX) {

            return Optional.of(
                fieldName + " can be at most 50 characters."
            );
        }

        if (!PERSON_NAME.matcher(value).matches()) {

            return Optional.of(
                fieldName + " may contain only letters, "
                + "single spaces, hyphens and apostrophes."
            );
        }

        return Optional.empty();
    }

    /**
     * Checks the name accepted by both product forms and the catalog service.
     *
     * @param value entered product name
     * @return an error message or an empty Optional
     */
    public static Optional<String> productName(String value) {
        return displayName(value, "Product name", 1, 150);
    }

    /**
     * Checks the store name supplied with a seller application.
     *
     * @param value entered store name
     * @return an error message or an empty Optional
     */
    public static Optional<String> storeName(String value) {
        return displayName(value, "Store name", 2, 100);
    }

    private static Optional<String> displayName(String value, String field, int min, int max) {
        if (value == null || value.isBlank()
                || value.codePointCount(0, value.length()) < min
                || value.codePointCount(0, value.length()) > max) {
            return Optional.of(field + " must be " + min + "-" + max + " characters long.");
        }
        String normalized = Normalizer.normalize(value, Normalizer.Form.NFC);
        if (!normalized.codePoints().allMatch(c -> c == ' ' || Character.isLetterOrDigit(c))) {
            return Optional.of(field + " may contain only letters, digits and spaces.");
        }
        return Optional.empty();
    }

    /**
     * Validates an email address.
     *
     * @param email the entered email address
     * @return an error message or an empty Optional
     */
    public static Optional<String> email(String email) {

        if (email == null || email.isBlank()) {

            return Optional.of(
                "E-mail cannot be empty."
            );
        }

        if (email.length() > EMAIL_MAX) {

            return Optional.of(
                "E-mail can be at most 100 characters."
            );
        }

        if (!EMAIL.matcher(email).matches()) {

            return Optional.of(
                "Invalid e-mail format. "
                + "Example: name@example.com"
            );
        }

        return Optional.empty();
    }

    /**
     * Validates a newly created password.
     *
     * @param password the entered password
     * @return an error message or an empty Optional
     */
    public static Optional<String> newPassword(
        char[] password
    ) {

        if (password == null || password.length == 0) {

            return Optional.of(
                "Password cannot be empty."
            );
        }

        if (password.length < PASSWORD_MIN
            || password.length > PASSWORD_MAX) {

            return Optional.of(
                "Password must be 8-64 characters long."
            );
        }

        boolean hasLetter = false;
        boolean hasDigit = false;

        for (char character : password) {

            if (Character.isWhitespace(character)) {

                return Optional.of(
                    "Password cannot contain spaces."
                );
            }

            if (Character.isLetter(character)) {

                hasLetter = true;

            } else if (Character.isDigit(character)) {

                hasDigit = true;
            }
        }

        if (!hasLetter || !hasDigit) {

            return Optional.of(
                "Password must contain at least "
                + "one letter and one digit."
            );
        }

        return Optional.empty();
    }

    /**
     * Validates an editable profile field.
     *
     * @param field the selected profile field
     * @param value the new value
     * @return an error message or an empty Optional
     */
    public static Optional<String> profileField(
        ProfileField field,
        String value
    ) {

        return switch (field) {

            case USERNAME -> username(value);

            case NAME -> personName(value, "Name");

            case SURNAME -> personName(value, "Surname");

            case EMAIL -> email(value);
            case PASSWORD -> Optional.of("Use the change password option.");
        };
    }

    /**
     * Combines the first name and surname.
     *
     * @param name the first name
     * @param surname the surname
     * @return the full name
     */
    public static String fullName(
        String name,
        String surname
    ) {

        return name + " " + surname;
    }
}
