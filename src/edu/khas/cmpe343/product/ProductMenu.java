package edu.khas.cmpe343.product;

import edu.khas.cmpe343.ui.ConsoleInput;

import java.sql.SQLException;
import java.util.List;
import java.util.Scanner;

/**
 * Shows product search and rating options to a customer.
 */
public class ProductMenu {

    private final int currentUserId;
    private final CatalogService catalogService;
    private final RatingService ratingService;
    private final ConsoleInput input;
    private final Scanner scanner;

    /**
     * Creates the product menu for the logged-in user.
     *
     * @param currentUserId the logged-in user's ID
     * @param dbPassword the MySQL account password
     * @param scanner the shared console scanner
     */
    public ProductMenu(int currentUserId, String dbPassword, Scanner scanner) {
        this.currentUserId = currentUserId;
        this.catalogService = new CatalogService(dbPassword);
        this.ratingService = new RatingService(dbPassword);
        this.scanner = scanner;
        this.input = new ConsoleInput(scanner);
    }

    /**
     * Displays product browsing and rating options.
     */
    public void show() {
        while (true) {
            System.out.println("\n=== PRODUCTS ===");
            System.out.println("1. Search and browse products");
            System.out.println("2. Rate a purchased product");
            System.out.println("0. Back");
            int choice = input.readInt("Choice: ", 0, 2);

            if (choice == 0) {
                return;
            } else if (choice == 1) {
                browseProducts();
            } else {
                rateProduct();
            }
        }
    }

    private void browseProducts() {
        System.out.print("Product name (leave blank to show all): ");
        String keyword = scanner.nextLine().trim();

        ProductRepository.SortField field = readSortField();
        ProductRepository.SortDirection direction = readSortDirection();

        try {
            List<Product> products =
                    catalogService.search(keyword, field, direction);
            printProducts(products);
        } catch (SQLException error) {
            System.out.println("Could not load products: " + error.getMessage());
        }
    }

    private ProductRepository.SortField readSortField() {
        System.out.println("Sort by:");
        System.out.println("1. Name");
        System.out.println("2. Price");
        System.out.println("3. Rating");

        int choice = input.readInt("Choice: ", 1, 3);

        switch (choice) {
            case 1:
                return ProductRepository.SortField.NAME;
            case 2:
                return ProductRepository.SortField.PRICE;
            default:
                return ProductRepository.SortField.RATING;
        }
    }

    private ProductRepository.SortDirection readSortDirection() {
        System.out.println("Sort order:");
        System.out.println("1. Ascending");
        System.out.println("2. Descending");

        int choice = input.readInt("Choice: ", 1, 2);

        return choice == 1
                ? ProductRepository.SortDirection.ASCENDING
                : ProductRepository.SortDirection.DESCENDING;
    }

    /** Prompts for a product and saves the signed-in user's rating. */
    public void rateProduct() {
        int productId = input.readInt("Product ID: ", 1, Integer.MAX_VALUE);
        int score = input.readInt("Rating (1-5): ", 1, 5);

        try {
            boolean saved = ratingService.rate(currentUserId, productId, score);

            if (saved) {
                System.out.println("Rating saved.");
            } else {
                System.out.println("You can rate only a product you have purchased.");
            }
        } catch (SQLException error) {
            System.out.println("Could not save the rating: " + error.getMessage());
        } catch (IllegalArgumentException error) {
            System.out.println(error.getMessage());
        }
    }

    /** Displays the complete product list for the admin menu. */
    public void showAllProducts() {
        try {
            printProducts(catalogService.listAllForAdmin());
        } catch (SQLException error) {
            System.out.println("Could not load products: " + error.getMessage());
        }
    }

    private void printProducts(List<Product> products) {
        if (products.isEmpty()) {
            System.out.println("No products found.");
            return;
        }

        System.out.println("\n--- Products ---");
        for (Product product : products) {
            System.out.printf(
                    "ID: %d | %s | %s | Price before VAT: %s | VAT: %s%% | " +
                    "Stock: %d | Condition: %s | Rating: %s%n",
                    product.getId(),
                    product.getName(),
                    product.getCategory(),
                    product.getUnitPrice(),
                    product.getVatPercent(),
                    product.getStockQuantity(),
                    product.getProductCondition(),
                    product.getAverageRating()
            );
        }
    }
}