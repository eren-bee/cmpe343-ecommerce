
package edu.khas.cmpe343.account;

/**
 * Defines the editable profile fields that support undo.
 */
public enum ProfileField {

    /** The unique username of the user. */
    USERNAME("Username"),

    /** The first name of the user. */
    NAME("Name"),

    /** The surname of the user. */
    SURNAME("Surname"),

    /** The email address of the user. */
    EMAIL("E-mail"),

    /** A password changed through the dedicated password flow. */
    PASSWORD("Password");

    private final String label;

    /**
     * Creates a profile field with a display label.
     *
     * @param label the label shown to the user
     */
    ProfileField(String label) {
        this.label = label;
    }

    /**
     * Returns the display label of the profile field.
     *
     * @return the field label
     */
    public String label() {
        return label;
    }
}
