package edu.khas.cmpe343.admin;

import edu.khas.cmpe343.report.ReportMenu;

import java.sql.SQLException;
import java.util.List;
import java.util.Scanner;

/**
 * Console-based user interface for the Administrator role.
 * Supports reviewing seller applications, viewing action logs, undoing personal admin actions,
 * inspecting registered users, and viewing system-wide reports.
 */
public class AdminMenu {
    private final AdminService adminService;
    private final ReportMenu reportMenu;
    private final Scanner scanner;
    private final int currentAdminId;
    private final String currentAdminName;

    /**
     * Constructs an AdminMenu and resolves the administrator's full name from the database.
     *
     * @param currentAdminId the logged-in administrator's user ID
     * @param dbPassword     the MySQL database password
     * @param scanner        the shared console scanner
     */
    public AdminMenu(int currentAdminId, String dbPassword, Scanner scanner) {
        this(currentAdminId, resolveAdminName(currentAdminId, dbPassword), dbPassword, scanner);
    }

    /**
     * Constructs an AdminMenu with an explicitly provided administrator full name.
     *
     * @param currentAdminId   the logged-in administrator's user ID
     * @param currentAdminName the logged-in administrator's full name
     * @param dbPassword       the MySQL database password
     * @param scanner          the shared console scanner
     */
    public AdminMenu(int currentAdminId, String currentAdminName, String dbPassword, Scanner scanner) {
        this.adminService = new AdminService(dbPassword);
        this.reportMenu = new ReportMenu(dbPassword);
        this.scanner = scanner;
        this.currentAdminId = currentAdminId;
        this.currentAdminName = currentAdminName;
    }

    private static String resolveAdminName(int adminId, String dbPassword) {
        try {
            return new AdminService(dbPassword).getAdminFullName(adminId);
        } catch (SQLException e) {
            return "Admin";
        }
    }

    /**
     * Displays the interactive Administrator menu loop.
     */
    public void show() {
        while (true) {
            System.out.println("\n=== ADMIN PANEL | " + currentAdminName + " ===");
            System.out.println("1. Review Pending Seller Applications");
            System.out.println("2. View Admin Action History");
            System.out.println("3. Undo My Last Admin Action");
            System.out.println("4. View All Users");
            System.out.println("5. View System Reports");
            System.out.println("0. Exit");
            System.out.print("Choice: ");

            String choice = scanner.nextLine().trim();

            if (choice.equals("0")) {
                System.out.println("Exiting Admin Panel.");
                break;
            } else if (choice.equals("1")) {
                handlePendingSellers();
            } else if (choice.equals("2")) {
                handleActionHistory();
            } else if (choice.equals("3")) {
                handleUndoLastAction();
            } else if (choice.equals("4")) {
                handleViewAllUsers();
            } else if (choice.equals("5")) {
                reportMenu.show();
            } else {
                System.out.println("Invalid choice. Try again.");
            }
        }
    }

    private void handlePendingSellers() {
        try {
            List<PendingSeller> pending = adminService.getPendingSellers();
            if (pending.isEmpty()) {
                System.out.println("No pending seller applications.");
                return;
            }

            System.out.println("\n--- Pending Seller Applications ---");
            for (PendingSeller s : pending) {
                System.out.printf("ID: %d | Username: %s | Name: %s | Status: %s%n",
                        s.getId(), s.getUsername(), s.getFullName(), s.getSellerStatus());
            }

            System.out.print("\nEnter User ID to review (or 0 to go back): ");
            int targetId = Integer.parseInt(scanner.nextLine().trim());
            if (targetId == 0) {
                return;
            }

            System.out.print("Action ([A]pprove / [R]eject): ");
            String action = scanner.nextLine().trim().toUpperCase();

            if (action.equals("A")) {
                boolean ok = adminService.approveSeller(currentAdminId, targetId);
                System.out.println(ok ? "Seller approved successfully." : "User not found or not pending.");
            } else if (action.equals("R")) {
                boolean ok = adminService.rejectSeller(currentAdminId, targetId);
                System.out.println(ok ? "Seller rejected successfully." : "User not found or not pending.");
            } else {
                System.out.println("Invalid action.");
            }
        } catch (NumberFormatException e) {
            System.out.println("Please enter a valid numeric ID.");
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
    }

    private void handleActionHistory() {
        try {
            List<AdminActionLog> logs = adminService.getActionHistory();
            if (logs.isEmpty()) {
                System.out.println("No admin actions recorded yet.");
                return;
            }

            System.out.println("\n--- Admin Action History ---");
            for (AdminActionLog log : logs) {
                System.out.printf("Log ID: %d | Admin ID: %d | Target User: %d | Action: %s | Prev: (%s, %s) | Undone: %s | Time: %s%n",
                        log.getId(),
                        log.getAdminId(),
                        log.getTargetUserId(),
                        log.getActionType(),
                        log.getPreviousRole(),
                        log.getPreviousStatus(),
                        log.isUndone() ? "YES" : "NO",
                        log.getCreatedAt());
            }
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
    }

    private void handleUndoLastAction() {
        try {
            boolean undone = adminService.undoLastAction(currentAdminId);
            if (undone) {
                System.out.println("Your last admin action was undone successfully.");
            } else {
                System.out.println("No undoable admin action found for your account.");
            }
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
    }

    private void handleViewAllUsers() {
        try {
            List<UserSummary> users = adminService.getAllUsers();
            if (users.isEmpty()) {
                System.out.println("No registered users found.");
                return;
            }

            System.out.println("\n--- All Registered Users (Read-Only) ---");
            for (UserSummary u : users) {
                System.out.printf("ID: %d | Username: %s | Name: %s | Role: %s | Seller Status: %s | Created: %s%n",
                        u.getId(),
                        u.getUsername(),
                        u.getFullName(),
                        u.getRole(),
                        u.getSellerStatus(),
                        u.getCreatedAt());
            }
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
    }

    /**
     * Standalone entry point for testing the Administrator panel directly.
     *
     * @param args command-line arguments (unused)
     */
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        System.out.print("Enter MySQL password for myuser: ");
        String password = scanner.nextLine();
        new AdminMenu(1, password, scanner).show();
    }
}