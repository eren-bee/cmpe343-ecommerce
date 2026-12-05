
package edu.khas.cmpe343.menu;

import edu.khas.cmpe343.account.SessionUser;

import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Scanner;

/**
 * Provides terminal input and output helpers.
 */
public class AccountPrompt {

    /** Resets terminal styling. */
    public static final String RESET = "\u001B[0m";
    /** Applies bold styling. */
    public static final String BOLD = "\u001B[1m";
    /** Styles errors. */
    public static final String RED = "\u001B[31m";
    /** Styles success messages. */
    public static final String GREEN = "\u001B[32m";
    /** Styles input prompts. */
    public static final String YELLOW = "\u001B[33m";
    /** Styles headings and information. */
    public static final String CYAN = "\u001B[36m";

    private final Scanner scanner;

    /**
     * Creates the terminal helper.
     *
     * @param scanner shared program scanner
     */
    public AccountPrompt(Scanner scanner) {
        this.scanner = scanner;
    }

    /**
     * Returns the shared scanner.
     *
     * @return shared scanner
     */
    public Scanner scanner() {
        return scanner;
    }

    /**
     * Reads a trimmed line of input.
     *
     * @param prompt input message
     * @return entered text
     */
    public String readLine(String prompt) {

        System.out.print(YELLOW + prompt + RESET);

        return scanner.nextLine().trim();
    }

    /**
     * Reads a valid integer within the specified range.
     *
     * @param prompt input message
     * @param min minimum allowed value
     * @param max maximum allowed value
     * @return valid integer
     */
    public int readChoice(String prompt, int min, int max) {

        while (true) {

            String line = readLine(prompt);

            try {

                int value = Integer.parseInt(line);

                if (value >= min && value <= max) {
                    return value;
                }

            } catch (NumberFormatException ignored) {
                // Invalid input is handled below.
            }

            error(
                "Please enter a number between "
                + min + " and " + max + "."
            );
        }
    }

    /** Keeps the current page visible until the user chooses Back. */
    public void waitForBack() {
        readChoice("\n0) Back: ", 0, 0);
    }

    /**
     * Reads a hidden password in a terminal or reads redirected test input.
     *
     * @param prompt password input message
     * @return entered password characters
     */
    public char[] readPassword(String prompt) {

        var console = System.console();
        if (console != null) {
            char[] password = console.readPassword("%s", YELLOW + prompt + RESET);
            if (password == null) {
                throw new NoSuchElementException();
            }
            return password;
        }
        System.out.print(prompt);
        return scanner.nextLine().toCharArray();
    }

    /**
     * Requests confirmation from the user.
     *
     * @param question confirmation message
     * @return true if confirmed
     */
    public boolean confirm(String question) {

        while (true) {

            String answer = readLine(
                question + " (y/n): "
            ).toLowerCase(Locale.ROOT);

            if (answer.equals("y")
                || answer.equals("yes")) {

                return true;
            }

            if (answer.equals("n")
                || answer.equals("no")) {

                return false;
            }

            error("Please type 'y' or 'n'.");
        }
    }

    /**
     * Displays a menu header and current user information.
     *
     * @param title menu title
     * @param session current session or null
     */
    public void header(String title, SessionUser session) {

        String line = "=".repeat(56);

        System.out.println();
        System.out.println(CYAN + line + RESET);

        if (session != null) {

            System.out.println(
                BOLD + "  " + session.fullName()
                + " [" + session.role() + "]" + RESET
            );

            System.out.println(
                CYAN + "-".repeat(56) + RESET
            );
        }

        System.out.println(
            BOLD + CYAN + "  " + title + RESET
        );

        System.out.println(CYAN + line + RESET);
    }

    /**
     * Displays a numbered menu option.
     *
     * @param number option number
     * @param text option description
     */
    public void option(int number, String text) {

        System.out.printf(
            "  %s%2d%s) %s%n",
            BOLD, number, RESET, text
        );
    }

    /**
     * Displays a success message.
     *
     * @param message success message
     */
    public void success(String message) {

        System.out.println(GREEN + message + RESET);
    }

    /**
     * Displays an error message.
     *
     * @param message error message
     */
    public void error(String message) {

        System.out.println(RED + message + RESET);
    }

    /**
     * Displays an informational message.
     *
     * @param message information message
     */
    public void info(String message) {

        System.out.println(CYAN + message + RESET);
    }
}
