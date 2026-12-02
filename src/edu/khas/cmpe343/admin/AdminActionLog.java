package edu.khas.cmpe343.admin;

import java.sql.Timestamp;

/**
 * Represents a single administrative action record stored in the audit log.
 */
public class AdminActionLog {
    private int id;
    private int adminId;
    private int targetUserId;
    private String actionType;
    private String previousRole;
    private String previousStatus;
    private boolean undone;
    private Timestamp createdAt;

    /**
     * Constructs a new AdminActionLog entry.
     *
     * @param id             the unique log entry identifier
     * @param adminId        the ID of the administrator who performed the action
     * @param targetUserId   the ID of the user affected by the action
     * @param actionType     the type of action performed (e.g., APPROVE_SELLER, REJECT_SELLER)
     * @param previousRole   the target user's role before the action
     * @param previousStatus the target user's seller status before the action
     * @param undone         whether this action has been reverted
     * @param createdAt      the timestamp when the action was recorded
     */
    public AdminActionLog(int id, int adminId, int targetUserId, String actionType,
                          String previousRole, String previousStatus, boolean undone, Timestamp createdAt) {
        this.id = id;
        this.adminId = adminId;
        this.targetUserId = targetUserId;
        this.actionType = actionType;
        this.previousRole = previousRole;
        this.previousStatus = previousStatus;
        this.undone = undone;
        this.createdAt = createdAt;
    }

    /**
     * Returns the unique log entry ID.
     *
     * @return the log entry ID
     */
    public int getId() {
        return id;
    }

    /**
     * Returns the ID of the administrator who performed the action.
     *
     * @return the administrator's user ID
     */
    public int getAdminId() {
        return adminId;
    }

    /**
     * Returns the ID of the user affected by the action.
     *
     * @return the affected user's ID
     */
    public int getTargetUserId() {
        return targetUserId;
    }

    /**
     * Returns the type of administrative action performed.
     *
     * @return the action type
     */
    public String getActionType() {
        return actionType;
    }

    /**
     * Returns the target user's role before the action.
     *
     * @return the target user's previous role
     */
    public String getPreviousRole() {
        return previousRole;
    }

    /**
     * Returns the target user's seller status before the action.
     *
     * @return the target user's previous seller status
     */
    public String getPreviousStatus() {
        return previousStatus;
    }

    /**
     * Indicates whether this action has been undone.
     *
     * @return true if the action has been undone, false otherwise
     */
    public boolean isUndone() {
        return undone;
    }

    /**
     * Returns the timestamp when the action was recorded.
     *
     * @return the timestamp when the action occurred
     */
    public Timestamp getCreatedAt() {
        return createdAt;
    }
}