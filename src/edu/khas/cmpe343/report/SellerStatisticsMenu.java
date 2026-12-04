package edu.khas.cmpe343.report;

import java.sql.SQLException;

/**
 * Console view that displays the signed-in seller's own activity statistics.
 */
public class SellerStatisticsMenu {
    private final SellerStatisticsService statisticsService;

    /**
     * Creates a seller statistics menu connected to the database.
     *
     * @param dbPassword the MySQL database password
     */
    public SellerStatisticsMenu(String dbPassword) {
        this.statisticsService = new SellerStatisticsService(dbPassword);
    }

    /**
     * Loads and prints the statistics of the given seller.
     *
     * @param sellerId the signed-in seller's user ID taken from the session
     */
    public void show(int sellerId) {
        try {
            SellerStatistics s = statisticsService.getStatistics(sellerId);

            System.out.println("\n=== MY SELLER STATISTICS ===");
            System.out.println("--- Products ---");
            System.out.printf("Total Products       : %d%n", s.getTotalProducts());
            System.out.printf("Active Products      : %d%n", s.getActiveProducts());

            System.out.println("\n--- Sales ---");
            System.out.printf("Total Units Sold     : %d%n", s.getTotalUnitsSold());
            System.out.printf("Total Orders         : %d%n", s.getTotalOrders());
            System.out.printf("Total Sales Revenue  : %s TL%n", s.getTotalRevenue());
            System.out.println("  (VAT-inclusive product totals; shipping and order coupons excluded)");

            System.out.println("\n--- Ratings ---");
            if (s.hasRatings()) {
                System.out.printf("Average Rating       : %s / 5 (%d rating%s)%n",
                        s.getAverageRating(),
                        s.getRatingCount(),
                        s.getRatingCount() == 1 ? "" : "s");
            } else {
                System.out.println("Average Rating       : No ratings yet");
            }

            if (s.getTotalProducts() == 0) {
                System.out.println("\nYou have not listed any products yet.");
            } else if (s.getTotalOrders() == 0) {
                System.out.println("\nNone of your products have been sold yet.");
            }
        } catch (SecurityException | IllegalArgumentException e) {
            System.out.println(e.getMessage());
        } catch (SQLException e) {
            System.out.println("Database error while loading seller statistics: " + e.getMessage());
        }
    }
}
