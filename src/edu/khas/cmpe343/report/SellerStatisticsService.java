package edu.khas.cmpe343.report;

import java.sql.SQLException;

/**
 * Service layer for seller statistics. It verifies that the requesting user is
 * currently a seller before returning that seller's own statistics.
 */
public class SellerStatisticsService {
    private final SellerStatisticsRepository repository;

    /**
     * Creates a seller statistics service connected to the database.
     *
     * @param dbPassword the MySQL database password
     */
    public SellerStatisticsService(String dbPassword) {
        this.repository = new SellerStatisticsRepository(dbPassword);
    }

    /**
     * Returns the statistics of the signed-in seller.
     *
     * @param sellerId the signed-in seller's user ID taken from the session
     * @return the seller's own statistics
     * @throws SQLException if a database access error occurs
     * @throws IllegalArgumentException if the ID is not positive
     * @throws SecurityException if the user is not currently a seller
     */
    public SellerStatistics getStatistics(int sellerId) throws SQLException {
        if (sellerId <= 0) {
            throw new IllegalArgumentException("Seller ID must be greater than zero.");
        }

        if (!repository.isSeller(sellerId)) {
            throw new SecurityException("Access denied. SELLER role is required.");
        }

        return repository.fetchStatistics(sellerId);
    }
}
