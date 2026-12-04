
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
     * Retrieves the full name of the given admin user.
     */
    public String getAdminFullName(int adminId) throws SQLException {
        validateId(adminId, "Admin ID");
        return repository.findUserFullNameById(adminId);
    }

    /**
     * Retrieves all registered users.
     */
    public List<UserSummary> getAllUsers() throws SQLException {
        return repository.findAllUsers();
    }

    /**
     * Retrieves users filtered by role.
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
     */
    public List<PendingSeller> getPendingSellers()
            throws SQLException {

        return repository.findPendingSellers();
    }

    /**
     * Approves a pending seller application.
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
     */
    public List<AdminActionLog> getActionHistory()
            throws SQLException {

        return repository.findAllActions();
    }

    /**
     * Retrieves the most recent undoable action performed by an admin.
     */
    public AdminActionLog getLastUndoableAction(int adminId)
            throws SQLException {

        validateId(adminId, "Admin ID");

        return repository.findLastUndoableAction(adminId);
    }

    /**
     * Undoes the most recent action performed by an admin.
     */
    public boolean undoLastAction(int adminId)
            throws SQLException {

        validateId(adminId, "Admin ID");

        return repository.undoLastAction(adminId);
    }

    /**
     * Validates that an ID is a positive integer.
     */
    private void validateId(int id, String fieldName) {

        if (id <= 0) {
            throw new IllegalArgumentException(
                    fieldName + " must be greater than zero."
            );
        }
    }
}
