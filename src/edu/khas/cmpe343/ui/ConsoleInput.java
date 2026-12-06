package edu.khas.cmpe343.ui;

import java.util.NoSuchElementException;
import java.util.Scanner;

/** Reads and validates input for the console menus. */
public class ConsoleInput {
    private final Scanner scanner;

    /**
     * Creates a reader that uses the application's shared scanner.
     *
     * @param scanner the scanner used to read input
     */
    public ConsoleInput(Scanner scanner) {
        this.scanner = scanner;
    }

    /**
     * Keeps asking until the user enters an integer in the given range.
     *
     * @param prompt the message shown before reading input
     * @param min the smallest allowed value
     * @param max the largest allowed value
     * @return the integer entered by the user
     * @throws NoSuchElementException if the input stream ends
     */
    public int readInt(String prompt, int min, int max) {
        while (true) {
            System.out.print(prompt);
            String line = scanner.nextLine().trim();

            try {
                int value = Integer.parseInt(line);
                if (value >= min && value <= max) {
                    return value;
                }
            } catch (NumberFormatException ignored) {
                // The same message covers invalid text and out-of-range values.
            }

            System.out.printf("Enter a number between %d and %d.%n", min, max);
        }
    }

    /** Keeps the current page visible until the user chooses Back. */
    public void waitForBack() {
        readInt("\n0) Back: ", 0, 0);
    }
}
