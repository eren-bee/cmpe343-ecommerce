package edu.khas.cmpe343.admin;

import java.sql.Timestamp;

/**
 * Read-only data transfer object representing a registered user in the system.
 */
public class UserSummary {
    private final int id;
    private final String username;
    private final String fullName;
    private final String role;
    private final String sellerStatus;
    private final Timestamp createdAt;

    /**
     * Constructs a new UserSummary instance.
     *
     * @param id           the unique user identifier
     * @param username     the user's login username
     * @param fullName     the user's full name
     * @param role         the user's system role (CUSTOMER, SELLER, ADMIN)
     * @param sellerStatus the user's seller application status
     * @param createdAt    the account creation timestamp
     */
    public UserSummary(int id, String username, String fullName, String role, String sellerStatus, Timestamp createdAt) {
        this.id = id;
        this.username = username;
        this.fullName = fullName;
        this.role = role;
        this.sellerStatus = sellerStatus;
        this.createdAt = createdAt;
    }

    /**
     * Returns the unique user ID.
     *
     * @return the user ID
     */
    public int getId() {
        return id;
    }

    /**
     * Returns the user's login username.
     *
     * @return the username
     */
    public String getUsername() {
        return username;
    }

    /**
     * Returns the user's full name.
     *
     * @return the user's full name
     */
    public String getFullName() {
        return fullName;
    }

    /**
     * Returns the user's system role.
     *
     * @return the user's role
     */
    public String getRole() {
        return role;
    }

    /**
     * Returns the user's seller application status.
     *
     * @return the seller application status
     */
    public String getSellerStatus() {
        return sellerStatus;
    }

    /**
     * Returns the account creation timestamp.
     *
     * @return the creation timestamp
     */
    public Timestamp getCreatedAt() {
        return createdAt;
    }
}