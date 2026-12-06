
package edu.khas.cmpe343.admin;

import java.sql.SQLException;
import java.util.List;

/**
 * Service layer providing business logic for administrative operations.
 */
public class AdminService {

    private final AdminActionRepository repository;

    /**
     * Constructs an AdminService connected to the database.
     *
     * @param dbPassword the MySQL database password
     */
    public AdminService(String dbPassword) {
        this.repository = new AdminActionRepository(dbPassword);
    }

    /**
     * Checks in the database whether the given user is currently an administrator.
     *
     * @param adminId the user ID to check
     * @return true if the user exists and has the ADMIN role
     * @throws SQLException if a database access error occurs
     */
    public boolean isAuthorizedAdmin(int adminId) throws SQLException {
        return adminId > 0 && repository.isAdmin(adminId);
    }

    /**
     * Retrieves the full name of the given admin user.
     *
     * @param adminId the administrator's user ID
     * @return the administrator's full name, or null if the user does not exist
     * @throws SQLException if a database access error occurs
     */
    public String getAdminFullName(int adminId) throws SQLException {
        validateId(adminId, "Admin ID");
        return repository.findUserFullNameById(adminId);
    }

    /**
     * Retrieves all registered users.
     *
     * @return all users ordered by ID
     * @throws SQLException if a database access error occurs
     */
    public List<UserSummary> getAllUsers() throws SQLException {
        return repository.findAllUsers();
    }

    /**
     * Retrieves users filtered by role.
     *
     * @param role the role to filter by (CUSTOMER, SELLER or ADMIN)
     * @return users with the given role
     * @throws SQLException if a database access error occurs
     * @throws IllegalArgumentException if the role is empty or invalid
     */
    public List<UserSummary> getUsersByRole(String role)
            throws SQLException {

        if (role == null || role.trim().isEmpty()) {
            throw new IllegalArgumentException("Role cannot be empty.");
        }

        String normalizedRole = role.trim().toUpperCase();

        if (!normalizedRole.equals("CUSTOMER")
                && !normalizedRole.equals("SELLER")
                && !normalizedRole.equals("ADMIN")) {

            throw new IllegalArgumentException("Invalid user role.");
        }

        return repository.findUsersByRole(normalizedRole);
    }

    /**
     * Searches users by username or full name.
     *
     * @param keyword the text to search for
     * @return matching users
     * @throws SQLException if a database access error occurs
     * @throws IllegalArgumentException if the keyword is empty
     */
    public List<UserSummary> searchUsers(String keyword)
            throws SQLException {

        if (keyword == null || keyword.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Search keyword cannot be empty."
            );
        }

        return repository.searchUsers(keyword.trim());
    }

    /**
     * Retrieves all pending seller applications.
     *
     * @return users whose seller application is PENDING
     * @throws SQLException if a database access error occurs
     */
    public List<PendingSeller> getPendingSellers()
            throws SQLException {

        return repository.findPendingSellers();
    }

    /**
     * Approves a pending seller application.
     *
     * @param adminId the acting administrator's user ID
     * @param targetUserId the applicant's user ID
     * @return true if approved; false if the user was not found or not pending
     * @throws SQLException if a database access error occurs
     * @throws IllegalArgumentException if an ID is invalid or the admin targets themselves
     * @throws SecurityException if the acting user is not an administrator
     */
    public boolean approveSeller(int adminId, int targetUserId)
            throws SQLException {

        validateId(adminId, "Admin ID");
        validateId(targetUserId, "Target user ID");

        if (adminId == targetUserId) {
            throw new IllegalArgumentException(
                    "An administrator cannot approve their own account."
            );
        }

        return repository.processSellerApplication(
                adminId, targetUserId, true
        );
    }

    /**
     * Rejects a pending seller application.
     *
     * @param adminId the acting administrator's user ID
     * @param targetUserId the applicant's user ID
     * @return true if rejected; false if the user was not found or not pending
     * @throws SQLException if a database access error occurs
     * @throws IllegalArgumentException if an ID is invalid or the admin targets themselves
     * @throws SecurityException if the acting user is not an administrator
     */
    public boolean rejectSeller(int adminId, int targetUserId)
            throws SQLException {

        validateId(adminId, "Admin ID");
        validateId(targetUserId, "Target user ID");

        if (adminId == targetUserId) {
            throw new IllegalArgumentException(
                    "An administrator cannot reject their own account."
            );
        }

        return repository.processSellerApplication(
                adminId, targetUserId, false
        );
    }

    /**
     * Retrieves the full audit history of administrative actions.
     *
     * @return all admin actions, newest first
     * @throws SQLException if a database access error occurs
     */
    public List<AdminActionLog> getActionHistory()
            throws SQLException {

        return repository.findAllActions();
    }

    /**
     * Retrieves the most recent undoable action performed by an admin.
     *
     * @param adminId the administrator's user ID
     * @return the latest action that has not been undone, or null if none exists
     * @throws SQLException if a database access error occurs
     */
    public AdminActionLog getLastUndoableAction(int adminId)
            throws SQLException {

        validateId(adminId, "Admin ID");

        return repository.findLastUndoableAction(adminId);
    }

    /**
     * Undoes the most recent action performed by an admin. Each action can be
     * undone only once.
     *
     * @param adminId the administrator's user ID
     * @param confirmedActionId decision displayed before confirmation
     * @return true if an action was undone; false if there is nothing to undo
     * @throws SQLException if a database access error occurs
     * @throws SecurityException if the acting user is not an administrator
     * @throws IllegalStateException if the target account changed and cannot be restored safely
     */
    public boolean undoLastAction(int adminId, int confirmedActionId)
            throws SQLException {

        validateId(adminId, "Admin ID");

        validateId(confirmedActionId, "Confirmed action ID");
        return repository.undoLastAction(adminId, confirmedActionId);
    }

    /**
     * Validates that an ID is a positive integer.
     *
     * @param id the ID to validate
     * @param fieldName the name used in the error message
     * @throws IllegalArgumentException if the ID is not positive
     */
    private void validateId(int id, String fieldName) {

        if (id <= 0) {
            throw new IllegalArgumentException(
                    fieldName + " must be greater than zero."
            );
        }
    }
}
