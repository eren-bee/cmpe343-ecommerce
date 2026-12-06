
package edu.khas.cmpe343.admin;

import edu.khas.cmpe343.config.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Repository class handling database operations for administrative tasks,
 * including seller application reviews, user listing/filtering, audit logging,
 * and undo actions.
 */
public class AdminActionRepository {

    private final String dbPassword;

    /**
     * Creates a new repository using the provided database password.
     *
     * @param dbPassword the password for the MySQL database user
     */
    public AdminActionRepository(String dbPassword) {
        this.dbPassword = dbPassword;
    }

    /**
     * Retrieves the full name of a user by their ID.
     *
     * @param userId the user's ID
     * @return the user's full name, or null if not found
     * @throws SQLException if a database access error occurs
     */
    public String findUserFullNameById(int userId) throws SQLException {

        String sql = "SELECT full_name FROM users WHERE id = ?";

        try (Connection conn = DatabaseConnection.open(dbPassword);
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("full_name");
                }
            }
        }

        return null;
    }

    /**
     * Checks in the database whether the given user currently has the ADMIN role.
     *
     * @param userId the user ID to check
     * @return true if the user exists and is an administrator
     * @throws SQLException if a database access error occurs
     */
    public boolean isAdmin(int userId) throws SQLException {

        try (Connection conn = DatabaseConnection.open(dbPassword)) {
            return hasAdminRole(conn, userId);
        }
    }

    /**
     * Reads the role of a user using an existing connection.
     *
     * @param conn the open database connection
     * @param userId the user ID to check
     * @return true if the user exists and is an administrator
     * @throws SQLException if a database access error occurs
     */
    private boolean hasAdminRole(Connection conn, int userId) throws SQLException {

        String sql = "SELECT role FROM users WHERE id = ?";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && "ADMIN".equals(rs.getString("role"));
            }
        }
    }

    /**
     * Ensures that the acting user is an administrator inside the current transaction.
     *
     * @param conn the transaction connection
     * @param adminId the acting user's ID
     * @throws SQLException if a database access error occurs
     * @throws SecurityException if the user is not an administrator
     */
    private void requireAdmin(Connection conn, int adminId) throws SQLException {

        if (!hasAdminRole(conn, adminId)) {
            throw new SecurityException("Access denied. ADMIN role is required.");
        }
    }

    /**
     * Retrieves all registered users in read-only format.
     *
     * @return a list of all users ordered by ID
     * @throws SQLException if a database access error occurs
     */
    public List<UserSummary> findAllUsers() throws SQLException {

        List<UserSummary> users = new ArrayList<>();

        String sql = "SELECT id, username, full_name, role, seller_status, created_at " +
                "FROM users ORDER BY id ASC";

        try (Connection conn = DatabaseConnection.open(dbPassword);
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                users.add(mapUserSummary(rs));
            }
        }

        return users;
    }

    /**
     * Retrieves registered users filtered by their system role.
     *
     * @param role the role to filter by (CUSTOMER, SELLER, ADMIN)
     * @return a list of users matching the specified role
     * @throws SQLException if a database access error occurs
     */
    public List<UserSummary> findUsersByRole(String role) throws SQLException {

        List<UserSummary> users = new ArrayList<>();

        String sql = "SELECT id, username, full_name, role, seller_status, created_at " +
                "FROM users WHERE role = ? ORDER BY id ASC";

        try (Connection conn = DatabaseConnection.open(dbPassword);
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, role);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    users.add(mapUserSummary(rs));
                }
            }
        }

        return users;
    }

    /**
     * Searches registered users by matching a keyword against username or full name.
     *
     * @param keyword the search text
     * @return a list of matching users
     * @throws SQLException if a database access error occurs
     */
    public List<UserSummary> searchUsers(String keyword) throws SQLException {

        List<UserSummary> users = new ArrayList<>();

        String sql = "SELECT id, username, full_name, role, seller_status, created_at " +
                "FROM users WHERE LOWER(username) LIKE LOWER(?) " +
                "OR LOWER(full_name) LIKE LOWER(?) ORDER BY id ASC";

        String pattern = "%" + keyword + "%";

        try (Connection conn = DatabaseConnection.open(dbPassword);
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, pattern);
            ps.setString(2, pattern);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    users.add(mapUserSummary(rs));
                }
            }
        }

        return users;
    }

    /**
     * Converts a database result row into a UserSummary object.
     *
     * @param rs the result set containing user information
     * @return the mapped UserSummary object
     * @throws SQLException if a database access error occurs
     */
    private UserSummary mapUserSummary(ResultSet rs) throws SQLException {

        return new UserSummary(
                rs.getInt("id"),
                rs.getString("username"),
                rs.getString("full_name"),
                rs.getString("role"),
                rs.getString("seller_status"),
                rs.getTimestamp("created_at")
        );
    }

    /**
     * Retrieves all users whose seller application status is PENDING.
     *
     * @return a list of pending seller applications
     * @throws SQLException if a database access error occurs
     */
    public List<PendingSeller> findPendingSellers() throws SQLException {

        List<PendingSeller> list = new ArrayList<>();

        String sql = """
                SELECT u.id, u.username, u.full_name, u.seller_status, sp.store_name
                FROM users u LEFT JOIN seller_profiles sp ON sp.user_id = u.id
                WHERE u.seller_status = 'PENDING'
                ORDER BY u.id
                """;

        try (Connection conn = DatabaseConnection.open(dbPassword);
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                list.add(new PendingSeller(
                        rs.getInt("id"),
                        rs.getString("username"),
                        rs.getString("full_name"),
                        rs.getString("seller_status"),
                        rs.getString("store_name")
                ));
            }
        }

        return list;
    }

    /**
     * Approves or rejects a pending seller application inside a single transaction
     * and records the action in the audit log.
     *
     * @param adminId the ID of the administrator performing the review
     * @param targetUserId the ID of the applicant user
     * @param approve true to approve, false to reject
     * @return true if the application was processed; false if the user was not pending
     * @throws SQLException if a database error occurs
     * @throws SecurityException if the acting user is not an administrator
     */
    public boolean processSellerApplication(
            int adminId, int targetUserId, boolean approve
    ) throws SQLException {

        String selectSql = "SELECT role, seller_status FROM users " +
                "WHERE id = ? AND seller_status = 'PENDING' FOR UPDATE";

        String updateSql = "UPDATE users SET role = ?, seller_status = ? WHERE id = ?";

        String insertLogSql = "INSERT INTO admin_actions " +
                "(admin_id, target_user_id, action_type, previous_role, previous_status) " +
                "VALUES (?, ?, ?, ?, ?)";

        try (Connection conn = DatabaseConnection.open(dbPassword)) {

            conn.setAutoCommit(false);

            try {
                // Only a current administrator may review applications.
                requireAdmin(conn, adminId);

                String prevRole;
                String prevStatus;

                // Lock the applicant row to prevent concurrent reviews.
                try (PreparedStatement selectPs = conn.prepareStatement(selectSql)) {

                    selectPs.setInt(1, targetUserId);

                    try (ResultSet rs = selectPs.executeQuery()) {

                        if (!rs.next()) {
                            conn.rollback();
                            return false;
                        }

                        prevRole = rs.getString("role");
                        prevStatus = rs.getString("seller_status");
                    }
                }

                String newRole = approve ? "SELLER" : prevRole;
                String newStatus = approve ? "APPROVED" : "REJECTED";

                String actionType = approve
                        ? "APPROVE_SELLER"
                        : "REJECT_SELLER";

                // Update the applicant's account.
                try (PreparedStatement updatePs = conn.prepareStatement(updateSql)) {

                    updatePs.setString(1, newRole);
                    updatePs.setString(2, newStatus);
                    updatePs.setInt(3, targetUserId);

                    if (updatePs.executeUpdate() != 1) {
                        throw new SQLException("Seller application update failed.");
                    }
                }

                // Save the previous state for possible undo.
                try (PreparedStatement logPs = conn.prepareStatement(insertLogSql)) {

                    logPs.setInt(1, adminId);
                    logPs.setInt(2, targetUserId);
                    logPs.setString(3, actionType);
                    logPs.setString(4, prevRole);
                    logPs.setString(5, prevStatus);

                    logPs.executeUpdate();
                }

                conn.commit();
                return true;

            } catch (SQLException | RuntimeException e) {
                rollbackTransaction(conn, e);
                throw e;
            }
        }
    }

    /**
     * Retrieves all administrative actions ordered from most recent to oldest.
     *
     * @return a list of admin action log entries
     * @throws SQLException if a database access error occurs
     */
    public List<AdminActionLog> findAllActions() throws SQLException {

        List<AdminActionLog> logs = new ArrayList<>();

        String sql = "SELECT id, admin_id, target_user_id, action_type, " +
                "previous_role, previous_status, is_undone, created_at " +
                "FROM admin_actions ORDER BY id DESC";

        try (Connection conn = DatabaseConnection.open(dbPassword);
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                logs.add(mapAdminActionLog(rs));
            }
        }

        return logs;
    }

    /**
     * Retrieves the most recent non-undone administrative action performed
     * by the specified admin so it can be previewed before confirmation.
     *
     * @param adminId the ID of the administrator
     * @return the latest undoable AdminActionLog, or null if none exists
     * @throws SQLException if a database access error occurs
     */
    public AdminActionLog findLastUndoableAction(int adminId) throws SQLException {

        String sql = "SELECT id, admin_id, target_user_id, action_type, " +
                "previous_role, previous_status, is_undone, created_at " +
                "FROM admin_actions WHERE admin_id = ? AND is_undone = FALSE " +
                "ORDER BY id DESC LIMIT 1";

        try (Connection conn = DatabaseConnection.open(dbPassword);
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, adminId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapAdminActionLog(rs);
                }
            }
        }

        return null;
    }

    /**
     * Converts a database result row into an AdminActionLog object.
     *
     * @param rs the result set containing administrative action information
     * @return the mapped AdminActionLog object
     * @throws SQLException if a database access error occurs
     */
    private AdminActionLog mapAdminActionLog(ResultSet rs) throws SQLException {

        return new AdminActionLog(
                rs.getInt("id"),
                rs.getInt("admin_id"),
                rs.getInt("target_user_id"),
                rs.getString("action_type"),
                rs.getString("previous_role"),
                rs.getString("previous_status"),
                rs.getBoolean("is_undone"),
                rs.getTimestamp("created_at")
        );
    }

    /**
     * Reverts the most recent non-undone administrative action performed
     * by the specified admin.
     *
     * @param adminId the ID of the administrator undoing their own action
     * @param confirmedActionId the action shown to the administrator
     * @return true if an action was reverted; false if no undoable action exists
     * @throws SQLException if a database error occurs
     * @throws SecurityException if the acting user is not an administrator
     * @throws IllegalStateException if the target account changed after the action
     *                               and restoring the old state would be unsafe
     */
    public boolean undoLastAction(int adminId, int confirmedActionId) throws SQLException {

        String findSql = "SELECT id, target_user_id, action_type, " +
                "previous_role, previous_status FROM admin_actions " +
                "WHERE admin_id = ? AND is_undone = FALSE " +
                "ORDER BY id DESC LIMIT 1 FOR UPDATE";

        String userSql = "SELECT role, seller_status FROM users WHERE id = ? FOR UPDATE";

        String updateUserSql = "UPDATE users SET role = ?, seller_status = ? WHERE id = ?";

        String updateActionSql = "UPDATE admin_actions SET is_undone = TRUE " +
                "WHERE id = ? AND is_undone = FALSE";

        String latestTargetActionSql = "SELECT id FROM admin_actions " +
                "WHERE target_user_id = ? AND is_undone = FALSE ORDER BY id DESC LIMIT 1 FOR UPDATE";

        try (Connection conn = DatabaseConnection.open(dbPassword)) {

            conn.setAutoCommit(false);

            try {
                // Only a current administrator may undo administrative actions.
                requireAdmin(conn, adminId);

                int actionId;
                int targetUserId;
                String actionType;
                String prevRole;
                String prevStatus;

                // Lock the audit record before undoing it.
                try (PreparedStatement findPs = conn.prepareStatement(findSql)) {

                    findPs.setInt(1, adminId);

                    try (ResultSet rs = findPs.executeQuery()) {

                        if (!rs.next()) {
                            conn.rollback();
                            return false;
                        }

                        actionId = rs.getInt("id");
                        if (actionId != confirmedActionId) {
                            conn.rollback();
                            return false;
                        }
                        targetUserId = rs.getInt("target_user_id");
                        actionType = rs.getString("action_type");
                        prevRole = rs.getString("previous_role");
                        prevStatus = rs.getString("previous_status");
                    }
                }

                String currentRole;
                String currentStatus;

                // Lock the target user before restoring the previous state.
                try (PreparedStatement userPs = conn.prepareStatement(userSql)) {

                    userPs.setInt(1, targetUserId);

                    try (ResultSet rs = userPs.executeQuery()) {

                        if (!rs.next()) {
                            throw new SQLException("Target user not found.");
                        }

                        currentRole = rs.getString("role");
                        currentStatus = rs.getString("seller_status");
                    }
                }

                // Check the exact decision while holding the applicant's row lock.
                try (PreparedStatement latest = conn.prepareStatement(latestTargetActionSql)) {
                    latest.setInt(1, targetUserId);
                    try (ResultSet rs = latest.executeQuery()) {
                        if (!rs.next() || rs.getInt(1) != actionId) {
                            conn.rollback();
                            return false;
                        }
                    }
                }
                String expectedRole = actionType.equals("APPROVE_SELLER")
                        ? "SELLER" : prevRole;

                String expectedStatus = actionType.equals("APPROVE_SELLER")
                        ? "APPROVED" : "REJECTED";

                if (!expectedRole.equals(currentRole)
                        || !expectedStatus.equals(currentStatus)) {

                    throw new IllegalStateException(
                            "Cannot undo: user account has changed since the action."
                    );
                }

                // Restore the user's previous account state.
                try (PreparedStatement revertPs = conn.prepareStatement(updateUserSql)) {

                    revertPs.setString(1, prevRole);
                    revertPs.setString(2, prevStatus);
                    revertPs.setInt(3, targetUserId);

                    if (revertPs.executeUpdate() != 1) {
                        throw new SQLException("User restoration failed.");
                    }
                }

                // Mark the administrative action as undone.
                try (PreparedStatement markPs = conn.prepareStatement(updateActionSql)) {

                    markPs.setInt(1, actionId);

                    if (markPs.executeUpdate() != 1) {
                        throw new SQLException("Action could not be marked as undone.");
                    }
                }

                conn.commit();
                return true;

            } catch (SQLException | RuntimeException e) {
                rollbackTransaction(conn, e);
                throw e;
            }
        }
    }

    /**
     * Rolls back the current transaction and preserves any rollback error
     * as a suppressed exception.
     *
     * @param conn the database connection containing the transaction
     * @param originalException the original exception that aborted the transaction
     */
    private void rollbackTransaction(
            Connection conn, Exception originalException
    ) {

        try {
            conn.rollback();
        } catch (SQLException rollbackException) {
            originalException.addSuppressed(rollbackException);
        }
    }
}
