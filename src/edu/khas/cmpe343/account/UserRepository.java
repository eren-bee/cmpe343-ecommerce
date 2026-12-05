
package edu.khas.cmpe343.account;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.Optional;

/**
 * Manages database operations related to user accounts.
 */
public class UserRepository {

    private static final String PROFILE_COLUMNS =
        "id, username, name, surname, full_name, "
        + "email, role, seller_status, created_at";

    /**
     * Creates a user repository.
     */
    public UserRepository() {
    }

    /**
     * Represents a stored user and the associated password hash.
     *
     * @param profile user profile information
     * @param passwordHash stored password hash
     */
    public record StoredUser(
        UserProfile profile,
        String passwordHash
    ) {
    }

    /**
     * Finds a user by username.
     *
     * @param connection active database connection
     * @param username username to search for
     * @return matching user or an empty Optional
     * @throws SQLException if a database error occurs
     */
    public Optional<StoredUser> findByUsername(
        Connection connection,
        String username
    ) throws SQLException {

        String sql = "SELECT " + PROFILE_COLUMNS
            + ", password_hash FROM users WHERE username = ?";

        try (
            PreparedStatement statement =
                connection.prepareStatement(sql)
        ) {

            statement.setString(1, username);

            try (ResultSet result = statement.executeQuery()) {

                if (!result.next()) {
                    return Optional.empty();
                }

                return Optional.of(
                    new StoredUser(
                        mapProfile(result),
                        result.getString("password_hash")
                    )
                );
            }
        }
    }

    /**
     * Finds a user profile by ID.
     *
     * @param connection active database connection
     * @param userId unique user ID
     * @param forUpdate whether to lock the selected row
     * @return matching profile or an empty Optional
     * @throws SQLException if a database error occurs
     */
    public Optional<UserProfile> findById(
        Connection connection,
        int userId,
        boolean forUpdate
    ) throws SQLException {

        String sql = "SELECT " + PROFILE_COLUMNS
            + " FROM users WHERE id = ?";

        if (forUpdate) {
            sql += " FOR UPDATE";
        }

        try (
            PreparedStatement statement =
                connection.prepareStatement(sql)
        ) {

            statement.setInt(1, userId);

            try (ResultSet result = statement.executeQuery()) {

                if (result.next()) {
                    return Optional.of(mapProfile(result));
                }

                return Optional.empty();
            }
        }
    }

    /**
     * Retrieves the password hash of a user.
     *
     * @param connection active database connection
     * @param userId unique user ID
     * @return stored password hash or an empty Optional
     * @throws SQLException if a database error occurs
     */
    public Optional<String> findPasswordHash(
        Connection connection,
        int userId
    ) throws SQLException {

        String sql =
            "SELECT password_hash FROM users WHERE id = ?";

        try (
            PreparedStatement statement =
                connection.prepareStatement(sql)
        ) {

            statement.setInt(1, userId);

            try (ResultSet result = statement.executeQuery()) {

                if (result.next()) {

                    return Optional.ofNullable(
                        result.getString("password_hash")
                    );
                }

                return Optional.empty();
            }
        }
    }

    /**
     * Checks whether a username is already in use.
     *
     * @param connection active database connection
     * @param username username to check
     * @param excludeUserId user ID excluded from the search
     * @return true if another user has the username
     * @throws SQLException if a database error occurs
     */
    public boolean usernameTaken(
        Connection connection,
        String username,
        int excludeUserId
    ) throws SQLException {

        String sql =
            "SELECT 1 FROM users "
            + "WHERE username = ? AND id <> ?";

        return exists(
            connection, sql, username, excludeUserId
        );
    }

    /**
     * Checks whether an email address is already in use.
     *
     * @param connection active database connection
     * @param email email address to check
     * @param excludeUserId user ID excluded from the search
     * @return true if another user has the email address
     * @throws SQLException if a database error occurs
     */
    public boolean emailTaken(
        Connection connection,
        String email,
        int excludeUserId
    ) throws SQLException {

        String sql =
            "SELECT 1 FROM users "
            + "WHERE email = ? AND id <> ?";

        return exists(
            connection, sql, email, excludeUserId
        );
    }

    /**
     * Inserts a new user into the database.
     *
     * @param connection active database connection
     * @param username unique username
     * @param passwordHash securely hashed password
     * @param name user's first name
     * @param surname user's surname
     * @param email user's email address
     * @param role user's role
     * @param sellerStatus seller application status
     * @return generated user ID
     * @throws SQLException if a database error occurs
     */
    public int insert(
        Connection connection,
        String username,
        String passwordHash,
        String name,
        String surname,
        String email,
        Role role,
        SellerStatus sellerStatus
    ) throws SQLException {

        String sql =
            "INSERT INTO users "
            + "(username, password_hash, name, surname, "
            + "full_name, email, role, seller_status) "
            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        try (
            PreparedStatement statement =
                connection.prepareStatement(
                    sql,
                    Statement.RETURN_GENERATED_KEYS
                )
        ) {

            statement.setString(1, username);
            statement.setString(2, passwordHash);
            statement.setString(3, name);
            statement.setString(4, surname);

            statement.setString(
                5,
                InputValidator.fullName(name, surname)
            );

            statement.setString(6, email);
            statement.setString(7, role.name());
            statement.setString(8, sellerStatus.name());

            statement.executeUpdate();

            try (
                ResultSet generatedKeys =
                    statement.getGeneratedKeys()
            ) {

                if (generatedKeys.next()) {
                    return generatedKeys.getInt(1);
                }
            }
        }

        throw new SQLException(
            "User insertion did not return a generated ID."
        );
    }

    void insertSellerProfile(Connection connection, int userId, String storeName)
            throws SQLException {
        String sql = "INSERT INTO seller_profiles (user_id, store_name) VALUES (?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            statement.setString(2, storeName);
            statement.executeUpdate();
        }
    }

    /**
     * Updates an editable profile field.
     *
     * @param connection active database connection
     * @param userId unique user ID
     * @param field profile field to update
     * @param value new field value
     * @return true if one user record was updated
     * @throws SQLException if a database error occurs
     */
    public boolean updateField(
        Connection connection,
        int userId,
        ProfileField field,
        String value
    ) throws SQLException {

        String sql = switch (field) {

            case USERNAME ->
                "UPDATE users SET username = ? WHERE id = ?";

            case EMAIL ->
                "UPDATE users SET email = ? WHERE id = ?";

            case PASSWORD ->
                "UPDATE users SET password_hash = ? WHERE id = ?";

            case NAME ->
                "UPDATE users SET name = ?, "
                + "full_name = CONCAT_WS(' ', ?, surname) "
                + "WHERE id = ?";

            case SURNAME ->
                "UPDATE users SET surname = ?, "
                + "full_name = CONCAT_WS(' ', name, ?) "
                + "WHERE id = ?";
        };

        try (
            PreparedStatement statement =
                connection.prepareStatement(sql)
        ) {

            if (field == ProfileField.NAME
                || field == ProfileField.SURNAME) {

                statement.setString(1, value);
                statement.setString(2, value);
                statement.setInt(3, userId);

            } else {

                statement.setString(1, value);
                statement.setInt(2, userId);
            }

            return statement.executeUpdate() == 1;
        }
    }

    /**
     * Updates the stored password hash of a user.
     *
     * @param connection active database connection
     * @param userId unique user ID
     * @param passwordHash new password hash
     * @return true if the password was updated
     * @throws SQLException if a database error occurs
     */
    public boolean updatePasswordHash(
        Connection connection,
        int userId,
        String passwordHash
    ) throws SQLException {

        String sql =
            "UPDATE users SET password_hash = ? WHERE id = ?";

        try (
            PreparedStatement statement =
                connection.prepareStatement(sql)
        ) {

            statement.setString(1, passwordHash);
            statement.setInt(2, userId);

            return statement.executeUpdate() == 1;
        }
    }

    /**
     * Submits a seller application for an eligible customer.
     *
     * @param connection active database connection
     * @param userId unique user ID
     * @return true if the application was submitted
     * @throws SQLException if a database error occurs
     */
    public boolean markSellerApplicationPending(
        Connection connection,
        int userId
    ) throws SQLException {

        String sql =
            "UPDATE users SET seller_status = 'PENDING' "
            + "WHERE id = ? "
            + "AND role = 'CUSTOMER' "
            + "AND seller_status IN ('NONE', 'REJECTED')";

        try (
            PreparedStatement statement =
                connection.prepareStatement(sql)
        ) {

            statement.setInt(1, userId);

            return statement.executeUpdate() == 1;
        }
    }

    /**
     * Checks whether a matching database record exists.
     *
     * @param connection active database connection
     * @param sql SQL query
     * @param value value to search for
     * @param excludeUserId user ID excluded from the search
     * @return true if a matching record exists
     * @throws SQLException if a database error occurs
     */
    private boolean exists(
        Connection connection,
        String sql,
        String value,
        int excludeUserId
    ) throws SQLException {

        try (
            PreparedStatement statement =
                connection.prepareStatement(sql)
        ) {

            statement.setString(1, value);
            statement.setInt(2, excludeUserId);

            try (ResultSet result = statement.executeQuery()) {

                return result.next();
            }
        }
    }

    /**
     * Converts a database row into a UserProfile object.
     *
     * @param result database query result
     * @return mapped user profile
     * @throws SQLException if a database error occurs
     */
    private UserProfile mapProfile(
        ResultSet result
    ) throws SQLException {

        Timestamp createdAt =
            result.getTimestamp("created_at");

        return new UserProfile(

            result.getInt("id"),

            result.getString("username"),

            result.getString("name"),

            result.getString("surname"),

            result.getString("full_name"),

            result.getString("email"),

            Role.fromDatabase(
                result.getString("role")
            ),

            SellerStatus.fromDatabase(
                result.getString("seller_status")
            ),

            createdAt == null
                ? null
                : createdAt.toLocalDateTime()
        );
    }
}
