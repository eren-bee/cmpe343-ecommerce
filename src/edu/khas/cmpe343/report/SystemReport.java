package edu.khas.cmpe343.report;

public class SystemReport {
    private final int totalUsers;
    private final int totalCustomers;
    private final int totalSellers;
    private final int totalAdmins;
    private final int pendingSellers;
    private final int approvedSellers;
    private final int rejectedSellers;
    private final int totalAdminActions;
    private final int approveActions;
    private final int rejectActions;
    private final int undoneActions;

    public SystemReport(int totalUsers, int totalCustomers, int totalSellers, int totalAdmins,
                        int pendingSellers, int approvedSellers, int rejectedSellers,
                        int totalAdminActions, int approveActions, int rejectActions, int undoneActions) {
        this.totalUsers = totalUsers;
        this.totalCustomers = totalCustomers;
        this.totalSellers = totalSellers;
        this.totalAdmins = totalAdmins;
        this.pendingSellers = pendingSellers;
        this.approvedSellers = approvedSellers;
        this.rejectedSellers = rejectedSellers;
        this.totalAdminActions = totalAdminActions;
        this.approveActions = approveActions;
        this.rejectActions = rejectActions;
        this.undoneActions = undoneActions;
    }

    public int getTotalUsers() {
        return totalUsers;
    }

    public int getTotalCustomers() {
        return totalCustomers;
    }

    public int getTotalSellers() {
        return totalSellers;
    }

    public int getTotalAdmins() {
        return totalAdmins;
    }

    public int getPendingSellers() {
        return pendingSellers;
    }

    public int getApprovedSellers() {
        return approvedSellers;
    }

    public int getRejectedSellers() {
        return rejectedSellers;
    }

    public int getTotalAdminActions() {
        return totalAdminActions;
    }

    public int getApproveActions() {
        return approveActions;
    }

    public int getRejectActions() {
        return rejectActions;
    }

    public int getUndoneActions() {
        return undoneActions;
    }
}