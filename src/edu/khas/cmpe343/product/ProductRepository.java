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
        NAME("p.name"),
        PRICE("p.unit_price"),
        RATING("average_rating");

        private final String sqlColumn;

        SortField(String sqlColumn) {
            this.sqlColumn = sqlColumn;
        }
    }

    /** Sort order for catalog results. */
    public enum SortDirection {
        ASCENDING("ASC"),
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
                "WHERE p.is_active = TRUE AND p.name LIKE ? ";

        String orderBy = field.sqlColumn + " " + direction.sqlOrder;

        return queryProducts(whereClause, "%" + searchText + "%", orderBy);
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
                "VALUES (?, ?, ?, ?, ?, ?, ?, TRUE)";

        try (Connection connection = DatabaseConnection.open(dbPassword);
             PreparedStatement statement = connection.prepareStatement(
                     sql, Statement.RETURN_GENERATED_KEYS)) {

            statement.setInt(1, sellerId);
            statement.setString(2, product.getName());
            statement.setString(3, product.getCategory().name());
            statement.setBigDecimal(4, product.getUnitPrice());
            statement.setBigDecimal(5, product.getVatPercent());
            statement.setInt(6, product.getStockQuantity());
            statement.setString(7, product.getProductCondition().name());

            statement.executeUpdate();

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
     * @return true if a row was updated
     * @throws SQLException if the update fails
     */
    public boolean updateOwnProduct(int sellerId, Product product)
            throws SQLException {
        String sql =
                "UPDATE products SET name = ?, category = ?, unit_price = ?, " +
                "vat_percent = ?, stock_quantity = ?, product_condition = ? " +
                "WHERE id = ? AND seller_id = ?";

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
                "UPDATE products SET is_active = FALSE " +
                "WHERE id = ? AND seller_id = ?";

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
                "SELECT id, seller_id, name, category, unit_price, vat_percent, " +
                "stock_quantity, product_condition, is_active, 0.00 AS average_rating " +
                "FROM products WHERE id = ? FOR UPDATE";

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