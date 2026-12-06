package edu.khas.cmpe343.checkout;

import edu.khas.cmpe343.ui.ConsoleTheme;

import java.math.BigDecimal;
import java.util.concurrent.ThreadLocalRandom;

/** Draws a discount and displays the corresponding wheel segment. */
final class CouponWheel {
    enum Prize {
        FIVE_PERCENT(Coupon.Type.PERCENTAGE, 5, "5%"),
        TWENTY_FIVE_LIRA(Coupon.Type.FIXED, 25, "25 TL"),
        TEN_PERCENT(Coupon.Type.PERCENTAGE, 10, "10%"),
        FIFTY_LIRA(Coupon.Type.FIXED, 50, "50 TL");

        private final Coupon.Type type;
        private final BigDecimal value;
        private final String label;

        Prize(Coupon.Type type, int value, String label) {
            this.type = type;
            this.value = BigDecimal.valueOf(value);
            this.label = label;
        }

        Coupon.Type type() { return type; }
        BigDecimal value() { return value; }
    }

    private CouponWheel() {
    }

    static Prize draw() {
        Prize[] prizes = Prize.values();
        return prizes[ThreadLocalRandom.current().nextInt(prizes.length)];
    }

    static void show(Prize winner) {
        Prize[] prizes = Prize.values();
        ConsoleTheme.clearScreen();
        if (ConsoleTheme.supportsScreenUpdates()) {
            int frames = prizes.length * 3 + winner.ordinal();
            for (int frame = 0; frame < frames && !Thread.currentThread().isInterrupted(); frame++) {
                ConsoleTheme.homeCursor();
                printWheel(prizes[frame % prizes.length]);
                System.out.flush();
                ConsoleTheme.pause(55 + frame * 11L);
            }
            ConsoleTheme.homeCursor();
        }
        printWheel(winner);
        System.out.println("            You won " + winner.label + " off your next order!");
    }

    private static void printWheel(Prize selected) {
        System.out.println("""
                          H A S   E X P R E S S
                              REWARD WHEEL
                """);
        System.out.printf("""
                            .---------------------.
                       .----'                     '----.
                    .--'                               '--.
                  /  \\            %s            /  \\
                 /       \\                           /       \\
                |             \\                 /             |
                |  %s         +         %s  |
                |             /                 \\             |
                 \\       /                           \\       /
                  \\  /            %s            \\  /
                    '--.                               .--'
                       '----.                     .----'
                            '---------------------'

                """, segment(Prize.FIVE_PERCENT, selected), segment(Prize.FIFTY_LIRA, selected),
                segment(Prize.TWENTY_FIVE_LIRA, selected), segment(Prize.TEN_PERCENT, selected));
    }

    private static String segment(Prize prize, Prize selected) {
        String label = prize == selected ? "[ " + prize.label + " ]" : prize.label;
        int padding = 11 - label.length();
        return " ".repeat(padding / 2) + label + " ".repeat(padding - padding / 2);
    }
}
