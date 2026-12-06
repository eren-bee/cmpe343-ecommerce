package edu.khas.cmpe343.product;

import edu.khas.cmpe343.cart.CartRepository;
import edu.khas.cmpe343.checkout.CheckoutMenu;
import edu.khas.cmpe343.ui.ConsoleInput;
import edu.khas.cmpe343.ui.ConsoleTable;
import edu.khas.cmpe343.ui.ConsoleTheme;

import java.math.RoundingMode;
import java.sql.SQLException;
import java.util.List;
import java.util.Scanner;

/**
 * Shows product search and rating options to a customer.
 */
public class ProductMenu {

    private final int currentUserId;
    private final CatalogService catalogService;
    private final CartRepository cart;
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
        this.cart = new CartRepository(dbPassword);
        this.ratingService = new RatingService(dbPassword);
        this.scanner = scanner;
        this.input = new ConsoleInput(scanner);
    }

    /**
     * Displays product browsing and rating options.
     *
     * @param checkout the signed-in user's checkout screen
     */
    public void show(CheckoutMenu checkout) {
        while (true) {
            ConsoleTheme.clearScreen();
            System.out.println("\n=== PRODUCTS ===");
            System.out.println("1. Search and browse products");
            System.out.println("2. Rate a purchased product");
            System.out.println("0. Back");
            int choice = input.readInt("Choice: ", 0, 2);

            if (choice == 0) {
                return;
            }
            ConsoleTheme.clearScreen();
            if (choice == 1) {
                System.out.println("\n=== SEARCH PRODUCTS ===");
                browseProducts(checkout);
            } else {
                System.out.println("\n=== RATE A PURCHASED PRODUCT ===");
                rateProduct();
            }
        }
    }

    private void browseProducts(CheckoutMenu checkout) {
        System.out.print("Product name (leave blank to show all): ");
        String keyword = scanner.nextLine().trim();

        ProductRepository.SortField field = readSortField();
        ProductRepository.SortDirection direction = readSortDirection();

        try {
            while (true) {
                List<Product> products = catalogService.search(keyword, field, direction);
                ConsoleTheme.clearScreen();
                System.out.println("\n=== PRODUCT CATALOG ===");
                printProducts(products);
                if (products.isEmpty()) {
                    input.waitForBack();
                    return;
                }
                if (!shopFromResults(products, checkout)) {
                    return;
                }
            }
        } catch (SQLException error) {
            System.out.println("Could not load products: " + error.getMessage());
            input.waitForBack();
        }
    }

    private boolean shopFromResults(List<Product> products, CheckoutMenu checkout) {
        while (true) {
            System.out.println("\n1) Add a product to the cart");
            System.out.println("2) Add a product and go to checkout");
            System.out.println("0) Back");
            int action = input.readInt("Choice: ", 0, 2);
            if (action == 0) {
                return false;
            }
            int productId = input.readInt("Product ID from the table (0 = cancel): ", 0, Integer.MAX_VALUE);
            if (productId == 0) {
                continue;
            }
            Product product = products.stream().filter(item -> item.getId() == productId)
                    .findFirst().orElse(null);
            if (product == null || product.getStockQuantity() == 0) {
                System.out.println("Choose an in-stock product from the table.");
                continue;
            }
            System.out.println("Selected: " + product.getName());
            int quantity = input.readInt("Quantity to add (0 = cancel): ", 0, product.getStockQuantity());
            if (quantity == 0) {
                continue;
            }
            try {
                cart.add(currentUserId, productId, quantity);
                System.out.println("Added to your cart.");
            } catch (IllegalArgumentException error) {
                System.out.println(error.getMessage());
                continue;
            } catch (SQLException error) {
                System.out.println("Could not update your cart. Please try again.");
                continue;
            }
            if (action == 2) {
                checkout.showCheckout(currentUserId);
                return true;
            }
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
        try {
            List<RatingService.PurchasedProduct> purchased =
                    ratingService.findPurchasedProducts(currentUserId);
            if (purchased.isEmpty()) {
                System.out.println("You have no delivered purchases to rate.");
                input.waitForBack();
                return;
            }
            ConsoleTable table = new ConsoleTable(new int[]{-6, 32, -12, -12},
                    "No.", "Purchased product", "Last order", "Your score");
            for (int i = 0; i < purchased.size(); i++) {
                RatingService.PurchasedProduct product = purchased.get(i);
                table.row(i + 1, product.name(), "#" + product.lastOrder(),
                        product.currentRating() == null ? "Not rated" : product.currentRating() + "/5");
            }
            table.end();
            int choice = input.readInt("Select a purchased product (0 = back): ", 0, purchased.size());
            if (choice == 0) {
                return;
            }
            RatingService.PurchasedProduct selected = purchased.get(choice - 1);
            System.out.println("Selected: " + selected.name());
            int score = input.readInt("Rating (1-5, 0 = cancel): ", 0, 5);
            if (score == 0) {
                return;
            }
            boolean saved = ratingService.rate(currentUserId, selected.id(), score);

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
        input.waitForBack();
    }

    /** Displays the complete product list for the admin menu. */
    public void showAllProducts() {
        try {
            printProducts(catalogService.listAllForAdmin());
        } catch (SQLException error) {
            System.out.println("Could not load products: " + error.getMessage());
        }
    }

    static void printProducts(List<Product> products) {
        if (products.isEmpty()) {
            System.out.println("No products found.");
            return;
        }

        System.out.println("\n--- Products ---");
        ConsoleTable table = new ConsoleTable(new int[]{-10, 26, 11, -13, -6, -7, 5, -5, 6},
                "ID", "Product", "Category", "Price (TL)", "VAT %", "Stock", "State", "Score", "Listed");
        for (Product product : products) {
            String category = switch (product.getCategory()) {
                case HOME_AND_FURNITURE -> "Home";
                case STATIONERY_AND_OFFICE -> "Stationery";
                case ELECTRONICS -> "Electronics";
            };
            table.row(product.getId(), product.getName(), category, product.getUnitPrice(),
                    product.getVatPercent(), product.getStockQuantity(),
                    product.getProductCondition() == Product.ProductCondition.NEW ? "New" : "Used",
                    product.getAverageRating().signum() == 0 ? "-"
                            : product.getAverageRating().setScale(2, RoundingMode.HALF_UP).toPlainString(),
                    product.isActive() ? "Yes" : "No");
        }
        table.end();
    }
}
