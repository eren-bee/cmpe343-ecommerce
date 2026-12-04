package edu.khas.cmpe343.cart;

import edu.khas.cmpe343.account.SessionUser;
import edu.khas.cmpe343.checkout.CheckoutService;
import edu.khas.cmpe343.checkout.PriceSummary;
import edu.khas.cmpe343.menu.AccountPrompt;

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
            prompt.header("MY SHOPPING CART", session);
            try {
                showItems();
                prompt.option(1, "Add product by ID");
                prompt.option(2, "Change quantity");
                prompt.option(3, "Remove product");
                prompt.option(4, "View price summary");
                prompt.option(0, "Back");

                int choice = prompt.readChoice("Your choice: ", 0, 4);
                switch (choice) {
                    case 0 -> { return; }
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
            } catch (IllegalArgumentException error) {
                prompt.error(error.getMessage());
            } catch (SQLException error) {
                prompt.error("The shopping cart could not be accessed. Check the database and try again.");
                return;
            }
        }
    }

    private void showItems() throws SQLException {
        Cart snapshot = cart.findCart(session.id());
        if (snapshot.isEmpty()) {
            prompt.info("Your shopping cart is empty.");
        }
        snapshot.getItems().forEach((productId, quantity) ->
                prompt.info("Product ID: " + productId + " | Quantity: " + quantity));
    }

    private void showPriceSummary() throws SQLException {
        PriceSummary summary = checkout.quote(session.id(), null).summary();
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
