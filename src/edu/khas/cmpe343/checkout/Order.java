package edu.khas.cmpe343.checkout;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Represents the header of an order.
 *
 * @param id the database-generated order ID, or null before insertion
 * @param buyerId the buyer's user ID
 * @param createdAt the creation time from the database, or null before insertion
 * @param priceSummary the amounts calculated at checkout
 */
public record Order(
        Integer id,
        int buyerId,
        Instant createdAt,
        PriceSummary priceSummary
) {
    /**
     * Returns the amount due after shipping and discounts.
     *
     * @return the final amount to pay
     */
    public BigDecimal total() {
        return priceSummary.total();
    }
}