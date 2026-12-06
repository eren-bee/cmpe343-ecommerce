package edu.khas.cmpe343.checkout;

import edu.khas.cmpe343.ui.ConsoleInput;
import edu.khas.cmpe343.ui.ConsoleTable;
import edu.khas.cmpe343.ui.ConsoleTheme;

import java.sql.SQLException;
import java.util.List;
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
     * @return true if the order completed and the purchased cart was cleared
     */
    public boolean showCheckout(int customerId) {
        try {
            while (true) {
                List<Coupon> coupons = service.listAvailableCoupons(customerId);
                Integer couponId = null;
                if (!coupons.isEmpty()) {
                    ConsoleTheme.clearScreen();
                    System.out.println("\n=== CHECKOUT | SELECT COUPON ===");
                    int choice = chooseCoupon(coupons);
                    if (choice == 0) {
                        return false;
                    }
                    if (choice <= coupons.size()) {
                        couponId = coupons.get(choice - 1).id();
                    }
                }
                ConsoleTheme.clearScreen();
                System.out.println("\n=== CHECKOUT | CASH ON DELIVERY ===");
                CheckoutService.CheckoutQuote quote = service.quote(customerId, couponId);
                printOrderSummary(quote);

                int confirmation = input.readInt("Confirm order (1 = yes, 0 = back): ", 0, 1);
                if (confirmation == 0) {
                    if (coupons.isEmpty()) {
                        return false;
                    }
                    continue;
                }

                Order order = service.placeOrder(customerId, quote);
                ConsoleTheme.clearScreen();
                System.out.println("\n=== ORDER COMPLETE ===");
                System.out.printf("Order #%d completed. You earned one spin.%n", order.id());
                System.out.println("Open My Coupons & Wheel to spin for your discount.");
                input.waitForBack();
                return true;
            }
        } catch (IllegalArgumentException error) {
            System.out.println(error.getMessage());
        } catch (SQLException error) {
            System.out.println("Checkout could not be completed. Please try again.");
        } catch (NoSuchElementException error) {
            System.out.println("Checkout was cancelled because the input ended.");
            throw error;
        }
        input.waitForBack();
        return false;
    }

    private void printOrderSummary(CheckoutService.CheckoutQuote quote) {
        PriceSummary summary = quote.summary();
        OrderItemTable.print(quote.items());
        System.out.printf("Items including VAT: %s%n", summary.itemsTotal());
        System.out.printf("Shipping: %s%n", summary.shippingFee());
        System.out.printf("Discount: %s%n", summary.discount());
        System.out.printf("Total (Cash on Delivery): %s%n", summary.total());
    }

    /**
     * Displays unused coupons and lets the customer claim a spin.
     *
     * @param customerId the user ID from the session
     */
    public void showCoupons(int customerId) {
        while (true) {
            ConsoleTheme.clearScreen();
            System.out.println("\n=== MY COUPONS & WHEEL ===");
            try {
                List<Coupon> coupons = service.listAvailableCoupons(customerId);
                List<Integer> orders = service.listUnclaimedSpins(customerId);
                if (coupons.isEmpty()) {
                    System.out.println("You have no available coupons.");
                } else {
                    printCoupons(coupons);
                }
                System.out.printf("Available spins: %d%n", orders.size());
                if (orders.isEmpty()) {
                    System.out.println("Complete an order to earn a spin.");
                    input.waitForBack();
                    return;
                }
                System.out.println("1) Spin the wheel");
                System.out.println("0) Back");
                if (input.readInt("Choice: ", 0, 1) == 0) {
                    return;
                }
                spin(customerId, orders);
            } catch (IllegalArgumentException error) {
                System.out.println(error.getMessage());
                input.waitForBack();
            } catch (SQLException error) {
                System.out.println("Coupons or spins could not be loaded. Please try again.");
                input.waitForBack();
                return;
            }
        }
    }

    private void spin(int customerId, List<Integer> orders) throws SQLException {
        ConsoleTheme.clearScreen();
        System.out.println("\n=== COUPON WHEEL ===");
        ConsoleTable table = new ConsoleTable(new int[]{-6, -12}, "No.", "Order ID");
        for (int i = 0; i < orders.size(); i++) {
            table.row(i + 1, orders.get(i));
        }
        table.end();
        int choice = input.readInt("Choose an order to spin (0 = back): ", 0, orders.size());
        if (choice == 0) {
            return;
        }
        CouponWheel.show(service.claimSpin(customerId, orders.get(choice - 1)));
        System.out.println("Your coupon has been saved.");
        input.waitForBack();
    }

    private int chooseCoupon(List<Coupon> coupons) {
        printCoupons(coupons);
        int noCoupon = coupons.size() + 1;
        System.out.printf("%d) Continue without a coupon%n", noCoupon);
        System.out.println("0) Back");
        return input.readInt("Choose a coupon: ", 0, noCoupon);
    }

    private void printCoupons(List<Coupon> coupons) {
        ConsoleTable table = new ConsoleTable(new int[]{-4, -12, -16}, "No.", "Coupon ID", "Discount");
        for (int index = 0; index < coupons.size(); index++) {
            Coupon coupon = coupons.get(index);
            String suffix = coupon.type() == Coupon.Type.PERCENTAGE ? "%" : " TL";
            table.row(index + 1, coupon.id(), coupon.value() + suffix);
        }
        table.end();
    }
}
