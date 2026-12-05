
package edu.khas.cmpe343.account;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.Optional;

/**
 * Manages profile change history and supports undo operations.
 */
public class ProfileHistoryRepository {

    /**
     * Creates a profile history repository.
     */
    public ProfileHistoryRepository() {
    }

    /**
     * Saves a successful profile change in the database.
     *
     * @param connection active database connection
     * @param userId ID of the user
     * @param field modified profile field
     * @param oldValue value before the change
     * @param newValue value after the change
     * @throws SQLException if a database error occurs
     */
    public void insert(
        Connection connection,
        int userId,
        ProfileField field,
        String oldValue,
        String newValue
    ) throws SQLException {

        String sql =
            "INSERT INTO profile_changes "
            + "(user_id, field_name, old_value, new_value) "
            + "VALUES (?, ?, ?, ?)";

        try (
            PreparedStatement statement =
                connection.prepareStatement(sql)
        ) {

            statement.setInt(1, userId);

            statement.setString(2, field.name());

            statement.setString(3, oldValue);

            statement.setString(4, newValue);

            statement.executeUpdate();
        }
    }

    /**
     * Finds the latest profile change that has not been undone.
     *
     * @param connection active database connection
     * @param userId ID of the logged-in user
     * @param forUpdate whether to lock the selected row
     * @return latest undoable change or an empty Optional
     * @throws SQLException if a database error occurs
     */
    public Optional<ProfileChange> findLatestUndoable(
        Connection connection,
        int userId,
        boolean forUpdate
    ) throws SQLException {

        String sql =
            "SELECT id, user_id, field_name, "
            + "old_value, new_value, changed_at "
            + "FROM profile_changes "
            + "WHERE user_id = ? "
            + "AND undone_at IS NULL "
            + "ORDER BY id DESC LIMIT 1";

        if (forUpdate) {

            sql += " FOR UPDATE";
        }

        try (
            PreparedStatement statement =
                connection.prepareStatement(sql)
        ) {

            statement.setInt(1, userId);

            try (
                ResultSet result = statement.executeQuery()
            ) {

                if (!result.next()) {

                    return Optional.empty();
                }

                Timestamp changedAt =
                    result.getTimestamp("changed_at");

                ProfileChange profileChange =
                    new ProfileChange(

                        result.getInt("id"),

                        result.getInt("user_id"),

                        ProfileField.valueOf(
                            result.getString("field_name")
                        ),

                        result.getString("old_value"),

                        result.getString("new_value"),

                        changedAt == null
                            ? null
                            : changedAt.toLocalDateTime()
                    );

                return Optional.of(profileChange);
            }
        }
    }

    /**
     * Marks a profile change as undone.
     *
     * @param connection active database connection
     * @param changeId unique profile change ID
     * @param userId ID of the user who owns the change
     * @return true if the change was successfully marked
     * @throws SQLException if a database error occurs
     */
    public boolean markUndone(
        Connection connection,
        int changeId,
        int userId
    ) throws SQLException {

        String sql =
            "UPDATE profile_changes "
            + "SET undone_at = CURRENT_TIMESTAMP, "
            + "old_value = CASE WHEN field_name = 'PASSWORD' THEN NULL ELSE old_value END, "
            + "new_value = CASE WHEN field_name = 'PASSWORD' THEN '' ELSE new_value END "
            + "WHERE id = ? "
            + "AND user_id = ? "
            + "AND undone_at IS NULL";

        try (
            PreparedStatement statement =
                connection.prepareStatement(sql)
        ) {

            statement.setInt(1, changeId);

            statement.setInt(2, userId);

            return statement.executeUpdate() == 1;
        }
    }
}
