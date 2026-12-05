
package edu.khas.cmpe343.account;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;

/**
 * Manages profile settings, password changes,
 * undo operations and seller applications.
 */
public class AccountService {

    private final DbSupport db;

    private final UserRepository users;

    private final ProfileHistoryRepository history;

    /**
     * Creates the account service.
     *
     * @param dbPassword MySQL connection password
     */
    public AccountService(String dbPassword) {

        this.db = new DbSupport(dbPassword);

        this.users = new UserRepository();

        this.history = new ProfileHistoryRepository();
    }

    /**
     * Retrieves the profile of a user.
     *
     * @param userId ID of the logged-in user
     * @return user profile or an empty Optional
     */
    public Optional<UserProfile> getProfile(int userId) {

        try {

            return db.read(
                connection -> users.findById(
                    connection, userId, false
                )
            );

        } catch (SQLException exception) {

            throw new DataAccessException(
                "Could not load the profile.",
                exception
            );
        }
    }

    /**
     * Validates a profile change before confirmation.
     *
     * @param userId ID of the logged-in user
     * @param field profile field to change
     * @param newValue requested new value
     * @return validation result
     */
    public OperationResult validateProfileChange(
        int userId,
        ProfileField field,
        String newValue
    ) {

        try {

            return db.read(
                connection -> checkChange(
                    connection,
                    userId,
                    field,
                    clean(newValue),
                    false
                )
            );

        } catch (SQLException exception) {

            throw new DataAccessException(
                "Could not validate the change.",
                exception
            );
        }
    }

    /**
     * Updates a confirmed profile field and saves its history.
     *
     * @param userId ID of the logged-in user
     * @param field profile field to update
     * @param newValue new field value
     * @return update result
     */
    public OperationResult updateProfileField(
        int userId,
        ProfileField field,
        String newValue
    ) {

        String value = clean(newValue);

        try {

            return db.inTransaction(connection -> {

                OperationResult validationResult =
                    checkChange(
                        connection,
                        userId,
                        field,
                        value,
                        true
                    );

                if (!validationResult.success()) {

                    return validationResult;
                }

                String oldValue = users.findById(
                    connection,
                    userId,
                    false
                ).orElseThrow().valueOf(field);

                boolean updated = users.updateField(
                    connection,
                    userId,
                    field,
                    value
                );

                if (!updated) {

                    throw new SQLException(
                        "User record was not updated."
                    );
                }

                history.insert(
                    connection,
                    userId,
                    field,
                    oldValue,
                    value
                );

                return OperationResult.ok(
                    field.label()
                    + " updated successfully."
                );
            });

        } catch (SQLException exception) {

            if (DbSupport.isConstraintViolation(exception)) {

                return OperationResult.fail(
                    "This " + field.label().toLowerCase()
                    + " is already used by another account."
                );
            }

            throw new DataAccessException(
                "The profile change could not be saved.",
                exception
            );
        }
    }

    /**
     * Changes the password after verifying the current password.
     *
     * @param userId ID of the logged-in user
     * @param currentPassword current account password
     * @param newPassword requested new password
     * @return password change result
     */
    public OperationResult changePassword(
        int userId,
        char[] currentPassword,
        char[] newPassword
    ) {

        Optional<String> validationError =
            InputValidator.newPassword(newPassword);

        if (validationError.isPresent()) {

            return OperationResult.fail(
                validationError.get()
            );
        }

        if (Arrays.equals(currentPassword, newPassword)) {

            return OperationResult.fail(
                "The new password must be different "
                + "from the current password."
            );
        }

        try {

            return db.inTransaction(connection -> {

                if (users.findById(
                    connection,
                    userId,
                    true
                ).isEmpty()) {

                    return OperationResult.fail(
                        "Account not found."
                    );
                }

                Optional<String> storedHash =
                    users.findPasswordHash(
                        connection,
                        userId
                    );

                if (storedHash.isEmpty()
                    || !PasswordUtil.verify(
                        currentPassword,
                        storedHash.get()
                    )) {

                    return OperationResult.fail(
                        "Current password is incorrect."
                    );
                }

                String newPasswordHash =
                    PasswordUtil.hash(newPassword);

                boolean updated = users.updatePasswordHash(
                    connection,
                    userId,
                    newPasswordHash
                );

                if (!updated) {

                    throw new SQLException(
                        "Password hash was not updated."
                    );
                }

                history.insert(connection, userId, ProfileField.PASSWORD,
                    storedHash.get(), newPasswordHash);
                return OperationResult.ok("Password changed successfully.");
            });

        } catch (SQLException exception) {

            throw new DataAccessException(
                "Password could not be changed.",
                exception
            );
        }
    }

    /**
     * Finds the latest profile change that can be undone.
     *
     * @param userId ID of the logged-in user
     * @return latest undoable profile change
     */
    public Optional<ProfileChange> findUndoableChange(
        int userId
    ) {

        try {

            Optional<ProfileChange> change = db.read(
                connection -> history.findLatestUndoable(
                    connection,
                    userId,
                    false
                )
            );

            return change.map(value -> value.field() == ProfileField.PASSWORD
                ? new ProfileChange(value.id(), value.userId(), value.field(),
                    null, null, value.changedAt())
                : value);
        } catch (SQLException exception) {

            throw new DataAccessException(
                "Could not read the change history.",
                exception
            );
        }
    }

    /**
     * Restores a confirmed previous profile value.
     *
     * @param userId ID of the logged-in user
     * @param changeId ID of the confirmed profile change
     * @param currentPassword current password, required for password undo
     * @return undo operation result
     */
    public OperationResult undoChange(
        int userId,
        int changeId,
        char[] currentPassword
    ) {

        try {

            return db.inTransaction(connection -> {

                Optional<UserProfile> currentProfile =
                    users.findById(
                        connection,
                        userId,
                        true
                    );

                if (currentProfile.isEmpty()) {

                    return OperationResult.fail(
                        "Account not found."
                    );
                }

                Optional<ProfileChange> latestChange =
                    history.findLatestUndoable(
                        connection,
                        userId,
                        true
                    );

                if (latestChange.isEmpty()
                    || latestChange.get().id() != changeId) {

                    return OperationResult.fail(
                        "This change is no longer available "
                        + "for undo."
                    );
                }

                ProfileChange change = latestChange.get();

                UserProfile profile = currentProfile.get();

                boolean passwordChange = change.field() == ProfileField.PASSWORD;
                String currentValue = passwordChange
                    ? users.findPasswordHash(connection, userId).orElse(null)
                    : profile.valueOf(change.field());

                if (!Objects.equals(
                    currentValue,
                    change.newValue()
                )) {

                    return OperationResult.fail(
                        "The profile field has changed. "
                        + "Undo cannot be performed safely."
                    );
                }

                if (passwordChange && !PasswordUtil.verify(currentPassword, currentValue)) {
                    return OperationResult.fail("Current password is incorrect.");
                }
                String restoreValue = change.oldValue();

                if (change.field() != ProfileField.EMAIL
                    && (restoreValue == null
                        || restoreValue.isBlank())) {

                    return OperationResult.fail(
                        "There is no valid previous value."
                    );
                }

                if (change.field() == ProfileField.USERNAME
                    && users.usernameTaken(
                        connection,
                        restoreValue,
                        userId
                    )) {

                    return OperationResult.fail(
                        "The old username is now used "
                        + "by another account."
                    );
                }

                if (change.field() == ProfileField.EMAIL
                    && restoreValue != null
                    && users.emailTaken(
                        connection,
                        restoreValue,
                        userId
                    )) {

                    return OperationResult.fail(
                        "The old e-mail is now used "
                        + "by another account."
                    );
                }

                boolean restored = users.updateField(
                    connection,
                    userId,
                    change.field(),
                    restoreValue
                );

                if (!restored) {

                    throw new SQLException(
                        "Profile value was not restored."
                    );
                }

                boolean markedUndone = history.markUndone(
                    connection,
                    change.id(),
                    userId
                );

                if (!markedUndone) {

                    throw new SQLException(
                        "Profile history was not updated."
                    );
                }

                return OperationResult.ok(
                    change.field().label()
                    + " restored successfully."
                );
            });

        } catch (SQLException exception) {

            if (DbSupport.isConstraintViolation(exception)) {

                return OperationResult.fail(
                    "The previous value is now used "
                    + "by another account."
                );
            }

            throw new DataAccessException(
                "Undo operation failed.",
                exception
            );
        }
    }

    /**
     * Submits a seller application for an eligible customer.
     *
     * @param userId ID of the logged-in user
     * @return true if the application was submitted
     */
    public boolean applyForSeller(int userId) {

        try {

            return db.inTransaction(
                connection ->
                    users.markSellerApplicationPending(
                        connection,
                        userId
                    )
            );

        } catch (SQLException exception) {

            throw new DataAccessException(
                "Seller application could not be saved.",
                exception
            );
        }
    }

    /**
     * Validates a requested profile change.
     *
     * @param connection active database connection
     * @param userId ID of the user
     * @param field requested profile field
     * @param value requested new value
     * @param lockRow whether to lock the user record
     * @return validation result
     * @throws SQLException if a database error occurs
     */
    private OperationResult checkChange(
        Connection connection,
        int userId,
        ProfileField field,
        String value,
        boolean lockRow
    ) throws SQLException {

        Optional<String> validationError =
            InputValidator.profileField(field, value);

        if (validationError.isPresent()) {

            return OperationResult.fail(
                validationError.get()
            );
        }

        Optional<UserProfile> profile =
            users.findById(
                connection,
                userId,
                lockRow
            );

        if (profile.isEmpty()) {

            return OperationResult.fail(
                "Account not found."
            );
        }

        if (Objects.equals(
            value,
            profile.get().valueOf(field)
        )) {

            return OperationResult.fail(
                "The new value is the same "
                + "as the current value."
            );
        }

        if (field == ProfileField.USERNAME
            && users.usernameTaken(
                connection,
                value,
                userId
            )) {

            return OperationResult.fail(
                "This username is already taken."
            );
        }

        if (field == ProfileField.EMAIL
            && users.emailTaken(
                connection,
                value,
                userId
            )) {

            return OperationResult.fail(
                "This e-mail is already registered."
            );
        }

        return OperationResult.ok(
            "Change is valid."
        );
    }

    /**
     * Removes unnecessary whitespace from an input value.
     *
     * @param value original input
     * @return cleaned input
     */
    private static String clean(String value) {

        return value == null
            ? ""
            : value.trim();
    }
}
