package edu.khas.cmpe343.admin;

public class PendingSeller {
    private int id;
    private String username;
    private String fullName;
    private String sellerStatus;

    public PendingSeller(int id, String username, String fullName, String sellerStatus) {
        this.id = id;
        this.username = username;
        this.fullName = fullName;
        this.sellerStatus = sellerStatus;
    }

    public int getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getFullName() {
        return fullName;
    }

    public String getSellerStatus() {
        return sellerStatus;
    }
}