package edu.khas.cmpe343.checkout;

import java.math.BigDecimal;

/**
 * Stores the product and pricing details captured at the time of purchase.
 *
 * @param productId the purchased product's ID
 * @param sellerId the seller's user ID
 * @param productName the product name at the time of purchase
 * @param quantity the number of units purchased
 * @param unitPrice the price per unit before VAT
 * @param vatPercent the VAT rate as a percentage, for example 20 for 20%
 * @param lineTotal the VAT-inclusive total for this line
 */
public record OrderItem(
        int productId,
        int sellerId,
        String productName,
        int quantity,
        BigDecimal unitPrice,
        BigDecimal vatPercent,
        BigDecimal lineTotal
) {
}