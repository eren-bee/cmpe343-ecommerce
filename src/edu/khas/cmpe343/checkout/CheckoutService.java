package edu.khas.cmpe343.checkout;

import edu.khas.cmpe343.cart.Cart;
import edu.khas.cmpe343.cart.CartRepository;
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

/** Calculates and records cash-on-delivery purchases. */
public final class CheckoutService {
    private static final BigDecimal MAX_ORDER_AMOUNT = new BigDecimal("999999999999.99");
    private final String dbPassword;
    private final BigDecimal shippingFee;
    private final BigDecimal freeShippingThreshold;
    private final PricingService pricing = new PricingService();
    private final CartRepository carts;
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
        this.carts = new CartRepository(dbPassword);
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

    List<Integer> listUnclaimedSpins(int customerId) throws SQLException {
        requireCustomer(customerId);
        try (Connection connection = DatabaseConnection.open(dbPassword)) {
            return coupons.findUnclaimedOrders(connection, customerId);
        }
    }

    CouponWheel.Prize claimSpin(int customerId, int orderId) throws SQLException {
        requireCustomer(customerId);
        try (Connection connection = DatabaseConnection.open(dbPassword)) {
            connection.setAutoCommit(false);
            try {
                if (!coupons.lockDeliveredOrder(connection, customerId, orderId)
                        || coupons.hasAward(connection, orderId)) {
                    throw new IllegalArgumentException("That order does not have an available spin.");
                }
                CouponWheel.Prize prize = CouponWheel.draw();
                coupons.award(connection, customerId, orderId, prize);
                connection.commit();
                return prize;
            } catch (SQLException | RuntimeException error) {
                rollback(connection, error);
                throw error;
            }
        }
    }

    /**
     * Calculates a fresh price summary for confirmation.
     *
     * @param customerId the user ID from the session
     * @param couponId the selected coupon ID, or null without a coupon
     * @return the cart and price summary to show before confirmation
     * @throws SQLException if the database query fails
     * @throws IllegalArgumentException if the cart or coupon is invalid or unavailable
     */
    public CheckoutQuote quote(int customerId, Integer couponId) throws SQLException {
        requireCustomer(customerId);

        try (Connection connection = DatabaseConnection.open(dbPassword)) {
            connection.setAutoCommit(false);

            try {
                CheckoutQuote quote = prepare(connection, customerId, couponId);
                connection.commit();
                return quote;
            } catch (SQLException | RuntimeException error) {
                rollback(connection, error);
                throw error;
            }
        }
    }

    /**
     * Rechecks the confirmed cart and records the purchase and cart removal together.
     *
     * @param customerId the user ID from the session
     * @param confirmedQuote the cart and price shown before confirmation
     * @return the recorded order
     * @throws SQLException if the database operation fails
     * @throws IllegalArgumentException if the cart, coupon or confirmed quote is invalid
     */
    public Order placeOrder(int customerId, CheckoutQuote confirmedQuote) throws SQLException {
        requireCustomer(customerId);
        Objects.requireNonNull(confirmedQuote, "A confirmed checkout quote is required.");
        Integer couponId = confirmedQuote.couponId();

        try (Connection connection = DatabaseConnection.open(dbPassword)) {
            connection.setAutoCommit(false);

            try {
                CheckoutQuote details = prepare(connection, customerId, couponId);

                if (!details.equals(confirmedQuote)) {
                    throw new IllegalArgumentException(
                            "The cart or price has changed. Review checkout before confirming.");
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
                carts.clear(connection, customerId, details.items().size());

                connection.commit();
                return order;
            } catch (SQLException | RuntimeException error) {
                rollback(connection, error);
                throw error;
            }
        }
    }

    private CheckoutQuote prepare(Connection connection, int customerId, Integer couponId)
            throws SQLException {
        Cart cart = carts.findForUpdate(connection, customerId);
        if (cart.isEmpty()) {
            throw new IllegalArgumentException("Your cart is empty.");
        }

        Coupon coupon = null;

        if (couponId != null) {
            coupon = coupons.findAvailableForUpdate(connection, customerId, couponId)
                    .orElseThrow(() -> new IllegalArgumentException("That coupon is unavailable."));
        }

        List<OrderItem> items = new ArrayList<>();

        for (Map.Entry<Integer, Integer> entry : cart.getItems().entrySet()) {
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

        if (summary.itemsTotal().compareTo(MAX_ORDER_AMOUNT) > 0
                || summary.total().compareTo(MAX_ORDER_AMOUNT) > 0) {
            throw new IllegalArgumentException("The order amount exceeds the limit. Reduce the quantities.");
        }
        return new CheckoutQuote(items, summary, couponId);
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

    /**
     * Describes the exact cart and pricing the customer is asked to confirm.
     *
     * @param items the products and quantities priced for checkout
     * @param summary the amounts shown to the customer
     * @param couponId the selected coupon ID, or null without a coupon
     */
    public record CheckoutQuote(List<OrderItem> items, PriceSummary summary, Integer couponId) {
        /**
         * Creates a quote with an immutable snapshot of the priced items.
         *
         * @param items exact products and quantities shown at checkout
         * @param summary prices and totals shown at checkout
         * @param couponId selected coupon, or null
         */
        public CheckoutQuote {
            items = List.copyOf(items);
        }
    }
}
