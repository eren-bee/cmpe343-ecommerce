package edu.khas.cmpe343.cart;

import edu.khas.cmpe343.account.SessionUser;
import edu.khas.cmpe343.checkout.CheckoutService;
import edu.khas.cmpe343.checkout.OrderItemTable;
import edu.khas.cmpe343.checkout.PriceSummary;
import edu.khas.cmpe343.menu.AccountPrompt;
import edu.khas.cmpe343.ui.ConsoleTable;
import edu.khas.cmpe343.ui.ConsoleTheme;

import java.sql.SQLException;

/** Presents the signed-in user's shopping cart. */
public final class CartMenu {
    private final SessionUser session;
    private final CartRepository cart;
    private final CheckoutService checkout;
    private final AccountPrompt prompt;

    /**
     * Creates the shopping cart menu using the shared terminal and pricing flow.
     *
     * @param session the signed-in user
     * @param cart the persistent cart repository
     * @param checkout the checkout service used to price the cart
     * @param prompt the shared terminal helper
     */
    public CartMenu(SessionUser session, CartRepository cart, CheckoutService checkout,
                    AccountPrompt prompt) {
        this.session = session;
        this.cart = cart;
        this.checkout = checkout;
        this.prompt = prompt;
    }

    /** Lets the user manage the cart and preview the total without a coupon. */
    public void show() {
        while (true) {
            ConsoleTheme.clearScreen();
            prompt.header("MY SHOPPING CART", session);
            try {
                showItems();
                prompt.option(1, "Add product by ID");
                prompt.option(2, "Change quantity");
                prompt.option(3, "Remove product");
                prompt.option(4, "View price summary");
                prompt.option(0, "Back");

                int choice = prompt.readChoice("Your choice: ", 0, 4);
                if (choice == 0) {
                    return;
                }
                ConsoleTheme.clearScreen();
                String title = switch (choice) {
                    case 1 -> "ADD PRODUCT";
                    case 2 -> "CHANGE QUANTITY";
                    case 3 -> "REMOVE PRODUCT";
                    default -> "CART PRICE SUMMARY";
                };
                prompt.header(title, session);
                switch (choice) {
                    case 1 -> {
                        cart.add(session.id(), readProductId(), readQuantity());
                        prompt.success("Product added.");
                    }
                    case 2 -> {
                        cart.changeQuantity(session.id(), readProductId(), readQuantity());
                        prompt.success("Quantity updated.");
                    }
                    case 3 -> {
                        if (cart.remove(session.id(), readProductId())) {
                            prompt.success("Product removed.");
                        } else {
                            prompt.info("That product is not in your cart.");
                        }
                    }
                    case 4 -> showPriceSummary();
                }
                prompt.waitForBack();
            } catch (IllegalArgumentException error) {
                prompt.error(error.getMessage());
                prompt.waitForBack();
            } catch (SQLException error) {
                prompt.error("The shopping cart could not be accessed. Check the database and try again.");
                prompt.waitForBack();
                return;
            }
        }
    }

    private void showItems() throws SQLException {
        Cart snapshot = cart.findCart(session.id());
        if (snapshot.isEmpty()) {
            prompt.info("Your shopping cart is empty.");
            return;
        }
        ConsoleTable table = new ConsoleTable(new int[]{-12, -12}, "Product ID", "Quantity");
        snapshot.getItems().forEach(table::row);
        table.end();
    }

    private void showPriceSummary() throws SQLException {
        CheckoutService.CheckoutQuote quote = checkout.quote(session.id(), null);
        OrderItemTable.print(quote.items());
        PriceSummary summary = quote.summary();
        prompt.info("Items including VAT: " + summary.itemsTotal());
        prompt.info("Shipping: " + summary.shippingFee());
        prompt.info("Total before coupon discount: " + summary.total());
    }

    private int readProductId() {
        return prompt.readChoice("Product ID: ", 1, Integer.MAX_VALUE);
    }

    private int readQuantity() {
        return prompt.readChoice("Quantity: ", 1, Integer.MAX_VALUE);
    }
}
