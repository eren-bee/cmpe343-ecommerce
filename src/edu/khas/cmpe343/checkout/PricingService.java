package edu.khas.cmpe343.checkout;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/** Calculates prices for cart and checkout screens. */
public class PricingService {
    /** Creates a stateless service for cart and checkout pricing. */
    public PricingService() {
    }

    /**
     * Calculates the VAT-inclusive total for one cart line.
     *
     * @param unitPrice the price of one item before VAT
     * @param quantity the number of items
     * @param vatPercent the VAT rate as a percentage, for example 20 for 20%
     * @return the line total rounded to two decimal places
     * @throws IllegalArgumentException if the quantity is below one
     *         or the price or VAT rate is negative
     */
    public BigDecimal calculateLineTotal(
            BigDecimal unitPrice, int quantity, BigDecimal vatPercent) {
        if (quantity < 1 || unitPrice.signum() < 0 || vatPercent.signum() < 0) {
            throw new IllegalArgumentException(
                    "Quantity must be positive. Price and VAT cannot be negative.");
        }

        BigDecimal subtotal = unitPrice.multiply(BigDecimal.valueOf(quantity));
        BigDecimal vat = subtotal.multiply(vatPercent.movePointLeft(2));
        return subtotal.add(vat).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Calculates the cart summary from VAT-inclusive line totals.
     *
     * @param lineTotals the totals returned by calculateLineTotal
     * @param shippingFee the shipping fee below the free-shipping threshold
     * @param freeShippingThreshold the minimum item total for free shipping
     * @param couponDiscount the requested discount, or zero without a coupon
     * @return the item total, shipping charge, applied discount and final amount
     * @throws IllegalArgumentException if any amount is negative
     */
    public PriceSummary calculateCartSummary(
            List<BigDecimal> lineTotals,
            BigDecimal shippingFee,
            BigDecimal freeShippingThreshold,
            BigDecimal couponDiscount) {
        if (shippingFee.signum() < 0
                || freeShippingThreshold.signum() < 0
                || couponDiscount.signum() < 0) {
            throw new IllegalArgumentException(
                    "Shipping, threshold and discount cannot be negative.");
        }

        BigDecimal zero = BigDecimal.ZERO.setScale(2);
        BigDecimal itemsTotal = zero;

        for (BigDecimal lineTotal : lineTotals) {
            if (lineTotal.signum() < 0) {
                throw new IllegalArgumentException("Line totals cannot be negative.");
            }
            itemsTotal = itemsTotal.add(lineTotal);
        }

        BigDecimal shipping = zero;
        if (!lineTotals.isEmpty() && itemsTotal.compareTo(freeShippingThreshold) < 0) {
            shipping = shippingFee.setScale(2, RoundingMode.HALF_UP);
        }

        BigDecimal discount = couponDiscount
                .setScale(2, RoundingMode.HALF_UP)
                .min(itemsTotal);
        BigDecimal total = itemsTotal.add(shipping).subtract(discount);

        return new PriceSummary(itemsTotal, shipping, discount, total);
    }
}