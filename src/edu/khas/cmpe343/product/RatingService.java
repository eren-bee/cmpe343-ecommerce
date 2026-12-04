package edu.khas.cmpe343.product;

import edu.khas.cmpe343.config.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Records ratings from customers who purchased a product.
 */
public class RatingService {

    private final String dbPassword;

    /**
     * Creates the rating service.
     *
     * @param dbPassword the MySQL account password
     */
    public RatingService(String dbPassword) {
        this.dbPassword = dbPassword;
    }

    /**
     * Saves or updates a rating after checking for a completed purchase.
     *
     * @param customerId the ID of the customer from the session
     * @param productId the product being rated
     * @param score a score from 1 to 5
     * @return true if the rating was saved, or false if the product was not purchased
     * @throws SQLException if a database operation fails
     */
    public boolean rate(int customerId, int productId, int score)
            throws SQLException {
        if (customerId <= 0 || productId <= 0) {
            throw new IllegalArgumentException("Customer and product IDs must be positive.");
        }
        if (score < 1 || score > 5) {
            throw new IllegalArgumentException("Rating must be between 1 and 5.");
        }

        String purchaseSql =
                "SELECT 1 FROM orders o " +
                "JOIN order_items oi ON oi.order_id = o.id " +
                "WHERE o.customer_id = ? AND oi.product_id = ? " +
                "AND o.status = 'DELIVERED' LIMIT 1";

        String ratingSql =
                "INSERT INTO ratings (user_id, product_id, score) " +
                "VALUES (?, ?, ?) " +
                "ON DUPLICATE KEY UPDATE score = ?, created_at = CURRENT_TIMESTAMP";

        try (Connection connection = DatabaseConnection.open(dbPassword)) {
            connection.setAutoCommit(false);

            try (PreparedStatement purchaseStatement =
                         connection.prepareStatement(purchaseSql)) {
                purchaseStatement.setInt(1, customerId);
                purchaseStatement.setInt(2, productId);

                try (ResultSet resultSet = purchaseStatement.executeQuery()) {
                    if (!resultSet.next()) {
                        connection.rollback();
                        return false;
                    }
                }
            }

            try (PreparedStatement ratingStatement =
                         connection.prepareStatement(ratingSql)) {
                ratingStatement.setInt(1, customerId);
                ratingStatement.setInt(2, productId);
                ratingStatement.setInt(3, score);
                ratingStatement.setInt(4, score);
                ratingStatement.executeUpdate();
            }

            connection.commit();
            return true;
        } catch (SQLException exception) {
            throw exception;
        }
    }
}