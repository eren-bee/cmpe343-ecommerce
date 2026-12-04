package edu.khas.cmpe343.report;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Immutable snapshot of a single seller's activity statistics.
 * All values are calculated for one seller only.
 */
public final class SellerStatistics {
    private final int totalProducts;
    private final int activeProducts;
    private final int totalUnitsSold;
    private final int totalOrders;
    private final BigDecimal totalRevenue;
    private final BigDecimal averageRating;
    private final int ratingCount;

    /**
     * Creates a seller statistics snapshot.
     *
     * @param totalProducts  number of products the seller has ever listed (active and inactive)
     * @param activeProducts number of the seller's products currently visible in the catalog
     * @param totalUnitsSold total quantity of the seller's products sold
     * @param totalOrders    number of distinct orders containing at least one of the seller's products
     * @param totalRevenue   sum of the VAT-inclusive line totals of the seller's sold products
     * @param averageRating  average score of all ratings on the seller's products, or null if unrated
     * @param ratingCount    number of ratings received on the seller's products
     */
    public SellerStatistics(int totalProducts, int activeProducts, int totalUnitsSold,
                            int totalOrders, BigDecimal totalRevenue,
                            BigDecimal averageRating, int ratingCount) {
        this.totalProducts = totalProducts;
        this.activeProducts = activeProducts;
        this.totalUnitsSold = totalUnitsSold;
        this.totalOrders = totalOrders;
        this.totalRevenue = Objects.requireNonNull(totalRevenue, "totalRevenue");
        this.averageRating = averageRating;
        this.ratingCount = ratingCount;
    }

    /**
     * Returns the number of products the seller has listed, including inactive ones.
     *
     * @return total number of products
     */
    public int getTotalProducts() {
        return totalProducts;
    }

    /**
     * Returns the number of the seller's products that are active in the catalog.
     *
     * @return number of active products
     */
    public int getActiveProducts() {
        return activeProducts;
    }

    /**
     * Returns the total quantity of the seller's products that has been sold.
     *
     * @return total units sold
     */
    public int getTotalUnitsSold() {
        return totalUnitsSold;
    }

    /**
     * Returns the number of distinct orders that contain the seller's products.
     *
     * @return total number of orders
     */
    public int getTotalOrders() {
        return totalOrders;
    }

    /**
     * Returns the seller's total sales revenue (VAT-inclusive line totals),
     * calculated the same way as the seller's sales history.
     *
     * @return total sales revenue, never null
     */
    public BigDecimal getTotalRevenue() {
        return totalRevenue;
    }

    /**
     * Returns the average rating of the seller's products.
     *
     * @return the average rating rounded to two decimals, or null if there are no ratings
     */
    public BigDecimal getAverageRating() {
        return averageRating;
    }

    /**
     * Returns the number of ratings received on the seller's products.
     *
     * @return number of ratings
     */
    public int getRatingCount() {
        return ratingCount;
    }

    /**
     * Indicates whether any of the seller's products has been rated.
     *
     * @return true if at least one rating exists
     */
    public boolean hasRatings() {
        return averageRating != null && ratingCount > 0;
    }
}
