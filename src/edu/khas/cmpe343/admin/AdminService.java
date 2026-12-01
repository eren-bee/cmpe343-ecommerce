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
     *
     * @param adminId the administrator's user ID
     * @return the full name of the administrator
     * @throws SQLException if a database error occurs
     */
    public String getAdminFullName(int adminId) throws SQLException {
        return repository.findUserFullNameById(adminId);
    }

    /**
     * Retrieves all registered users in read-only mode.
     *
     * @return a list of all users
     * @throws SQLException if a database error occurs
     */
    public List<UserSummary> getAllUsers() throws SQLException {
        return repository.findAllUsers();
    }

    /**
     * Retrieves all pending seller applications.
     *
     * @return a list of pending seller applications
     * @throws SQLException if a database error occurs
     */
    public List<PendingSeller> getPendingSellers() throws SQLException {
        return repository.findPendingSellers();
    }

    /**
     * Approves a pending seller application.
     *
     * @param adminId      the ID of the approving administrator
     * @param targetUserId the ID of the applicant user
     * @return true if approved successfully
     * @throws SQLException if a database error occurs
     */
    public boolean approveSeller(int adminId, int targetUserId) throws SQLException {
        return repository.processSellerApplication(adminId, targetUserId, true);
    }

    /**
     * Rejects a pending seller application.
     *
     * @param adminId      the ID of the rejecting administrator
     * @param targetUserId the ID of the applicant user
     * @return true if rejected successfully
     * @throws SQLException if a database error occurs
     */
    public boolean rejectSeller(int adminId, int targetUserId) throws SQLException {
        return repository.processSellerApplication(adminId, targetUserId, false);
    }

    /**
     * Retrieves the full audit history of administrative actions.
     *
     * @return a list of action log entries
     * @throws SQLException if a database error occurs
     */
    public List<AdminActionLog> getActionHistory() throws SQLException {
        return repository.findAllActions();
    }

    /**
     * Undoes the most recent action performed by the specified administrator.
     *
     * @param adminId the ID of the administrator
     * @return true if an action was reverted
     * @throws SQLException if a database error occurs
     */
    public boolean undoLastAction(int adminId) throws SQLException {
        return repository.undoLastAction(adminId);
    }
}