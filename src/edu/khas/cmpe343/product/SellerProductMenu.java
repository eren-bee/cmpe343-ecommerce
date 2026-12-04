package edu.khas.cmpe343.product;

import edu.khas.cmpe343.ui.ConsoleInput;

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
            System.out.println("\n=== MY PRODUCTS ===");
            System.out.println("1. List my products");
            System.out.println("2. Add a product");
            System.out.println("3. Update a product");
            System.out.println("4. Remove a product from sale");
            System.out.println("0. Back");

            int choice = input.readInt("Choice: ", 0, 4);

            switch (choice) {
                case 1:
                    listProducts();
                    break;
                case 2:
                    addProduct();
                    break;
                case 3:
                    updateProduct();
                    break;
                case 4:
                    deactivateProduct();
                    break;
                default:
                    return;
            }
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

            for (Product product : products) {
                printProduct(product);
            }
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
        listProducts();
        int productId = input.readInt("Product ID to update: ", 1,
                Integer.MAX_VALUE);
        Product updatedProduct = readProductDetails(productId);

        try {
            boolean updated =
                    catalogService.updateOwnProduct(sellerId, updatedProduct);

            System.out.println(updated
                    ? "Product updated."
                    : "Product not found or it does not belong to you.");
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
        String name = readRequiredText("Product name: ");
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

    private String readRequiredText(String prompt) {
        while (true) {
            System.out.print(prompt);
            String value = scanner.nextLine().trim();

            if (!value.isEmpty()) {
                return value;
            }

            System.out.println("This field cannot be empty.");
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
                        && number.compareTo(max) <= 0) {
                    return number;
                }
            } catch (NumberFormatException ignored) {
                // The message below asks for a new value.
            }

            System.out.println("Enter a valid number within the allowed range.");
        }
    }

    private void printProduct(Product product) {
        System.out.printf(
                "ID: %d | %s | %s | Price before VAT: %s | Stock: %d | " +
                "Condition: %s | Active: %s%n",
                product.getId(),
                product.getName(),
                product.getCategory(),
                product.getUnitPrice(),
                product.getStockQuantity(),
                product.getProductCondition(),
                product.isActive()
        );
    }
}