package edu.khas.cmpe343.checkout;

import edu.khas.cmpe343.ui.ConsoleInput;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Scanner;

/** Shows cash-on-delivery checkout and available coupons. */
public final class CheckoutMenu {
    private final CheckoutService service;
    private final ConsoleInput input;

    /**
     * Creates a checkout menu with the application's shared scanner.
     *
     * @param service the checkout service
     * @param scanner the shared console scanner
     */
    public CheckoutMenu(CheckoutService service, Scanner scanner) {
        this.service = service;
        this.input = new ConsoleInput(scanner);
    }

    /**
     * Shows the price summary and asks the customer to confirm the order.
     *
     * @param customerId the user ID from the session
     * @param cart product IDs mapped to quantities
     * @return true if the order completed and the caller can clear the cart
     */
    public boolean showCheckout(int customerId, Map<Integer, Integer> cart) {
        if (cart.isEmpty()) {
            System.out.println("Your cart is empty.");
            return false;
        }

        try {
            List<Coupon> coupons = service.listAvailableCoupons(customerId);
            Integer couponId = chooseCoupon(coupons);
            PriceSummary summary = service.quote(customerId, cart, couponId);

            System.out.printf("Items including VAT: %s%n", summary.itemsTotal());
            System.out.printf("Shipping: %s%n", summary.shippingFee());
            System.out.printf("Discount: %s%n", summary.discount());
            System.out.printf("Total (Cash on Delivery): %s%n", summary.total());

            int confirmation = input.readInt("Confirm order (1 = yes, 0 = back): ", 0, 1);
            if (confirmation == 0) {
                return false;
            }

            Order order = service.placeOrder(customerId, cart, couponId, summary);
            System.out.printf("Order #%d completed. You earned a coupon.%n", order.id());
            return true;
        } catch (IllegalArgumentException error) {
            System.out.println(error.getMessage());
        } catch (SQLException error) {
            System.out.println("Checkout could not be completed. Please try again.");
        } catch (NoSuchElementException error) {
            System.out.println("Checkout was cancelled because the input ended.");
        }

        return false;
    }

    /**
     * Lists the signed-in customer's unused coupons.
     *
     * @param customerId the user ID from the session
     */
    public void showCoupons(int customerId) {
        try {
            List<Coupon> coupons = service.listAvailableCoupons(customerId);

            if (coupons.isEmpty()) {
                System.out.println("You have no available coupons.");
            } else {
                printCoupons(coupons);
            }
        } catch (SQLException error) {
            System.out.println("Coupons could not be loaded. Please try again.");
        }
    }

    private Integer chooseCoupon(List<Coupon> coupons) {
        if (coupons.isEmpty()) {
            return null;
        }

        printCoupons(coupons);
        int selection = input.readInt("Choose a coupon (0 = no coupon): ", 0, coupons.size());
        return selection == 0 ? null : coupons.get(selection - 1).id();
    }

    private void printCoupons(List<Coupon> coupons) {
        for (int index = 0; index < coupons.size(); index++) {
            Coupon coupon = coupons.get(index);
            String suffix = coupon.type() == Coupon.Type.PERCENTAGE ? "%" : "";

            System.out.printf("%d. Coupon #%d: %s%s off%n",
                    index + 1, coupon.id(), coupon.value(), suffix);
        }
    }
}