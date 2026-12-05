package edu.khas.cmpe343.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/** Opens a connection to the local project database. */
public class DatabaseConnection {
    /** Creates the database connection helper. */
    public DatabaseConnection() {
    }

    private static final String PORT = System.getProperty("cmpe343.db.port", "3306");
    private static final String URL = "jdbc:mysql://localhost:" + PORT + "/cmpe343";
    private static final String USER = "myuser";

    /**
     * Opens a connection that the caller closes after use.
     *
     * @param password the application account password
     * @return an open database connection
     * @throws SQLException if the connection fails
     */
    public static Connection open(String password) throws SQLException {
        return DriverManager.getConnection(URL + "?connectTimeout=5000", USER, password);
    }

    /**
     * Verifies connectivity and the presence of the store tables before login.
     *
     * @param password application database password
     * @throws SQLException if the user cannot access the required tables
     */
    public static void verify(String password) throws SQLException {
        String[] tables = {"users", "seller_profiles", "products", "cart_items", "orders",
                "order_items", "ratings", "coupons", "profile_changes", "admin_actions"};
        try (Connection connection = open(password);
             var statement = connection.createStatement()) {
            for (String table : tables) {
                statement.executeQuery("SELECT 1 FROM " + table + " LIMIT 0").close();
            }
        }
    }
}
