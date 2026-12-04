
package edu.khas.cmpe343.history;

import edu.khas.cmpe343.config.DatabaseConnection;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Retrieves purchase history for customers and sales history for sellers.
 */
public final class HistoryRepository {

    private final String dbPassword;

    /**
     * Creates a history repository.
     *
     * @param dbPassword the MySQL account password
     */
    public HistoryRepository(String dbPassword) {
        this.dbPassword = dbPassword;
    }

    /**
     * Retrieves all purchased products belonging to a customer.
     *
     * @param customerId the customer's user ID
     * @return the customer's purchase history, newest orders first
     * @throws SQLException if the database query fails
     */
    public List<PurchaseHistoryEntry> findCustomerPurchases(int customerId)
            throws SQLException {

        String sql = """
                SELECT
                    o.id AS order_id,
                    o.created_at,
                    oi.product_name,
                    oi.quantity,
                    oi.unit_price,
                    oi.vat_percent,
                    oi.line_total,
                    o.items_total,
                    o.shipping_fee,
                    o.discount,
                    o.total
                FROM orders o
                JOIN order_items oi ON o.id = oi.order_id
                WHERE o.customer_id = ?
                ORDER BY o.created_at DESC, o.id DESC, oi.id
                """;

        List<PurchaseHistoryEntry> history = new ArrayList<>();

        try (Connection connection = DatabaseConnection.open(dbPassword);
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, customerId);

            try (ResultSet result = statement.executeQuery()) {

                while (result.next()) {
                    Timestamp timestamp = result.getTimestamp("created_at");

                    history.add(new PurchaseHistoryEntry(
                            result.getInt("order_id"),
                            timestamp.toInstant(),
                            result.getString("product_name"),
                            result.getInt("quantity"),
                            result.getBigDecimal("unit_price"),
                            result.getBigDecimal("vat_percent"),
                            result.getBigDecimal("line_total"),
                            result.getBigDecimal("items_total"),
                            result.getBigDecimal("shipping_fee"),
                            result.getBigDecimal("discount"),
                            result.getBigDecimal("total")
                    ));
                }
            }
        }

        return history;
    }

    /**
     * Retrieves all products sold by a seller.
     *
     * @param sellerId the seller's user ID
     * @return the seller's sales history, newest orders first
     * @throws SQLException if the database query fails
     */
    public List<SalesHistoryEntry> findSellerSales(int sellerId)
            throws SQLException {

        String sql = """
                SELECT
                    o.id AS order_id,
                    o.created_at,
                    u.full_name AS customer_name,
                    oi.product_name,
                    oi.quantity,
                    oi.unit_price,
                    oi.vat_percent,
                    oi.line_total
                FROM order_items oi
                JOIN orders o ON oi.order_id = o.id
                JOIN users u ON o.customer_id = u.id
                WHERE oi.seller_id = ?
                ORDER BY o.created_at DESC, o.id DESC, oi.id
                """;

        List<SalesHistoryEntry> history = new ArrayList<>();

        try (Connection connection = DatabaseConnection.open(dbPassword);
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, sellerId);

            try (ResultSet result = statement.executeQuery()) {

                while (result.next()) {
                    Timestamp timestamp = result.getTimestamp("created_at");

                    history.add(new SalesHistoryEntry(
                            result.getInt("order_id"),
                            timestamp.toInstant(),
                            result.getString("customer_name"),
                            result.getString("product_name"),
                            result.getInt("quantity"),
                            result.getBigDecimal("unit_price"),
                            result.getBigDecimal("vat_percent"),
                            result.getBigDecimal("line_total")
                    ));
                }
            }
        }

        return history;
    }

    /**
     * Represents one product entry in a customer's purchase history.
     *
     * @param orderId the order ID
     * @param createdAt the order creation time
     * @param productName the purchased product name
     * @param quantity the purchased quantity
     * @param unitPrice the price per unit before VAT
     * @param vatPercent the VAT rate applied at checkout, as a percentage
     * @param lineTotal the VAT-inclusive total amount for this product
     * @param itemsTotal the total amount of all items in the order
     * @param shippingFee the shipping fee
     * @param discount the applied discount
     * @param orderTotal the final order amount
     */
    public record PurchaseHistoryEntry(
            int orderId,
            Instant createdAt,
            String productName,
            int quantity,
            BigDecimal unitPrice,
            BigDecimal vatPercent,
            BigDecimal lineTotal,
            BigDecimal itemsTotal,
            BigDecimal shippingFee,
            BigDecimal discount,
            BigDecimal orderTotal
    ) {
    }

    /**
     * Represents one product entry in a seller's sales history.
     *
     * @param orderId the order ID
     * @param createdAt the order creation time
     * @param customerName the purchasing customer's name
     * @param productName the sold product name
     * @param quantity the sold quantity
     * @param unitPrice the price per unit before VAT
     * @param vatPercent the VAT rate applied at checkout, as a percentage
     * @param lineTotal the VAT-inclusive total amount for this product
     */
    public record SalesHistoryEntry(
            int orderId,
            Instant createdAt,
            String customerName,
            String productName,
            int quantity,
            BigDecimal unitPrice,
            BigDecimal vatPercent,
            BigDecimal lineTotal
    ) {
    }
}
