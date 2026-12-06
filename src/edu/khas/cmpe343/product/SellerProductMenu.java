package edu.khas.cmpe343.product;

import edu.khas.cmpe343.account.InputValidator;
import edu.khas.cmpe343.ui.ConsoleInput;
import edu.khas.cmpe343.ui.ConsoleTheme;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Scanner;

/**
 * Lets a seller manage the seller's own products.
 */
public class SellerProductMenu {

    private final int sellerId;
    private final CatalogService catalogService;
    private final ConsoleInput input;
    private final Scanner scanner;

    /**
     * Creates the product menu for the logged-in seller.
     *
     * @param sellerId the seller's user ID from the session
     * @param dbPassword the MySQL account password
     * @param scanner the shared console scanner
     */
    public SellerProductMenu(int sellerId, String dbPassword, Scanner scanner) {
        this.sellerId = sellerId;
        this.catalogService = new CatalogService(dbPassword);
        this.scanner = scanner;
        this.input = new ConsoleInput(scanner);
    }

    /**
     * Displays the seller's product options.
     */
    public void show() {
        while (true) {
            ConsoleTheme.clearScreen();
            System.out.println("\n=== MY PRODUCTS ===");
            System.out.println("1. List my products");
            System.out.println("2. Add a product");
            System.out.println("3. Update a product");
            System.out.println("4. Remove a product from sale");
            System.out.println("0. Back");

            int choice = input.readInt("Choice: ", 0, 4);

            if (choice == 0) {
                return;
            }
            ConsoleTheme.clearScreen();
            switch (choice) {
                case 1 -> listProducts();
                case 2 -> addProduct();
                case 3 -> updateProduct();
                case 4 -> deactivateProduct();
            }
            input.waitForBack();
        }
    }

    private void listProducts() {
        try {
            List<Product> products =
                    catalogService.listSellerProducts(sellerId);

            if (products.isEmpty()) {
                System.out.println("You have no products yet.");
                return;
            }

            ProductMenu.printProducts(products);
        } catch (SQLException error) {
            System.out.println("Could not load your products: "
                    + error.getMessage());
        }
    }

    private void addProduct() {
        Product product = readProductDetails(0);

        try {
            int newId = catalogService.addProduct(sellerId, product);
            System.out.println("Product added. ID: " + newId);
        } catch (SQLException | IllegalArgumentException error) {
            System.out.println("Could not add the product: "
                    + error.getMessage());
        }
    }

    private void updateProduct() {
        try {
            List<Product> products = catalogService.listSellerProducts(sellerId)
                    .stream().filter(Product::isActive).toList();
            if (products.isEmpty()) {
                System.out.println("You have no active products to update.");
                return;
            }
            ProductMenu.printProducts(products);
            int productId = input.readInt("Product ID to update (0 = back): ", 0, Integer.MAX_VALUE);
            if (productId == 0) {
                return;
            }
            Product original = products.stream().filter(product -> product.getId() == productId)
                    .findFirst().orElseThrow(() -> new IllegalArgumentException(
                            "Choose one of your active products."));
            Product updatedProduct = readProductDetails(productId);
            boolean updated = catalogService.updateOwnProduct(
                    sellerId, updatedProduct, original.getStockQuantity());

            System.out.println(updated
                    ? "Product updated."
                    : "The product, stock, or seller approval changed. Reload and try again.");
        } catch (SQLException | IllegalArgumentException error) {
            System.out.println("Could not update the product: "
                    + error.getMessage());
        }
    }

    private void deactivateProduct() {
        listProducts();
        int productId = input.readInt("Product ID to remove from sale: ", 1,
                Integer.MAX_VALUE);

        System.out.print("Remove this product from sale? (Y/N): ");
        String answer = scanner.nextLine().trim();

        if (!answer.equalsIgnoreCase("Y")) {
            System.out.println("Action cancelled.");
            return;
        }

        try {
            boolean removed =
                    catalogService.deactivateOwnProduct(sellerId, productId);

            System.out.println(removed
                    ? "Product removed from sale."
                    : "Product not found or it does not belong to you.");
        } catch (SQLException | IllegalArgumentException error) {
            System.out.println("Could not remove the product: "
                    + error.getMessage());
        }
    }

    private Product readProductDetails(int productId) {
        String name = readProductName();
        Product.Category category = readCategory();
        BigDecimal price = readDecimal(
                "Price before VAT: ", BigDecimal.ZERO,
                new BigDecimal("9999999999.99"));
        BigDecimal vat = readDecimal(
                "VAT percent: ", BigDecimal.ZERO, new BigDecimal("100"));
        int stock = input.readInt("Stock quantity: ", 0, 1000000);
        Product.ProductCondition condition = readCondition();

        return new Product(
                productId,
                sellerId,
                name,
                category,
                price,
                vat,
                stock,
                condition,
                true,
                BigDecimal.ZERO
        );
    }

    private String readProductName() {
        while (true) {
            System.out.print("Product name: ");
            String value = scanner.nextLine().trim();

            var error = InputValidator.productName(value);
            if (error.isEmpty()) {
                return value;
            }

            System.out.println(error.get());
        }
    }

    private Product.Category readCategory() {
        System.out.println("Category:");
        System.out.println("1. Home and Furniture");
        System.out.println("2. Stationery and Office");
        System.out.println("3. Electronics");

        int choice = input.readInt("Choice: ", 1, 3);

        switch (choice) {
            case 1:
                return Product.Category.HOME_AND_FURNITURE;
            case 2:
                return Product.Category.STATIONERY_AND_OFFICE;
            default:
                return Product.Category.ELECTRONICS;
        }
    }

    private Product.ProductCondition readCondition() {
        System.out.println("Condition:");
        System.out.println("1. New");
        System.out.println("2. Second-hand");

        int choice = input.readInt("Choice: ", 1, 2);

        return choice == 1
                ? Product.ProductCondition.NEW
                : Product.ProductCondition.SECOND_HAND;
    }

    private BigDecimal readDecimal(String prompt, BigDecimal min,
                                   BigDecimal max) {
        while (true) {
            System.out.print(prompt);
            String value = scanner.nextLine().trim();

            try {
                BigDecimal number = new BigDecimal(value);
                if (number.compareTo(min) >= 0
                        && number.compareTo(max) <= 0
                        && number.stripTrailingZeros().scale() <= 2) {
                    return number;
                }
            } catch (NumberFormatException ignored) {
                // The message below asks for a new value.
            }

            System.out.printf("Enter a number from %s to %s with at most two decimal places.%n",
                    min, max);
        }
    }
}
