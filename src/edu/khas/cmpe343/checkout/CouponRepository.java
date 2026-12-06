package edu.khas.cmpe343.checkout;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Reads, redeems and issues checkout coupons. */
final class CouponRepository {

    /** Lists unused coupons owned by the customer. */
    List<Coupon> listAvailable(Connection connection, int customerId) throws SQLException {
        String sql = """
                SELECT id, discount_type, discount_value
                FROM coupons
                WHERE customer_id = ? AND used_order_id IS NULL
                ORDER BY id
                """;

        List<Coupon> coupons = new ArrayList<>();

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, customerId);

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    coupons.add(readCoupon(result));
                }
            }
        }

        return List.copyOf(coupons);
    }

    /** Locks an unused coupon owned by the customer during checkout. */
    Optional<Coupon> findAvailableForUpdate(Connection connection, int customerId, int id)
            throws SQLException {
        String sql = """
                SELECT id, discount_type, discount_value
                FROM coupons
                WHERE id = ? AND customer_id = ? AND used_order_id IS NULL
                FOR UPDATE
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            statement.setInt(2, customerId);

            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(readCoupon(result)) : Optional.empty();
            }
        }
    }

    /** Associates an unused coupon with the order that redeemed it. */
    void redeem(Connection connection, int couponId, int customerId, int orderId)
            throws SQLException {
        String sql = """
                UPDATE coupons SET used_order_id = ?
                WHERE id = ? AND customer_id = ? AND used_order_id IS NULL
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, orderId);
            statement.setInt(2, couponId);
            statement.setInt(3, customerId);

            if (statement.executeUpdate() != 1) {
                throw new SQLException("The selected coupon is no longer available.");
            }
        }
    }

    List<Integer> findUnclaimedOrders(Connection connection, int customerId) throws SQLException {
        String sql = """
                SELECT o.id FROM orders o
                LEFT JOIN coupons c ON c.earned_order_id = o.id
                WHERE o.customer_id = ? AND o.status = 'DELIVERED' AND c.id IS NULL
                ORDER BY o.id DESC
                """;
        List<Integer> orderIds = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, customerId);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    orderIds.add(result.getInt("id"));
                }
            }
        }
        return orderIds;
    }

    boolean lockDeliveredOrder(Connection connection, int customerId, int orderId) throws SQLException {
        String sql = """
                SELECT id FROM orders
                WHERE id = ? AND customer_id = ? AND status = 'DELIVERED' FOR UPDATE
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, orderId);
            statement.setInt(2, customerId);
            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        }
    }

    boolean hasAward(Connection connection, int orderId) throws SQLException {
        // The caller locks the order before reading or creating its coupon.
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT 1 FROM coupons WHERE earned_order_id = ?")) {
            statement.setInt(1, orderId);
            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        }
    }

    /** Issues the wheel prize for a completed order. */
    void award(Connection connection, int customerId, int orderId, CouponWheel.Prize prize)
            throws SQLException {
        String sql = """
                INSERT INTO coupons (customer_id, earned_order_id, discount_type, discount_value)
                VALUES (?, ?, ?, ?)
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, customerId);
            statement.setInt(2, orderId);
            statement.setString(3, prize.type().name());
            statement.setBigDecimal(4, prize.value());
            statement.executeUpdate();
        }
    }

    private Coupon readCoupon(ResultSet result) throws SQLException {
        return new Coupon(
                result.getInt("id"),
                Coupon.Type.valueOf(result.getString("discount_type")),
                result.getBigDecimal("discount_value")
        );
    }
}
