package edu.khas.cmpe343.cart;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Represents a shopping cart containing product IDs and their quantities.
 */
public class Cart {

    private final Map<Integer, Integer> items;

    /**
     * Creates an empty shopping cart.
     */
    public Cart() {
        this.items = new LinkedHashMap<>();
    }

    /**
     * Adds a product to the cart or increases its quantity.
     *
     * @param productId the ID of the product
     * @param quantity the quantity to add
     */
    public void addItem(int productId, int quantity) {
        if (productId <= 0 || quantity <= 0) {
            throw new IllegalArgumentException(
                    "Product ID and quantity must be positive."
            );
        }

        long total = (long) items.getOrDefault(productId, 0) + quantity;
        if (total > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("The product quantity is too large.");
        }
        items.put(productId, (int) total);
    }

    /**
     * Removes a product from the cart.
     *
     * @param productId the ID of the product to remove
     */
    public void removeItem(int productId) {
        items.remove(productId);
    }

    /**
     * Returns the products in the cart as a map.
     * The map contains product IDs as keys and quantities as values.
     *
     * @return a copy of the cart items
     */
    public Map<Integer, Integer> getItems() {
        return new LinkedHashMap<>(items);
    }

    /**
     * Clears all products from the cart.
     */
    public void clearCart() {
        items.clear();
    }

    /**
     * Checks whether the cart is empty.
     *
     * @return true if the cart contains no products
     */
    public boolean isEmpty() {
        return items.isEmpty();
    }
}
