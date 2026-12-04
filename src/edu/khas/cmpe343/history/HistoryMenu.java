
package edu.khas.cmpe343.history;

import java.sql.SQLException;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Displays purchase history for customers and sales history for sellers.
 */
public final class HistoryMenu {

    private final HistoryRepository repository;

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")
                    .withZone(ZoneId.systemDefault());

    /**
     * Creates a history menu connected to the database.
     *
     * @param dbPassword the MySQL database password
     */
    public HistoryMenu(String dbPassword) {
        this.repository = new HistoryRepository(dbPassword);
    }

    /**
     * Displays all products purchased by a customer.
     *
     * @param customerId the customer's user ID
     */
    public void showPurchaseHistory(int customerId) {
        try {
            List<HistoryRepository.PurchaseHistoryEntry> history =
                    repository.findCustomerPurchases(customerId);

            System.out.println("\n========== MY PURCHASE HISTORY ==========");

            if (history.isEmpty()) {
                System.out.println("You have not made any purchases yet.");
                return;
            }

            for (HistoryRepository.PurchaseHistoryEntry entry : history) {
                System.out.printf("%nOrder #%d | %s%n",
                        entry.orderId(),
                        DATE_FORMAT.format(entry.createdAt()));

                System.out.printf("Product          : %s%n", entry.productName());
                System.out.printf("Quantity         : %d%n", entry.quantity());
                System.out.printf("Unit Price       : %s%n", entry.unitPrice());
                System.out.printf("Product Total    : %s%n", entry.lineTotal());
                System.out.printf("Items Total      : %s%n", entry.itemsTotal());
                System.out.printf("Shipping Fee     : %s%n", entry.shippingFee());
                System.out.printf("Discount         : %s%n", entry.discount());
                System.out.printf("Order Total      : %s%n", entry.orderTotal());
                System.out.println("-----------------------------------------");
            }

        } catch (SQLException error) {
            System.out.println(
                    "Purchase history could not be loaded. Please try again.");
        }
    }

    /**
     * Displays all products sold by a seller.
     *
     * @param sellerId the seller's user ID
     */
    public void showSalesHistory(int sellerId) {
        try {
            List<HistoryRepository.SalesHistoryEntry> history =
                    repository.findSellerSales(sellerId);

            System.out.println("\n========== MY SALES HISTORY ==========");

            if (history.isEmpty()) {
                System.out.println("You have not sold any products yet.");
                return;
            }

            for (HistoryRepository.SalesHistoryEntry entry : history) {
                System.out.printf("%nOrder #%d | %s%n",
                        entry.orderId(),
                        DATE_FORMAT.format(entry.createdAt()));

                System.out.printf("Customer         : %s%n", entry.customerName());
                System.out.printf("Product          : %s%n", entry.productName());
                System.out.printf("Quantity Sold    : %d%n", entry.quantity());
                System.out.printf("Unit Price       : %s%n", entry.unitPrice());
                System.out.printf("Sale Total       : %s%n", entry.lineTotal());
                System.out.println("--------------------------------------");
            }

        } catch (SQLException error) {
            System.out.println(
                    "Sales history could not be loaded. Please try again.");
        }
    }
}
