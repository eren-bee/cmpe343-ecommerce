package edu.khas.cmpe343.checkout;

import java.math.BigDecimal;

/**
 * Holds the amounts shown to the customer before payment.
 *
 * @param itemsTotal  the VAT-inclusive total of all items
 * @param shippingFee the shipping charge after applying the threshold
 * @param discount    the coupon discount actually applied
 * @param total       the final amount to pay
 */
public record PriceSummary(
                BigDecimal itemsTotal,
                BigDecimal shippingFee,
                BigDecimal discount,
                BigDecimal total) {

}