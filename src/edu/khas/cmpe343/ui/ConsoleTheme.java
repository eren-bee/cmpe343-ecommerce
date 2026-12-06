package edu.khas.cmpe343.ui;

/** Displays the Has Express brand and manages terminal screen updates. */
public final class ConsoleTheme {
    /** Store name shared by the storefront screens. */
    public static final String STORE_NAME = "Has Express";

    private static final String CYAN = "\u001B[96m";
    private static final String AMBER = "\u001B[93m";
    private static final String DIM = "\u001B[90m";
    private static final String RESET = "\u001B[0m";
    private static final String[] HAS = {
        "█   █  ███   ████",
        "█   █ █   █ █    ",
        "█████ █████  ███ ",
        "█   █ █   █     █",
        "█   █ █   █ ████ ",
    };
    private static final String[] EXPRESS = {
        "█████ █   █ ████  ████  █████  ████  ████",
        "█      █ █  █   █ █   █ █     █     █    ",
        "████    █   ████  ████  ████   ███   ███ ",
        "█      █ █  █     █  █  █         █     █",
        "█████ █   █ █     █   █ █████ ████  ████ ",
    };

    private ConsoleTheme() {
    }

    /** Displays the storefront logo and its opening animation. */
    public static void showStartup() {
        clearScreen();
        printLogo();
        animate("Opening storefront", false);
    }

    /** Displays the departure animation and closing message. */
    public static void showShutdown() {
        if (supportsScreenUpdates()) {
            printLogo();
        }
        animate("Dispatch complete", true);
        System.out.println("  Thank you for visiting " + STORE_NAME + ".");
    }

    /** Clears the current screen and moves the cursor to the upper left. */
    public static void clearScreen() {
        if (supportsScreenUpdates()) {
            System.out.print("\033[2J\033[H");
            System.out.flush();
        }
    }

    /** Moves the cursor to the upper left for animation frames of the same size. */
    public static void homeCursor() {
        if (supportsScreenUpdates()) {
            System.out.print("\033[H");
        }
    }

    /** @return whether output is connected to a console that can redraw a screen */
    public static boolean supportsScreenUpdates() {
        return System.console() != null && (!"dumb".equals(System.getenv("TERM"))
                || System.getProperty("os.name").startsWith("Windows"));
    }

    /**
     * Spaces animation frames without discarding an interruption.
     *
     * @param milliseconds time between animation frames
     */
    public static void pause(long milliseconds) {
        try {
            Thread.sleep(milliseconds);
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
        }
    }

    private static void printLogo() {
        if (!supportsScreenUpdates()) {
            System.out.println(STORE_NAME);
            return;
        }
        boolean supportsBlockLetters = System.console().charset().newEncoder().canEncode('█');
        System.out.println("\n  " + DIM + "-".repeat(62) + RESET + "\n");
        for (int line = 0; line < HAS.length; line++) {
            String has = supportsBlockLetters ? HAS[line] : HAS[line].replace('█', '#');
            String express = supportsBlockLetters ? EXPRESS[line] : EXPRESS[line].replace('█', '#');
            System.out.println("    " + AMBER + has + "     " + CYAN + express + RESET);
        }
        System.out.println("\n  " + DIM + "-".repeat(62) + RESET);
    }

    private static void animate(String status, boolean closing) {
        if (!supportsScreenUpdates()) {
            System.out.println(status + "...");
            return;
        }
        int width = 30;
        for (int step = 0; step <= width && !Thread.currentThread().isInterrupted(); step += 2) {
            int filled = closing ? width - step : step;
            System.out.printf("\r  %s%s%s%s%s  %s", CYAN, "=".repeat(filled),
                    AMBER + ">" + DIM, "-".repeat(width - filled), RESET, status);
            System.out.flush();
            pause(closing ? 32 : 46);
        }
        System.out.println("\n");
    }
}
