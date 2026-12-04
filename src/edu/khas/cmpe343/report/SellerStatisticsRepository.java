package edu.khas.cmpe343.report;

import edu.khas.cmpe343.config.DatabaseConnection;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Repository that aggregates statistics for a single seller from the
 * products, order_items, orders and ratings tables.
 *
 * <p>Each metric is computed in its own scalar subquery so that joining
 * several one-to-many tables cannot multiply rows and inflate counts or sums.</p>
 */
public class SellerStatisticsRepository {

    /**
     * Revenue and units use the same rows as the seller's sales history:
     * order_items joined with orders and filtered by the snapshot seller_id.
     */
    private static final String STATISTICS_SQL = """
            SELECT
                (SELECT COUNT(*)
                   FROM products p
                  WHERE p.seller_id = ?) AS total_products,
                (SELECT COUNT(*)
                   FROM products p
                  WHERE p.seller_id = ? AND p.is_active = TRUE) AS active_products,
                (SELECT COALESCE(SUM(oi.quantity), 0)
                   FROM order_items oi
                   JOIN orders o ON o.id = oi.order_id
                  WHERE oi.seller_id = ?) AS total_units_sold,
                (SELECT COUNT(DISTINCT oi.order_id)
                   FROM order_items oi
                   JOIN orders o ON o.id = oi.order_id
                  WHERE oi.seller_id = ?) AS total_orders,
                (SELECT COALESCE(SUM(oi.line_total), 0)
                   FROM order_items oi
                   JOIN orders o ON o.id = oi.order_id
                  WHERE oi.seller_id = ?) AS total_revenue,
                (SELECT AVG(r.score)
                   FROM ratings r
                   JOIN products p ON p.id = r.product_id
                  WHERE p.seller_id = ?) AS average_rating,
                (SELECT COUNT(*)
                   FROM ratings r
                   JOIN products p ON p.id = r.product_id
                  WHERE p.seller_id = ?) AS rating_count
            """;

    private static final int SELLER_PARAMETER_COUNT = 7;

    private final String dbPassword;

    /**
     * Creates a repository using the shared database connection settings.
     *
     * @param dbPassword the MySQL database password
     */
    public SellerStatisticsRepository(String dbPassword) {
        this.dbPassword = dbPassword;
    }

    /**
     * Checks in the database whether the given user currently has the SELLER role.
     *
     * @param userId the user ID to check
     * @return true if the user exists and is a seller
     * @throws SQLException if a database access error occurs
     */
    public boolean isSeller(int userId) throws SQLException {
        String sql = "SELECT role FROM users WHERE id = ?";

        try (Connection conn = DatabaseConnection.open(dbPassword);
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && "SELLER".equals(rs.getString("role"));
            }
        }
    }

    /**
     * Aggregates the statistics of one seller. Missing data (no products,
     * no sales or no ratings) results in zero values and a null average rating.
     *
     * @param sellerId the seller's user ID
     * @return the seller's statistics
     * @throws SQLException if a database access error occurs
     */
    public SellerStatistics fetchStatistics(int sellerId) throws SQLException {
        try (Connection conn = DatabaseConnection.open(dbPassword);
             PreparedStatement ps = conn.prepareStatement(STATISTICS_SQL)) {

            for (int i = 1; i <= SELLER_PARAMETER_COUNT; i++) {
                ps.setInt(i, sellerId);
            }

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return new SellerStatistics(0, 0, 0, 0,
                            BigDecimal.ZERO.setScale(2), null, 0);
                }

                BigDecimal revenue = rs.getBigDecimal("total_revenue");
                revenue = revenue == null
                        ? BigDecimal.ZERO.setScale(2)
                        : revenue.setScale(2, RoundingMode.HALF_UP);

                BigDecimal average = rs.getBigDecimal("average_rating");
                if (average != null) {
                    average = average.setScale(2, RoundingMode.HALF_UP);
                }

                return new SellerStatistics(
                        rs.getInt("total_products"),
                        rs.getInt("active_products"),
                        rs.getInt("total_units_sold"),
                        rs.getInt("total_orders"),
                        revenue,
                        average,
                        rs.getInt("rating_count")
                );
            }
        }
    }
}
