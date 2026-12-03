package edu.khas.cmpe343.checkout;

import edu.khas.cmpe343.config.DatabaseConnection;
import edu.khas.cmpe343.product.Product;
import edu.khas.cmpe343.product.ProductRepository;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/** Calculates and records cash-on-delivery purchases. */
public final class CheckoutService {
    private final String dbPassword;
    private final BigDecimal shippingFee;
    private final BigDecimal freeShippingThreshold;
    private final PricingService pricing = new PricingService();
    private final OrderRepository orders = new OrderRepository();
    private final CouponRepository coupons = new CouponRepository();
    private final ProductRepository products;

    /**
     * Creates a checkout service with the project's shipping rules.
     *
     * @param dbPassword the MySQL account password
     * @param shippingFee the charge below the free-shipping threshold
     * @param freeShippingThreshold the minimum item total for free shipping
     */
    public CheckoutService(String dbPassword, BigDecimal shippingFee,
                           BigDecimal freeShippingThreshold) {
        if (shippingFee.signum() < 0 || freeShippingThreshold.signum() < 0) {
            throw new IllegalArgumentException("Shipping rules cannot contain negative amounts.");
        }

        this.dbPassword = dbPassword;
        this.shippingFee = shippingFee;
        this.freeShippingThreshold = freeShippingThreshold;
        this.products = new ProductRepository(dbPassword);
    }

    /**
     * Returns the signed-in customer's unused coupons.
     *
     * @param customerId the user ID from the session
     * @return available coupons ordered by ID
     * @throws SQLException if the database query fails
     */
    public List<Coupon> listAvailableCoupons(int customerId) throws SQLException {
        requireCustomer(customerId);

        try (Connection connection = DatabaseConnection.open(dbPassword)) {
            return coupons.listAvailable(connection, customerId);
        }
    }

    /**
     * Calculates a fresh price summary for confirmation.
     *
     * @param customerId the user ID from the session
     * @param cart product IDs mapped to desired quantities
     * @param couponId the selected coupon ID, or null without a coupon
     * @return the price summary to show before confirmation
     * @throws SQLException if the database query fails
     * @throws IllegalArgumentException if the cart or coupon is invalid or unavailable
     */
    public PriceSummary quote(int customerId, Map<Integer, Integer> cart, Integer couponId)
            throws SQLException {
        requireCustomer(customerId);
        Map<Integer, Integer> quantities = validateCart(cart);

        try (Connection connection = DatabaseConnection.open(dbPassword)) {
            connection.setAutoCommit(false);

            try {
                CheckoutDetails details = prepare(connection, customerId, quantities, couponId);
                connection.commit();
                return details.summary();
            } catch (SQLException | RuntimeException error) {
                rollback(connection, error);
                throw error;
            }
        }
    }

    /**
     * Rechecks the confirmed price and records the order, stock and coupons together.
     *
     * @param customerId the user ID from the session
     * @param cart product IDs mapped to desired quantities
     * @param couponId the selected coupon ID, or null without a coupon
     * @param confirmedPrice the price summary shown before confirmation
     * @return the recorded order
     * @throws SQLException if the database operation fails
     * @throws IllegalArgumentException if the cart, coupon or confirmed price is invalid
     */
    public Order placeOrder(int customerId, Map<Integer, Integer> cart, Integer couponId,
                            PriceSummary confirmedPrice) throws SQLException {
        requireCustomer(customerId);
        Map<Integer, Integer> quantities = validateCart(cart);
        Objects.requireNonNull(confirmedPrice, "A confirmed price is required.");

        try (Connection connection = DatabaseConnection.open(dbPassword)) {
            connection.setAutoCommit(false);

            try {
                CheckoutDetails details = prepare(connection, customerId, quantities, couponId);

                if (!details.summary().equals(confirmedPrice)) {
                    throw new IllegalArgumentException(
                            "The price has changed. Review the new total before confirming.");
                }

                for (OrderItem item : details.items()) {
                    if (!products.decreaseStock(connection, item.productId(), item.quantity())) {
                        throw new IllegalArgumentException(
                                "Insufficient stock for product " + item.productId() + ".");
                    }
                }

                Order order = orders.insert(connection, customerId, details.summary(), details.items());

                if (couponId != null) {
                    coupons.redeem(connection, couponId, customerId, order.id());
                }
                coupons.award(connection, customerId, order.id());

                connection.commit();
                return order;
            } catch (SQLException | RuntimeException error) {
                rollback(connection, error);
                throw error;
            }
        }
    }

    private CheckoutDetails prepare(Connection connection, int customerId,
                                    Map<Integer, Integer> quantities, Integer couponId)
            throws SQLException {
        Coupon coupon = null;

        if (couponId != null) {
            coupon = coupons.findAvailableForUpdate(connection, customerId, couponId)
                    .orElseThrow(() -> new IllegalArgumentException("That coupon is unavailable."));
        }

        List<OrderItem> items = new ArrayList<>();

        for (Map.Entry<Integer, Integer> entry : quantities.entrySet()) {
            int productId = entry.getKey();
            int quantity = entry.getValue();

            Product product = products.findForUpdate(connection, productId)
                    .filter(Product::isActive)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Product " + productId + " is unavailable."));

            if (product.getStockQuantity() < quantity) {
                throw new IllegalArgumentException(
                        "Insufficient stock for product " + productId + ".");
            }

            BigDecimal lineTotal = pricing.calculateLineTotal(
                    product.getUnitPrice(), quantity, product.getVatPercent());

            items.add(new OrderItem(productId, product.getSellerId(), product.getName(),
                    quantity, product.getUnitPrice(), product.getVatPercent(), lineTotal));
        }

        List<BigDecimal> lineTotals = items.stream().map(OrderItem::lineTotal).toList();
        BigDecimal discount = BigDecimal.ZERO;

        if (coupon != null) {
            BigDecimal itemsTotal = lineTotals.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
            discount = coupon.discountOn(itemsTotal);
        }

        PriceSummary summary = pricing.calculateCartSummary(
                lineTotals, shippingFee, freeShippingThreshold, discount);

        return new CheckoutDetails(items, summary);
    }

    private static Map<Integer, Integer> validateCart(Map<Integer, Integer> cart) {
        if (cart == null || cart.isEmpty()) {
            throw new IllegalArgumentException("The cart is empty.");
        }

        // Use the same product lock order for every transaction.
        Map<Integer, Integer> quantities = new TreeMap<>();

        for (Map.Entry<Integer, Integer> entry : cart.entrySet()) {
            Integer productId = entry.getKey();
            Integer quantity = entry.getValue();

            if (productId == null || productId <= 0 || quantity == null || quantity <= 0) {
                throw new IllegalArgumentException("Product IDs and quantities must be positive.");
            }

            quantities.put(productId, quantity);
        }

        return quantities;
    }

    private static void requireCustomer(int customerId) {
        if (customerId <= 0) {
            throw new IllegalArgumentException("A signed-in customer is required.");
        }
    }

    private static void rollback(Connection connection, Exception error) {
        try {
            connection.rollback();
        } catch (SQLException rollbackError) {
            error.addSuppressed(rollbackError);
        }
    }

    private record CheckoutDetails(List<OrderItem> items, PriceSummary summary) {
    }
}