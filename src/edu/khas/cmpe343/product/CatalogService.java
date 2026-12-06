package edu.khas.cmpe343.product;

import edu.khas.cmpe343.account.InputValidator;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

/**
 * Applies catalog rules and passes database work to the repository.
 */
public class CatalogService {

    private final ProductRepository repository;

    /**
     * Creates the catalog service.
     *
     * @param dbPassword the MySQL account password
     */
    public CatalogService(String dbPassword) {
        this.repository = new ProductRepository(dbPassword);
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
    public List<Product> search(String name,
                                ProductRepository.SortField field,
                                ProductRepository.SortDirection direction)
            throws SQLException {
        if (field == null || direction == null) {
            throw new IllegalArgumentException("A sort field and direction are required.");
        }

        return repository.search(name, field, direction);
    }

    /**
     * Returns all products for the admin's read-only list.
     *
     * @return all products
     * @throws SQLException if the database query fails
     */
    public List<Product> listAllForAdmin() throws SQLException {
        return repository.listAllForAdmin();
    }

    /**
     * Returns products owned by the given seller.
     *
     * @param sellerId the seller's user ID
     * @return the seller's products
     * @throws SQLException if the database query fails
     */
    public List<Product> listSellerProducts(int sellerId) throws SQLException {
        requirePositiveId(sellerId, "Seller ID");
        return repository.findBySellerId(sellerId);
    }

    /**
     * Adds a product for the seller in the current session.
     *
     * @param sellerId the seller's user ID
     * @param product the product details
     * @return the new product ID
     * @throws SQLException if the insert fails
     */
    public int addProduct(int sellerId, Product product) throws SQLException {
        requirePositiveId(sellerId, "Seller ID");
        validateProduct(product);
        return repository.addProduct(sellerId, product);
    }

    /**
     * Updates a product owned by the seller in the current session.
     *
     * @param sellerId the seller's user ID
     * @param product the updated product details
     * @param expectedStock quantity displayed before editing
     * @return true if the product was updated
     * @throws SQLException if the update fails
     */
    public boolean updateOwnProduct(int sellerId, Product product, int expectedStock)
            throws SQLException {
        requirePositiveId(sellerId, "Seller ID");
        validateProduct(product);

        if (product.getId() <= 0) {
            throw new IllegalArgumentException("Product ID must be positive.");
        }

        return repository.updateOwnProduct(sellerId, product, expectedStock);
    }

    /**
     * Removes a seller's product from the active catalog.
     *
     * @param sellerId the seller's user ID
     * @param productId the product to deactivate
     * @return true if the product was removed from sale
     * @throws SQLException if the update fails
     */
    public boolean deactivateOwnProduct(int sellerId, int productId)
            throws SQLException {
        requirePositiveId(sellerId, "Seller ID");
        requirePositiveId(productId, "Product ID");
        return repository.deactivateOwnProduct(sellerId, productId);
    }

    private void validateProduct(Product product) {
        if (product == null) {
            throw new IllegalArgumentException("Product details are required.");
        }
        InputValidator.productName(product.getName()).ifPresent(error -> {
            throw new IllegalArgumentException(error);
        });
        if (product.getCategory() == null
                || product.getProductCondition() == null) {
            throw new IllegalArgumentException(
                    "Product category and condition are required.");
        }
        if (product.getUnitPrice() == null
                || product.getUnitPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Price cannot be negative.");
        }
        if (product.getVatPercent() == null
                || product.getVatPercent().compareTo(BigDecimal.ZERO) < 0
                || product.getVatPercent().compareTo(new BigDecimal("100")) > 0) {
            throw new IllegalArgumentException("VAT must be between 0 and 100.");
        }
        if (product.getUnitPrice().stripTrailingZeros().scale() > 2
                || product.getVatPercent().stripTrailingZeros().scale() > 2
                || product.getUnitPrice().compareTo(new BigDecimal("9999999999.99")) > 0) {
            throw new IllegalArgumentException("Price or VAT is outside the supported format.");
        }
        if (product.getStockQuantity() < 0) {
            throw new IllegalArgumentException("Stock cannot be negative.");
        }
    }

    private void requirePositiveId(int id, String label) {
        if (id <= 0) {
            throw new IllegalArgumentException(label + " must be positive.");
        }
    }
}
