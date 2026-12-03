package edu.khas.cmpe343.checkout;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.List;

/** Saves order headers and their product details. */
final class OrderRepository {

    /**
     * Saves a new order and its items using the checkout transaction.
     *
     * @param connection the checkout transaction connection
     * @param customerId the buyer's user ID
     * @param summary the confirmed price summary
     * @param items the purchased products and their prices
     * @return the saved order with its generated ID and creation time
     * @throws SQLException if the order or any item cannot be saved
     */
    Order insert(Connection connection, int customerId, PriceSummary summary,
                 List<OrderItem> items) throws SQLException {
        String sql = """
                INSERT INTO orders (customer_id, items_total, shipping_fee, discount, total)
                VALUES (?, ?, ?, ?, ?)
                """;

        int orderId;

        try (PreparedStatement statement =
                     connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, customerId);
            statement.setBigDecimal(2, summary.itemsTotal());
            statement.setBigDecimal(3, summary.shippingFee());
            statement.setBigDecimal(4, summary.discount());
            statement.setBigDecimal(5, summary.total());
            statement.executeUpdate();

            try (ResultSet result = statement.getGeneratedKeys()) {
                if (!result.next()) {
                    throw new SQLException("The database did not return an order ID.");
                }
                orderId = result.getInt(1);
            }
        }

        insertItems(connection, orderId, items);
        return new Order(orderId, customerId, readCreatedAt(connection, orderId), summary);
    }

    private void insertItems(Connection connection, int orderId, List<OrderItem> items)
            throws SQLException {
        String sql = """
                INSERT INTO order_items
                    (order_id, product_id, seller_id, product_name, quantity,
                     unit_price, vat_percent, line_total)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (OrderItem item : items) {
                statement.setInt(1, orderId);
                statement.setInt(2, item.productId());
                statement.setInt(3, item.sellerId());
                statement.setString(4, item.productName());
                statement.setInt(5, item.quantity());
                statement.setBigDecimal(6, item.unitPrice());
                statement.setBigDecimal(7, item.vatPercent());
                statement.setBigDecimal(8, item.lineTotal());
                statement.addBatch();
            }

            statement.executeBatch();
        }
    }

    private Instant readCreatedAt(Connection connection, int orderId) throws SQLException {
        String sql = "SELECT created_at FROM orders WHERE id = ?";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, orderId);

            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new SQLException("The new order could not be read.");
                }
                return result.getTimestamp("created_at").toInstant();
            }
        }
    }
}