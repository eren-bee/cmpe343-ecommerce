package edu.khas.cmpe343.product;

import java.math.BigDecimal;

/**
 * Holds the data for one store product.
 */
public class Product {

    /** The categories available in the store. */
    public enum Category {
        /** Home and furniture products. */
        HOME_AND_FURNITURE,
        /** Stationery and office products. */
        STATIONERY_AND_OFFICE,
        /** Electronic products. */
        ELECTRONICS
    }

    /** The conditions a product can have. */
    public enum ProductCondition {
        /** Unused product. */
        NEW,
        /** Previously used product. */
        SECOND_HAND
    }

    private final int id;
    private final int sellerId;
    private final String name;
    private final Category category;
    private final BigDecimal unitPrice;
    private final BigDecimal vatPercent;
    private final int stockQuantity;
    private final ProductCondition productCondition;
    private final boolean active;
    private final BigDecimal averageRating;

    /**
     * Creates a product object from its stored values.
     *
     * @param id the product ID
     * @param sellerId the ID of the seller who owns the product
     * @param name the product name
     * @param category the product category
     * @param unitPrice the price before VAT
     * @param vatPercent the VAT percentage
     * @param stockQuantity the available stock
     * @param productCondition the product condition
     * @param active whether the product is listed for sale
     * @param averageRating the average rating from customer reviews
     */
    public Product(int id, int sellerId, String name, Category category,
                   BigDecimal unitPrice, BigDecimal vatPercent, int stockQuantity,
                   ProductCondition productCondition, boolean active,
                   BigDecimal averageRating) {
        this.id = id;
        this.sellerId = sellerId;
        this.name = name;
        this.category = category;
        this.unitPrice = unitPrice;
        this.vatPercent = vatPercent;
        this.stockQuantity = stockQuantity;
        this.productCondition = productCondition;
        this.active = active;
        this.averageRating = averageRating;
    }

    /** @return the product ID */
    public int getId() {
        return id;
    }

    /** @return the seller's user ID */
    public int getSellerId() {
        return sellerId;
    }

    /** @return the product name */
    public String getName() {
        return name;
    }

    /** @return the product category */
    public Category getCategory() {
        return category;
    }

    /** @return the price before VAT */
    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    /** @return the VAT percentage */
    public BigDecimal getVatPercent() {
        return vatPercent;
    }

    /** @return the available stock */
    public int getStockQuantity() {
        return stockQuantity;
    }

    /** @return the product condition */
    public ProductCondition getProductCondition() {
        return productCondition;
    }

    /** @return true if the product is listed for sale */
    public boolean isActive() {
        return active;
    }

    /** @return the average customer rating */
    public BigDecimal getAverageRating() {
        return averageRating;
    }
}