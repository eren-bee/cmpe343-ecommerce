
package edu.khas.cmpe343.history;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Displays purchase history for customers and sales history for sellers.
 * Rows returned by {@link HistoryRepository} are grouped by order so that each
 * order header and its totals are printed once, followed by its products.
 */
public final class HistoryMenu {

    private final HistoryRepository repository;

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")
                    .withZone(ZoneId.systemDefault());

    private static final String ITEM_FORMAT =
            "  %-28s x%-4d %10s TL  VAT %6s%%  = %11s TL%n";

    /**
     * Creates a history menu connected to the database.
     *
     * @param dbPassword the MySQL database password
     */
    public HistoryMenu(String dbPassword) {
        this.repository = new HistoryRepository(dbPassword);
    }

    /**
     * Displays every order placed by the signed-in user, together with the
     * purchased products, quantities, prices and order totals.
     *
     * @param customerId the signed-in user's ID taken from the session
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

            Map<Integer, List<HistoryRepository.PurchaseHistoryEntry>> orders =
                    new LinkedHashMap<>();
            for (HistoryRepository.PurchaseHistoryEntry entry : history) {
                orders.computeIfAbsent(entry.orderId(), id -> new ArrayList<>()).add(entry);
            }

            BigDecimal totalSpent = BigDecimal.ZERO;

            for (List<HistoryRepository.PurchaseHistoryEntry> lines : orders.values()) {
                HistoryRepository.PurchaseHistoryEntry first = lines.get(0);

                System.out.printf("%nOrder #%d | %s%n",
                        first.orderId(),
                        DATE_FORMAT.format(first.createdAt()));
                System.out.println("-----------------------------------------");

                for (HistoryRepository.PurchaseHistoryEntry line : lines) {
                    System.out.printf(ITEM_FORMAT,
                            shorten(line.productName()),
                            line.quantity(),
                            line.unitPrice(),
                            line.vatPercent(),
                            line.lineTotal());
                }

                System.out.printf("Items Total      : %s TL%n", first.itemsTotal());
                System.out.printf("Shipping Fee     : %s TL%n", first.shippingFee());
                System.out.printf("Discount         : -%s TL%n", first.discount());
                System.out.printf("Order Total      : %s TL%n", first.orderTotal());
                System.out.println("-----------------------------------------");

                totalSpent = totalSpent.add(first.orderTotal());
            }

            System.out.printf("%nTotal orders: %d | Total spent: %s TL%n",
                    orders.size(), totalSpent);

        } catch (SQLException error) {
            System.out.println(
                    "Purchase history could not be loaded. Please try again.");
        }
    }

    /**
     * Displays every sale of the signed-in seller's products, grouped by order.
     * Product names and prices come from the order snapshot, so sales of
     * products that were later deactivated or edited are still shown correctly.
     *
     * @param sellerId the signed-in seller's ID taken from the session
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

            Map<Integer, List<HistoryRepository.SalesHistoryEntry>> orders =
                    new LinkedHashMap<>();
            for (HistoryRepository.SalesHistoryEntry entry : history) {
                orders.computeIfAbsent(entry.orderId(), id -> new ArrayList<>()).add(entry);
            }

            int totalUnits = 0;
            BigDecimal totalRevenue = BigDecimal.ZERO;

            for (List<HistoryRepository.SalesHistoryEntry> lines : orders.values()) {
                HistoryRepository.SalesHistoryEntry first = lines.get(0);
                BigDecimal orderSales = BigDecimal.ZERO;

                System.out.printf("%nOrder #%d | %s | Customer: %s%n",
                        first.orderId(),
                        DATE_FORMAT.format(first.createdAt()),
                        first.customerName());
                System.out.println("--------------------------------------");

                for (HistoryRepository.SalesHistoryEntry line : lines) {
                    System.out.printf(ITEM_FORMAT,
                            shorten(line.productName()),
                            line.quantity(),
                            line.unitPrice(),
                            line.vatPercent(),
                            line.lineTotal());

                    orderSales = orderSales.add(line.lineTotal());
                    totalUnits += line.quantity();
                }

                System.out.printf("Your Sales In Order : %s TL%n", orderSales);
                System.out.println("--------------------------------------");

                totalRevenue = totalRevenue.add(orderSales);
            }

            System.out.printf("%nOrders: %d | Units sold: %d | Sales revenue (VAT incl.): %s TL%n",
                    orders.size(), totalUnits, totalRevenue);

        } catch (SQLException error) {
            System.out.println(
                    "Sales history could not be loaded. Please try again.");
        }
    }

    /**
     * Shortens long product names so that table columns stay aligned.
     *
     * @param name the product name
     * @return the name, truncated to 28 characters if necessary
     */
    private static String shorten(String name) {
        return name.length() <= 28 ? name : name.substring(0, 25) + "...";
    }
}
