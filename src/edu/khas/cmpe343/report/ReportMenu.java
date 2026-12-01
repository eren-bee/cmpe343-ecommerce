package edu.khas.cmpe343.report;

import java.sql.SQLException;

public class ReportMenu {
    private final ReportService reportService;

    public ReportMenu(String dbPassword) {
        this.reportService = new ReportService(dbPassword);
    }

    public void show() {
        try {
            SystemReport r = reportService.generateSystemReport();

            System.out.println("\n=== SYSTEM REPORTS ===");
            System.out.println("--- Users & Roles ---");
            System.out.printf("Total Users      : %d%n", r.getTotalUsers());
            System.out.printf("Customers        : %d%n", r.getTotalCustomers());
            System.out.printf("Sellers          : %d%n", r.getTotalSellers());
            System.out.printf("Admins           : %d%n", r.getTotalAdmins());

            System.out.println("\n--- Seller Applications ---");
            System.out.printf("Pending          : %d%n", r.getPendingSellers());
            System.out.printf("Approved         : %d%n", r.getApprovedSellers());
            System.out.printf("Rejected         : %d%n", r.getRejectedSellers());

            System.out.println("\n--- Admin Activity ---");
            System.out.printf("Total Actions    : %d%n", r.getTotalAdminActions());
            System.out.printf("Approvals        : %d%n", r.getApproveActions());
            System.out.printf("Rejections       : %d%n", r.getRejectActions());
            System.out.printf("Undone Actions   : %d%n", r.getUndoneActions());
        } catch (SQLException e) {
            System.out.println("Database error while generating report: " + e.getMessage());
        }
    }
}