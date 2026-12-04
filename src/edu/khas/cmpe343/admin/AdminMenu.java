package edu.khas.cmpe343.admin;

import edu.khas.cmpe343.report.ReportMenu;

import java.sql.SQLException;
import java.util.List;
import java.util.Scanner;

/**
 * Console-based user interface for the Administrator role.
 * Supports reviewing seller applications, viewing action logs, undoing personal admin actions
 * with confirmation, inspecting/filtering registered users, and viewing system-wide reports.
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
            String name = new AdminService(dbPassword).getAdminFullName(adminId);
            return name == null ? "Admin" : name;
        } catch (SQLException | IllegalArgumentException e) {
            return "Admin";
        }
    }

    /**
     * Verifies in the database that the current user is still an administrator.
     *
     * @return true if the user may use the admin panel
     */
    private boolean isStillAdmin() {
        try {
            if (adminService.isAuthorizedAdmin(currentAdminId)) {
                return true;
            }
            System.out.println("Access denied. ADMIN role is required.");
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
        return false;
    }

    /**
     * Displays the interactive Administrator menu loop.
     * Administrator rights are re-checked in the database before every operation.
     */
    public void show() {
        while (true) {
            if (!isStillAdmin()) {
                return;
            }

            System.out.println("\n=== ADMIN PANEL | " + currentAdminName + " ===");
            System.out.println("1. Review Pending Seller Applications");
            System.out.println("2. View Admin Action History");
            System.out.println("3. Undo My Last Admin Action");
            System.out.println("4. View / Filter Users");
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
                if (!handleViewUsers()) {
                    return;
                }
            } else if (choice.equals("5")) {
                if (!isStillAdmin()) {
                    return;
                }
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
        } catch (IllegalArgumentException | SecurityException e) {
            System.out.println(e.getMessage());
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
            AdminActionLog lastAction = adminService.getLastUndoableAction(currentAdminId);
            if (lastAction == null) {
                System.out.println("No undoable admin action found for your account.");
                return;
            }

            System.out.println("\n--- Last Undoable Action ---");
            System.out.printf("Log ID: %d | Target User: %d | Action: %s | Revert To: (%s, %s) | Time: %s%n",
                    lastAction.getId(),
                    lastAction.getTargetUserId(),
                    lastAction.getActionType(),
                    lastAction.getPreviousRole(),
                    lastAction.getPreviousStatus(),
                    lastAction.getCreatedAt());

            System.out.print("Are you sure you want to undo this action? (Y/N): ");
            String confirm = scanner.nextLine().trim().toUpperCase();

            if (!confirm.equals("Y")) {
                System.out.println("Undo cancelled.");
                return;
            }

            boolean undone = adminService.undoLastAction(currentAdminId);
            System.out.println(undone
                    ? "Your last admin action was undone successfully."
                    : "Could not undo the action.");
        } catch (IllegalStateException | IllegalArgumentException | SecurityException e) {
            System.out.println("Undo not possible. " + e.getMessage());
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
    }

    private boolean handleViewUsers() {
        while (true) {
            if (!isStillAdmin()) {
                return false;
            }

            System.out.println("\n--- View / Filter Users (Read-Only) ---");
            System.out.println("1. List All Users");
            System.out.println("2. Filter by Role (CUSTOMER / SELLER / ADMIN)");
            System.out.println("3. Search by Username or Name");
            System.out.println("0. Back");
            System.out.print("Choice: ");

            String subChoice = scanner.nextLine().trim();

            if (subChoice.equals("0")) {
                return true;
            }

            try {
                List<UserSummary> users;
                if (subChoice.equals("1")) {
                    if (!isStillAdmin()) {
                        return false;
                    }
                    users = adminService.getAllUsers();
                } else if (subChoice.equals("2")) {
                    System.out.print("Enter role (CUSTOMER / SELLER / ADMIN): ");
                    String role = scanner.nextLine().trim().toUpperCase();
                    if (!role.equals("CUSTOMER") && !role.equals("SELLER") && !role.equals("ADMIN")) {
                        System.out.println("Invalid role. Please enter CUSTOMER, SELLER, or ADMIN.");
                        continue;
                    }
                    if (!isStillAdmin()) {
                        return false;
                    }
                    users = adminService.getUsersByRole(role);
                } else if (subChoice.equals("3")) {
                    System.out.print("Enter username or name keyword: ");
                    String keyword = scanner.nextLine().trim();
                    if (keyword.isEmpty()) {
                        System.out.println("Search keyword cannot be empty.");
                        continue;
                    }
                    if (!isStillAdmin()) {
                        return false;
                    }
                    users = adminService.searchUsers(keyword);
                } else {
                    System.out.println("Invalid choice. Try again.");
                    continue;
                }

                printUserList(users);
            } catch (IllegalArgumentException e) {
                System.out.println(e.getMessage());
            } catch (SQLException e) {
                System.out.println("Database error: " + e.getMessage());
            }
        }
    }

    private void printUserList(List<UserSummary> users) {
        if (users.isEmpty()) {
            System.out.println("No matching users found.");
            return;
        }

        System.out.println("\n--- Matching Users ---");
        for (UserSummary u : users) {
            System.out.printf("ID: %d | Username: %s | Name: %s | Role: %s | Seller Status: %s | Created: %s%n",
                    u.getId(),
                    u.getUsername(),
                    u.getFullName(),
                    u.getRole(),
                    u.getSellerStatus(),
                    u.getCreatedAt());
        }
    }

    /**
     * Standalone entry point for testing the Administrator panel directly.
     * The administrator ID is entered at runtime and verified against the database.
     *
     * @param args command-line arguments (unused)
     */
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        System.out.print("Enter MySQL password for myuser: ");
        String password = scanner.nextLine();
        System.out.print("Enter your administrator user ID: ");
        try {
            int adminId = Integer.parseInt(scanner.nextLine().trim());
            new AdminMenu(adminId, password, scanner).show();
        } catch (NumberFormatException e) {
            System.out.println("Please enter a valid numeric ID.");
        }
    }
}