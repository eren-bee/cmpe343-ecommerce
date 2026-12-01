package edu.khas.cmpe343.ui;

/** Displays the store's opening and closing screens. */
public final class ConsoleTheme {
    private static final String CYAN = "\u001B[36m";
    private static final String RESET = "\u001B[0m";

    /** Prevents creation of theme objects. */
    private ConsoleTheme() {
    }

    /** Prints the opening banner and plays the startup animation. */
    public static void showStartup() {
        System.out.println(CYAN + "+-----------------+");
        System.out.println("|  CMPE343 STORE  |");
        System.out.println("+-----------------+" + RESET);
        animate("Opening store");
    }

    /** Plays the shutdown animation and prints a farewell message. */
    public static void showShutdown() {
        animate("Closing store");
        System.out.println("Thank you for visiting the CMPE343 store!");
    }

    /**
     * Shows three frames on the same console line.
     *
     * @param message the text displayed next to the animation
     */
    private static void animate(String message) {
        String[] frames = {"[.  ]", "[.. ]", "[...]"};

        try {
            for (String frame : frames) {
                System.out.print("\r" + message + " " + frame);
                System.out.flush();
                Thread.sleep(150);
            }
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
        }

        System.out.println();
    }
}