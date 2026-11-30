package edu.khas.cmpe343.config;

import java.io.Console;
import java.sql.SQLException;
import java.util.Arrays;

/** Checks whether Java can connect to the project database. */
public class DatabaseConnectionCheck {
    /**
     * Reads the MySQL password and runs a test query.
     *
     * @param args unused command-line arguments
     */
    public static void main(String[] args) {
        Console console = System.console();
        if (console == null) {
            System.err.println("Bu testi PowerShell terminalinden çalıştır.");
            return;
        }

        char[] password = console.readPassword("MySQL myuser parolası: ");
        if (password == null || password.length == 0) {
            System.err.println("Parola girilmedi.");
            return;
        }

        try (var connection = DatabaseConnection.open(new String(password));
             var statement = connection.prepareStatement("SELECT 1");
             var result = statement.executeQuery()) {
            if (result.next()) {
                System.out.println("Java-MySQL bağlantısı başarılı. Sonuç: " + result.getInt(1));
            }
        } catch (SQLException error) {
            System.err.println("MySQL bağlantı hatası: " + error.getMessage());
        } finally {
            Arrays.fill(password, '\0');
        }
    }
}