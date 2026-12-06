package edu.khas.cmpe343.checkout;

import java.math.BigDecimal;

/**
 * Represents an available discount earned on an earlier purchase.
 *
 * @param id the coupon ID
 * @param type how the discount value is interpreted
 * @param value the fixed amount or percentage to deduct
 */
public record Coupon(int id, Type type, BigDecimal value) {
    /** Defines how a coupon reduces the items total. */
    public enum Type {
        /** Deducts a fixed monetary amount. */
        FIXED {
            @Override
            BigDecimal discount(BigDecimal value, BigDecimal itemsTotal) {
                return value;
            }
        },
        /** Deducts a percentage of the items total. */
        PERCENTAGE {
            @Override
            BigDecimal discount(BigDecimal value, BigDecimal itemsTotal) {
                return itemsTotal.multiply(value.movePointLeft(2));
            }
        };

        abstract BigDecimal discount(BigDecimal value, BigDecimal itemsTotal);
    }

    /**
     * Calculates the coupon discount before rounding and applying the limit.
     *
     * @param itemsTotal the VAT-inclusive total of the products
     * @return the discount amount
     */
    BigDecimal discountOn(BigDecimal itemsTotal) {
        return type.discount(value, itemsTotal);
    }
}