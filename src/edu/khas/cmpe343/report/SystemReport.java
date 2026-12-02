package edu.khas.cmpe343.report;

/**
 * Immutable data transfer object holding aggregated system-wide statistics
 * for users, seller applications, and administrative actions.
 */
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

    /**
     * Constructs a new SystemReport with the aggregated system metrics.
     *
     * @param totalUsers        total number of registered users
     * @param totalCustomers    total number of users with the CUSTOMER role
     * @param totalSellers      total number of users with the SELLER role
     * @param totalAdmins       total number of users with the ADMIN role
     * @param pendingSellers    number of pending seller applications
     * @param approvedSellers   number of approved seller applications
     * @param rejectedSellers   number of rejected seller applications
     * @param totalAdminActions total number of recorded administrative actions
     * @param approveActions    total number of seller approval actions
     * @param rejectActions     total number of seller rejection actions
     * @param undoneActions     total number of reverted administrative actions
     */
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

    /**
     * Returns the total number of registered users.
     *
     * @return total number of registered users
     */
    public int getTotalUsers() {
        return totalUsers;
    }

    /**
     * Returns the total number of customers.
     *
     * @return total number of customers
     */
    public int getTotalCustomers() {
        return totalCustomers;
    }

    /**
     * Returns the total number of sellers.
     *
     * @return total number of sellers
     */
    public int getTotalSellers() {
        return totalSellers;
    }

    /**
     * Returns the total number of administrators.
     *
     * @return total number of administrators
     */
    public int getTotalAdmins() {
        return totalAdmins;
    }

    /**
     * Returns the number of pending seller applications.
     *
     * @return number of pending seller applications
     */
    public int getPendingSellers() {
        return pendingSellers;
    }

    /**
     * Returns the number of approved seller applications.
     *
     * @return number of approved seller applications
     */
    public int getApprovedSellers() {
        return approvedSellers;
    }

    /**
     * Returns the number of rejected seller applications.
     *
     * @return number of rejected seller applications
     */
    public int getRejectedSellers() {
        return rejectedSellers;
    }

    /**
     * Returns the total number of administrative actions.
     *
     * @return total number of administrative actions
     */
    public int getTotalAdminActions() {
        return totalAdminActions;
    }

    /**
     * Returns the number of seller approval actions.
     *
     * @return number of seller approval actions
     */
    public int getApproveActions() {
        return approveActions;
    }

    /**
     * Returns the number of seller rejection actions.
     *
     * @return number of seller rejection actions
     */
    public int getRejectActions() {
        return rejectActions;
    }

    /**
     * Returns the number of undone administrative actions.
     *
     * @return number of undone administrative actions
     */
    public int getUndoneActions() {
        return undoneActions;
    }
}