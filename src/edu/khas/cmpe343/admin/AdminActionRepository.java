package edu.khas.cmpe343.admin;

import edu.khas.cmpe343.config.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class AdminActionRepository {
    private final String dbPassword;

    public AdminActionRepository(String dbPassword) {
        this.dbPassword = dbPassword;
    }

    public List<PendingSeller> findPendingSellers() throws SQLException {
        List<PendingSeller> list = new ArrayList<>();
        String sql = "SELECT id, username, full_name, seller_status FROM users WHERE seller_status = 'PENDING'";

        try (Connection conn = DatabaseConnection.open(dbPassword);
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                list.add(new PendingSeller(
                        rs.getInt("id"),
                        rs.getString("username"),
                        rs.getString("full_name"),
                        rs.getString("seller_status")
                ));
            }
        }
        return list;
    }

    public boolean processSellerApplication(int adminId, int targetUserId, boolean approve) throws SQLException {
        String selectSql = "SELECT role, seller_status FROM users WHERE id = ? AND seller_status = 'PENDING'";
        String updateSql = "UPDATE users SET role = ?, seller_status = ? WHERE id = ?";
        String insertLogSql = "INSERT INTO admin_actions (admin_id, target_user_id, action_type, previous_role, previous_status) VALUES (?, ?, ?, ?, ?)";

        try (Connection conn = DatabaseConnection.open(dbPassword)) {
            conn.setAutoCommit(false);

            String prevRole;
            String prevStatus;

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
            String actionType = approve ? "APPROVE_SELLER" : "REJECT_SELLER";

            try (PreparedStatement updatePs = conn.prepareStatement(updateSql)) {
                updatePs.setString(1, newRole);
                updatePs.setString(2, newStatus);
                updatePs.setInt(3, targetUserId);
                updatePs.executeUpdate();
            }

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
        }
    }

    public List<AdminActionLog> findAllActions() throws SQLException {
        List<AdminActionLog> logs = new ArrayList<>();
        String sql = "SELECT id, admin_id, target_user_id, action_type, previous_role, previous_status, is_undone, created_at " +
                "FROM admin_actions ORDER BY id DESC";

        try (Connection conn = DatabaseConnection.open(dbPassword);
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                logs.add(new AdminActionLog(
                        rs.getInt("id"),
                        rs.getInt("admin_id"),
                        rs.getInt("target_user_id"),
                        rs.getString("action_type"),
                        rs.getString("previous_role"),
                        rs.getString("previous_status"),
                        rs.getBoolean("is_undone"),
                        rs.getTimestamp("created_at")
                ));
            }
        }
        return logs;
    }

    public boolean undoLastAction() throws SQLException {
        String findLastSql = "SELECT id, target_user_id, previous_role, previous_status " +
                "FROM admin_actions WHERE is_undone = FALSE ORDER BY id DESC LIMIT 1";
        String revertUserSql = "UPDATE users SET role = ?, seller_status = ? WHERE id = ?";
        String markUndoneSql = "UPDATE admin_actions SET is_undone = TRUE WHERE id = ?";

        try (Connection conn = DatabaseConnection.open(dbPassword)) {
            conn.setAutoCommit(false);

            int actionId;
            int targetUserId;
            String prevRole;
            String prevStatus;

            try (PreparedStatement findPs = conn.prepareStatement(findLastSql);
                 ResultSet rs = findPs.executeQuery()) {
                if (!rs.next()) {
                    conn.rollback();
                    return false;
                }
                actionId = rs.getInt("id");
                targetUserId = rs.getInt("target_user_id");
                prevRole = rs.getString("previous_role");
                prevStatus = rs.getString("previous_status");
            }

            try (PreparedStatement revertPs = conn.prepareStatement(revertUserSql)) {
                revertPs.setString(1, prevRole);
                revertPs.setString(2, prevStatus);
                revertPs.setInt(3, targetUserId);
                revertPs.executeUpdate();
            }

            try (PreparedStatement markPs = conn.prepareStatement(markUndoneSql)) {
                markPs.setInt(1, actionId);
                markPs.executeUpdate();
            }

            conn.commit();
            return true;
        }
    }
}