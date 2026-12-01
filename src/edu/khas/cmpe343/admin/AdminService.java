package edu.khas.cmpe343.admin;

import java.sql.SQLException;
import java.util.List;

public class AdminService {
    private final AdminActionRepository repository;

    public AdminService(String dbPassword) {
        this.repository = new AdminActionRepository(dbPassword);
    }

    public List<PendingSeller> getPendingSellers() throws SQLException {
        return repository.findPendingSellers();
    }

    public boolean approveSeller(int adminId, int targetUserId) throws SQLException {
        return repository.processSellerApplication(adminId, targetUserId, true);
    }

    public boolean rejectSeller(int adminId, int targetUserId) throws SQLException {
        return repository.processSellerApplication(adminId, targetUserId, false);
    }

    public List<AdminActionLog> getActionHistory() throws SQLException {
        return repository.findAllActions();
    }

    public boolean undoLastAction() throws SQLException {
        return repository.undoLastAction();
    }
}