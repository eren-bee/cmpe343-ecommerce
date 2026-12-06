package edu.khas.cmpe343.product;

import edu.khas.cmpe343.config.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Reads and updates product records in the database.
 */
public class ProductRepository {

    /** Fields that can be used to sort catalog results. */
    public enum SortField {
        /** Sorts using product names. */
        NAME("p.name"),
        /** Sorts using the price before VAT. */
        PRICE("p.unit_price"),
        /** Sorts using the average rating. */
        RATING("average_rating");

        private final String sqlColumn;

        SortField(String sqlColumn) {
            this.sqlColumn = sqlColumn;
        }
    }

    /** Sort order for catalog results. */
    public enum SortDirection {
        /** Shows lower values first. */
        ASCENDING("ASC"),
        /** Shows higher values first. */
        DESCENDING("DESC");

        private final String sqlOrder;

        SortDirection(String sqlOrder) {
            this.sqlOrder = sqlOrder;
        }
    }

    private static final String PRODUCT_SELECT =
            "SELECT p.id, p.seller_id, p.name, p.category, p.unit_price, " +
            "p.vat_percent, p.stock_quantity, p.product_condition, p.is_active, " +
            "COALESCE(AVG(r.score), 0.00) AS average_rating " +
            "FROM products p LEFT JOIN ratings r ON r.product_id = p.id ";

    private static final String PRODUCT_GROUP_BY =
            " GROUP BY p.id, p.seller_id, p.name, p.category, p.unit_price, " +
            "p.vat_percent, p.stock_quantity, p.product_condition, p.is_active ";

    private static final String APPROVED_SELLER =
            "s.role = 'SELLER' AND s.seller_status = 'APPROVED'";

    private final String dbPassword;

    /**
     * Creates a repository that uses the project database.
     *
     * @param dbPassword the MySQL account password
     */
    public ProductRepository(String dbPassword) {
        this.dbPassword = dbPassword;
    }

    /**
     * Searches active products by name and sorts the results.
     *
     * @param name text to search for
     * @param field field used for sorting
     * @param direction sort direction
     * @return matching products
     * @throws SQLException if the database query fails
     */
    public List<Product> search(String name, SortField field,
                                SortDirection direction) throws SQLException {
        String searchText = name == null ? "" : name.trim();

        String whereClause =
                "JOIN users s ON s.id = p.seller_id WHERE p.is_active = TRUE AND "
                        + APPROVED_SELLER + " AND p.name LIKE ? ESCAPE '!' ";

        String orderBy = field.sqlColumn + " " + direction.sqlOrder + ", p.id";

        String literal = searchText.replace("!", "!!").replace("%", "!%").replace("_", "!_");
        return queryProducts(whereClause, "%" + literal + "%", orderBy);
    }

    /**
     * Returns all products for the read-only admin product list.
     *
     * @return all products, including inactive ones
     * @throws SQLException if the database query fails
     */
    public List<Product> listAllForAdmin() throws SQLException {
        return queryProducts("", null, "p.name ASC");
    }

    /**
     * Returns products owned by one seller.
     *
     * @param sellerId the seller's user ID
     * @return products belonging to the seller
     * @throws SQLException if the database query fails
     */
    public List<Product> findBySellerId(int sellerId) throws SQLException {
        String whereClause = "WHERE p.seller_id = ? ";

        return queryProducts(whereClause, sellerId, "p.id DESC");
    }

    /**
     * Adds a product for the seller in the current session.
     *
     * @param sellerId the seller's user ID from the session
     * @param product the product details
     * @return the ID assigned to the new product
     * @throws SQLException if the insert fails
     */
    public int addProduct(int sellerId, Product product) throws SQLException {
        String sql =
                "INSERT INTO products " +
                "(seller_id, name, category, unit_price, vat_percent, " +
                "stock_quantity, product_condition, is_active) " +
                "SELECT s.id, ?, ?, ?, ?, ?, ?, TRUE FROM users s WHERE s.id = ? AND "
                        + APPROVED_SELLER;

        try (Connection connection = DatabaseConnection.open(dbPassword);
             PreparedStatement statement = connection.prepareStatement(
                     sql, Statement.RETURN_GENERATED_KEYS)) {

            statement.setString(1, product.getName());
            statement.setString(2, product.getCategory().name());
            statement.setBigDecimal(3, product.getUnitPrice());
            statement.setBigDecimal(4, product.getVatPercent());
            statement.setInt(5, product.getStockQuantity());
            statement.setString(6, product.getProductCondition().name());
            statement.setInt(7, sellerId);

            if (statement.executeUpdate() != 1) {
                throw new IllegalArgumentException("An approved seller account is required.");
            }

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }

        throw new SQLException("The product was added, but its ID was not returned.");
    }

    /**
     * Updates a product only when it belongs to the current seller.
     *
     * @param sellerId the seller's user ID from the session
     * @param product the updated product details
     * @param expectedStock quantity displayed before editing
     * @return true if a row was updated
     * @throws SQLException if the update fails
     */
    public boolean updateOwnProduct(int sellerId, Product product, int expectedStock)
            throws SQLException {
        String sql =
                "UPDATE products p JOIN users s ON s.id = p.seller_id " +
                "SET p.name = ?, p.category = ?, p.unit_price = ?, " +
                "p.vat_percent = ?, p.stock_quantity = ?, p.product_condition = ? " +
                "WHERE p.id = ? AND p.seller_id = ? AND p.is_active = TRUE " +
                "AND p.stock_quantity = ? AND " + APPROVED_SELLER;

        try (Connection connection = DatabaseConnection.open(dbPassword);
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, product.getName());
            statement.setString(2, product.getCategory().name());
            statement.setBigDecimal(3, product.getUnitPrice());
            statement.setBigDecimal(4, product.getVatPercent());
            statement.setInt(5, product.getStockQuantity());
            statement.setString(6, product.getProductCondition().name());
            statement.setInt(7, product.getId());
            statement.setInt(8, sellerId);
            statement.setInt(9, expectedStock);

            return statement.executeUpdate() == 1;
        }
    }

    /**
     * Hides a product without deleting its order history.
     *
     * @param sellerId the seller's user ID from the session
     * @param productId the product to remove from sale
     * @return true if a row was updated
     * @throws SQLException if the update fails
     */
    public boolean deactivateOwnProduct(int sellerId, int productId)
            throws SQLException {
        String sql =
                "UPDATE products p JOIN users s ON s.id = p.seller_id SET p.is_active = FALSE " +
                "WHERE p.id = ? AND p.seller_id = ? AND p.is_active = TRUE AND " + APPROVED_SELLER;

        try (Connection connection = DatabaseConnection.open(dbPassword);
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, productId);
            statement.setInt(2, sellerId);

            return statement.executeUpdate() == 1;
        }
    }

    /**
     * Reads and locks a product inside an existing transaction.
     *
     * @param tx the transaction connection opened by the caller
     * @param productId the product ID
     * @return the product if it exists
     * @throws SQLException if the query fails
     */
    public Optional<Product> findForUpdate(Connection tx, int productId)
            throws SQLException {
        String sql =
                "SELECT p.id, p.seller_id, p.name, p.category, p.unit_price, p.vat_percent, " +
                "p.stock_quantity, p.product_condition, p.is_active, 0.00 AS average_rating " +
                "FROM products p JOIN users s ON s.id = p.seller_id WHERE p.id = ? AND "
                        + APPROVED_SELLER + " FOR UPDATE";

        try (PreparedStatement statement = tx.prepareStatement(sql)) {
            statement.setInt(1, productId);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return Optional.of(mapProduct(resultSet));
                }
            }
        }

        return Optional.empty();
    }

    /**
     * Reduces stock only when enough units are available.
     *
     * @param tx the transaction connection opened by the caller
     * @param productId the product ID
     * @param quantity the number of units to remove
     * @return true if the stock was reduced
     * @throws SQLException if the update fails
     */
    public boolean decreaseStock(Connection tx, int productId, int quantity)
            throws SQLException {
        if (quantity <= 0) {
            return false;
        }

        String sql =
                "UPDATE products SET stock_quantity = stock_quantity - ? " +
                "WHERE id = ? AND is_active = TRUE AND stock_quantity >= ?";

        try (PreparedStatement statement = tx.prepareStatement(sql)) {
            statement.setInt(1, quantity);
            statement.setInt(2, productId);
            statement.setInt(3, quantity);

            return statement.executeUpdate() == 1;
        }
    }

    private List<Product> queryProducts(String whereClause, String searchText,
                                        String orderBy) throws SQLException {
        return runProductQuery(
                whereClause, searchText, null, orderBy);
    }

    private List<Product> queryProducts(String whereClause, int sellerId,
                                        String orderBy) throws SQLException {
        return runProductQuery(
                whereClause, null, sellerId, orderBy);
    }

    private List<Product> runProductQuery(String whereClause, String searchText,
                                          Integer sellerId, String orderBy)
            throws SQLException {
        String sql = PRODUCT_SELECT + whereClause +
                PRODUCT_GROUP_BY + " ORDER BY " + orderBy;

        List<Product> products = new ArrayList<>();

        try (Connection connection = DatabaseConnection.open(dbPassword);
             PreparedStatement statement = connection.prepareStatement(sql)) {

            if (sellerId != null) {
                statement.setInt(1, sellerId);
            } else if (searchText != null) {
                statement.setString(1, searchText);
            }

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    products.add(mapProduct(resultSet));
                }
            }
        }

        return products;
    }

    private Product mapProduct(ResultSet resultSet) throws SQLException {
        return new Product(
                resultSet.getInt("id"),
                resultSet.getInt("seller_id"),
                resultSet.getString("name"),
                Product.Category.valueOf(resultSet.getString("category")),
                resultSet.getBigDecimal("unit_price"),
                resultSet.getBigDecimal("vat_percent"),
                resultSet.getInt("stock_quantity"),
                Product.ProductCondition.valueOf(
                        resultSet.getString("product_condition")),
                resultSet.getBoolean("is_active"),
                resultSet.getBigDecimal("average_rating")
        );
    }
}