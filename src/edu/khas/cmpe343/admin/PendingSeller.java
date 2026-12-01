package edu.khas.cmpe343.admin;

/**
 * Represents a customer who has applied to become a seller and is awaiting administrative review.
 */
public class PendingSeller {
    private int id;
    private String username;
    private String fullName;
    private String sellerStatus;

    /**
     * Constructs a new PendingSeller instance.
     *
     * @param id           the applicant's unique user ID
     * @param username     the applicant's login username
     * @param fullName     the applicant's full name
     * @param sellerStatus the current seller application status
     */
    public PendingSeller(int id, String username, String fullName, String sellerStatus) {
        this.id = id;
        this.username = username;
        this.fullName = fullName;
        this.sellerStatus = sellerStatus;
    }

    /** @return the applicant's user ID */
    public int getId() {
        return id;
    }

    /** @return the applicant's username */
    public String getUsername() {
        return username;
    }

    /** @return the applicant's full name */
    public String getFullName() {
        return fullName;
    }

    /** @return the seller application status */
    public String getSellerStatus() {
        return sellerStatus;
    }
}