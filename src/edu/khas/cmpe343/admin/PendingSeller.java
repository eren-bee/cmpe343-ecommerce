package edu.khas.cmpe343.admin;

/**
 * Represents a customer who has applied to become a seller and is awaiting administrative review.
 */
public class PendingSeller {
    private int id;
    private String username;
    private String fullName;
    private final String sellerStatus;
    private final String storeName;

    /**
     * Constructs a new PendingSeller instance.
     *
     * @param id           the applicant's unique user ID
     * @param username     the applicant's login username
     * @param fullName     the applicant's full name
     * @param sellerStatus the current seller application status
     * @param storeName store name supplied at registration, if any
     */
    public PendingSeller(int id, String username, String fullName, String sellerStatus, String storeName) {
        this.id = id;
        this.username = username;
        this.fullName = fullName;
        this.sellerStatus = sellerStatus;
        this.storeName = storeName;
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

    /** @return the store name supplied by the applicant, or null */
    public String getStoreName() {
        return storeName;
    }
}