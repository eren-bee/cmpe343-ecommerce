package edu.khas.cmpe343.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/** Opens a connection to the local project database. */
public class DatabaseConnection {
    /** Creates the database connection helper. */
    public DatabaseConnection() {
    }

    private static final String URL = "jdbc:mysql://localhost:3306/cmpe343";
    private static final String USER = "myuser";

    /**
     * Opens a connection that the caller closes after use.
     *
     * @param password the application account password
     * @return an open database connection
     * @throws SQLException if the connection fails
     */
    public static Connection open(String password) throws SQLException {
        return DriverManager.getConnection(URL, USER, password);
    }
}