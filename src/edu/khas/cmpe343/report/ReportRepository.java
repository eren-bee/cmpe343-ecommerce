package edu.khas.cmpe343.report;

import edu.khas.cmpe343.config.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Repository class responsible for querying aggregated system statistics
 * from the MySQL database for administrative reporting.
 */
public class ReportRepository {
    private final String dbPassword;

    /**
     * Constructs a ReportRepository with the specified database password.
     *
     * @param dbPassword the MySQL database password
     */
    public ReportRepository(String dbPassword) {
        this.dbPassword = dbPassword;
    }

    /**
     * Aggregates user role counts, seller application statuses, and administrative action
     * statistics from the database into a single SystemReport object.
     *
     * @return a SystemReport containing the latest system-wide metrics
     * @throws SQLException if a database access error occurs
     */
    public SystemReport fetchSystemReport() throws SQLException {
        String userStatsSql =
                "SELECT " +
                        "COUNT(*) AS total_users, " +
                        "COALESCE(SUM(CASE WHEN role = 'CUSTOMER' THEN 1 ELSE 0 END), 0) AS total_customers, " +
                        "COALESCE(SUM(CASE WHEN role = 'SELLER' THEN 1 ELSE 0 END), 0) AS total_sellers, " +
                        "COALESCE(SUM(CASE WHEN role = 'ADMIN' THEN 1 ELSE 0 END), 0) AS total_admins, " +
                        "COALESCE(SUM(CASE WHEN seller_status = 'PENDING' THEN 1 ELSE 0 END), 0) AS pending_sellers, " +
                        "COALESCE(SUM(CASE WHEN seller_status = 'APPROVED' THEN 1 ELSE 0 END), 0) AS approved_sellers, " +
                        "COALESCE(SUM(CASE WHEN seller_status = 'REJECTED' THEN 1 ELSE 0 END), 0) AS rejected_sellers " +
                        "FROM users";

        String actionStatsSql =
                "SELECT " +
                        "COUNT(*) AS total_actions, " +
                        "COALESCE(SUM(CASE WHEN action_type = 'APPROVE_SELLER' THEN 1 ELSE 0 END), 0) AS approve_actions, " +
                        "COALESCE(SUM(CASE WHEN action_type = 'REJECT_SELLER' THEN 1 ELSE 0 END), 0) AS reject_actions, " +
                        "COALESCE(SUM(CASE WHEN is_undone = TRUE THEN 1 ELSE 0 END), 0) AS undone_actions " +
                        "FROM admin_actions";

        int totalUsers = 0, totalCustomers = 0, totalSellers = 0, totalAdmins = 0;
        int pendingSellers = 0, approvedSellers = 0, rejectedSellers = 0;
        int totalActions = 0, approveActions = 0, rejectActions = 0, undoneActions = 0;

        try (Connection conn = DatabaseConnection.open(dbPassword)) {
            try (PreparedStatement ps = conn.prepareStatement(userStatsSql);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    totalUsers = rs.getInt("total_users");
                    totalCustomers = rs.getInt("total_customers");
                    totalSellers = rs.getInt("total_sellers");
                    totalAdmins = rs.getInt("total_admins");
                    pendingSellers = rs.getInt("pending_sellers");
                    approvedSellers = rs.getInt("approved_sellers");
                    rejectedSellers = rs.getInt("rejected_sellers");
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(actionStatsSql);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    totalActions = rs.getInt("total_actions");
                    approveActions = rs.getInt("approve_actions");
                    rejectActions = rs.getInt("reject_actions");
                    undoneActions = rs.getInt("undone_actions");
                }
            }
        }

        return new SystemReport(
                totalUsers, totalCustomers, totalSellers, totalAdmins,
                pendingSellers, approvedSellers, rejectedSellers,
                totalActions, approveActions, rejectActions, undoneActions
        );
    }
}