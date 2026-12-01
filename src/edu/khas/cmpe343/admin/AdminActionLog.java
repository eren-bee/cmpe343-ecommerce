package edu.khas.cmpe343.admin;

import java.sql.Timestamp;

public class AdminActionLog {
    private int id;
    private int adminId;
    private int targetUserId;
    private String actionType;
    private String previousRole;
    private String previousStatus;
    private boolean undone;
    private Timestamp createdAt;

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

    public int getId() {
        return id;
    }

    public int getAdminId() {
        return adminId;
    }

    public int getTargetUserId() {
        return targetUserId;
    }

    public String getActionType() {
        return actionType;
    }

    public String getPreviousRole() {
        return previousRole;
    }

    public String getPreviousStatus() {
        return previousStatus;
    }

    public boolean isUndone() {
        return undone;
    }

    public Timestamp getCreatedAt() {
        return createdAt;
    }
}