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

    /**
     * Returns the applicant's user ID.
     *
     * @return the applicant's user ID
     */
    public int getId() {
        return id;
    }

    /**
     * Returns the applicant's login username.
     *
     * @return the applicant's username
     */
    public String getUsername() {
        return username;
    }

    /**
     * Returns the applicant's full name.
     *
     * @return the applicant's full name
     */
    public String getFullName() {
        return fullName;
    }

    /**
     * Returns the applicant's current seller status.
     *
     * @return the seller application status
     */
    public String getSellerStatus() {
        return sellerStatus;
    }
}