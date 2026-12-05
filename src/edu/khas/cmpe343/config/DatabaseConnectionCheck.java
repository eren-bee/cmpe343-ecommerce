package edu.khas.cmpe343.config;

import java.io.Console;
import java.sql.SQLException;
import java.util.Arrays;

/** Checks whether Java can connect to the project database. */
public class DatabaseConnectionCheck {
    /** Creates the command-line database connection checker. */
    public DatabaseConnectionCheck() {
    }

    /**
     * Reads the MySQL password and runs a test query.
     *
     * @param args unused command-line arguments
     */
    public static void main(String[] args) {
        Console console = System.console();
        if (console == null) {
            System.err.println("Please run this test from a PowerShell terminal.");
            return;
        }

        char[] password = console.readPassword("MySQL myuser password: ");
        if (password == null || password.length == 0) {
            System.err.println("No password entered.");
            return;
        }

        try (var connection = DatabaseConnection.open(new String(password));
             var statement = connection.prepareStatement("SELECT 1");
             var result = statement.executeQuery()) {
            if (result.next()) {
                System.out.println("Java-MySQL connection successful. Result: " + result.getInt(1));
            }
        } catch (SQLException error) {
            System.err.println("MySQL connection error: " + error.getMessage());
        } finally {
            Arrays.fill(password, '\0');
        }
    }
}