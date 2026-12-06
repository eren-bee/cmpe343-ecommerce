package edu.khas.cmpe343.checkout;

import edu.khas.cmpe343.ui.ConsoleTable;

import java.util.List;

/** Displays the priced items used in both the cart preview and checkout. */
public final class OrderItemTable {
    private OrderItemTable() {
    }

    /**
     * Prints product quantities, pre-tax unit prices and final line totals.
     *
     * @param items lines from the current checkout quote
     */
    public static void print(List<OrderItem> items) {
        ConsoleTable table = new ConsoleTable(new int[]{30, -8, -14, -7, -16},
                "Product", "Quantity", "Unit net (TL)", "VAT %", "With VAT (TL)");
        for (OrderItem item : items) {
            table.row(item.productName(), item.quantity(), item.unitPrice(),
                    item.vatPercent(), item.lineTotal());
        }
        table.end();
    }
}
