package edu.khas.cmpe343.cart;

import edu.khas.cmpe343.config.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/** Stores shopping carts and provides access within a checkout transaction. */
public final class CartRepository {
    private final String dbPassword;

    /**
     * Creates the repository for the configured MySQL account.
     *
     * @param dbPassword the MySQL account password
     */
    public CartRepository(String dbPassword) {
        this.dbPassword = dbPassword;
    }

    /**
     * Lists the customer's product IDs and quantities.
     *
     * @param customerId the signed-in customer
     * @return cart snapshot in product ID order
     * @throws SQLException if the database query fails
     */
    public Cart findCart(int customerId) throws SQLException {
        try (Connection connection = DatabaseConnection.open(dbPassword)) {
            return findItems(connection, customerId, false);
        }
    }

    /**
     * Locks the customer's cart rows for pricing and purchase.
     *
     * @param connection the checkout transaction
     * @param customerId the signed-in customer
     * @return cart snapshot in product ID order
     * @throws SQLException if the database query fails
     */
    public Cart findForUpdate(Connection connection, int customerId)
            throws SQLException {
        return findItems(connection, customerId, true);
    }

    private Cart findItems(Connection connection, int customerId, boolean lock)
            throws SQLException {
        String sql = """
                SELECT product_id, quantity
                FROM cart_items
                WHERE user_id = ?
                ORDER BY product_id
                """;

        if (lock) {
            sql += " FOR UPDATE";
        }

        Cart cart = new Cart();

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, customerId);

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    cart.addItem(result.getInt("product_id"), result.getInt("quantity"));
                }
            }
        }

        return cart;
    }

    /**
     * Removes the purchased rows and verifies that checkout cleared the expected cart.
     *
     * @param connection the checkout transaction
     * @param customerId the signed-in customer
     * @param expectedItems the number of distinct products purchased
     * @throws SQLException if the delete fails or the row count differs
     */
    public void clear(Connection connection, int customerId, int expectedItems) throws SQLException {
        String sql = "DELETE FROM cart_items WHERE user_id = ?";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, customerId);

            if (statement.executeUpdate() != expectedItems) {
                throw new SQLException("The cart changed during checkout.");
            }
        }
    }

    /**
     * Adds the requested quantity to the customer's cart.
     *
     * @param customerId the signed-in customer
     * @param productId the product to add
     * @param quantity the number of units to add
     * @throws SQLException if the cart cannot be saved
     */
    public void add(int customerId, int productId, int quantity) throws SQLException {
        saveQuantity(customerId, productId, quantity, true);
    }

    /**
     * Replaces the quantity of a product already in the cart.
     *
     * @param customerId the signed-in customer
     * @param productId the product to change
     * @param quantity the new quantity
     * @throws SQLException if the cart cannot be saved
     */
    public void changeQuantity(int customerId, int productId, int quantity) throws SQLException {
        saveQuantity(customerId, productId, quantity, false);
    }

    /**
     * Removes one product from the customer's cart.
     *
     * @param customerId the signed-in customer
     * @param productId the product to remove
     * @return whether the product was in the cart
     * @throws SQLException if the delete fails
     */
    public boolean remove(int customerId, int productId) throws SQLException {
        String sql = "DELETE FROM cart_items WHERE user_id = ? AND product_id = ?";
        try (Connection connection = DatabaseConnection.open(dbPassword);
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, customerId);
            statement.setInt(2, productId);
            return statement.executeUpdate() == 1;
        }
    }

    private void saveQuantity(int customerId, int productId, int quantity, boolean add)
            throws SQLException {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive.");
        }

        try (Connection connection = DatabaseConnection.open(dbPassword)) {
            connection.setAutoCommit(false);

            try {
                int current = findQuantityForUpdate(connection, customerId, productId);
                if (!add && current == 0) {
                    throw new IllegalArgumentException("That product is not in your cart.");
                }

                long requested = add ? (long) current + quantity : quantity;
                if (requested > findAvailableStock(connection, productId)) {
                    throw new IllegalArgumentException("Insufficient stock for that quantity.");
                }

                writeQuantity(connection, customerId, productId, (int) requested, current > 0);
                connection.commit();
            } catch (SQLException | RuntimeException error) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackError) {
                    error.addSuppressed(rollbackError);
                }
                throw error;
            }
        }
    }

    private int findQuantityForUpdate(Connection connection, int customerId, int productId)
            throws SQLException {
        String sql = "SELECT quantity FROM cart_items WHERE user_id = ? AND product_id = ? FOR UPDATE";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, customerId);
            statement.setInt(2, productId);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? result.getInt("quantity") : 0;
            }
        }
    }

    private int findAvailableStock(Connection connection, int productId) throws SQLException {
        String sql = """
                SELECT p.stock_quantity FROM products p
                JOIN users s ON s.id = p.seller_id
                WHERE p.id = ? AND p.is_active = TRUE
                  AND s.role = 'SELLER' AND s.seller_status = 'APPROVED'
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, productId);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new IllegalArgumentException("That product is unavailable.");
                }
                return result.getInt("stock_quantity");
            }
        }
    }

    private void writeQuantity(Connection connection, int customerId, int productId, int quantity,
                               boolean existing) throws SQLException {
        String sql = existing
                ? "UPDATE cart_items SET quantity = ? WHERE user_id = ? AND product_id = ?"
                : "INSERT INTO cart_items (quantity, user_id, product_id) VALUES (?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, quantity);
            statement.setInt(2, customerId);
            statement.setInt(3, productId);
            statement.executeUpdate();
        }
    }
}
