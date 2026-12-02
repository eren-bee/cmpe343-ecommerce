
package edu.khas.cmpe343.account;

import edu.khas.cmpe343.config.DatabaseConnection;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;

/**
 * Provides database connection and transaction support
 * for account management operations.
 */
final class DbSupport {

    /**
     * Represents a database operation.
     *
     * @param <T> the result type
     */
    @FunctionalInterface
    interface SqlWork<T> {

        /**
         * Executes a database operation.
         *
         * @param connection active database connection
         * @return operation result
         * @throws SQLException if a database error occurs
         */
        T run(Connection connection) throws SQLException;
    }

    private final String dbPassword;

    /**
     * Creates a database support object.
     *
     * @param dbPassword MySQL connection password
     */
    DbSupport(String dbPassword) {

        this.dbPassword = dbPassword;
    }

    /**
     * Executes a database operation using an open connection.
     *
     * @param work database operation
     * @param <T> result type
     * @return operation result
     * @throws SQLException if a database error occurs
     */
    <T> T read(SqlWork<T> work) throws SQLException {

        try (
            Connection connection =
                DatabaseConnection.open(dbPassword)
        ) {

            return work.run(connection);
        }
    }

    /**
     * Executes a database operation inside a transaction.
     *
     * @param work database operation
     * @param <T> result type
     * @return operation result
     * @throws SQLException if the transaction fails
     */
    <T> T inTransaction(
        SqlWork<T> work
    ) throws SQLException {

        try (
            Connection connection =
                DatabaseConnection.open(dbPassword)
        ) {

            connection.setAutoCommit(false);

            try {

                T result = work.run(connection);

                connection.commit();

                return result;

            } catch (
                SQLException | RuntimeException exception
            ) {

                rollbackQuietly(connection, exception);

                throw exception;
            }
        }
    }

    /**
     * Checks whether a database constraint was violated.
     *
     * @param exception database exception
     * @return true if a constraint violation occurred
     */
    static boolean isConstraintViolation(
        SQLException exception
    ) {

        return exception instanceof
                   SQLIntegrityConstraintViolationException
            || exception.getErrorCode() == 1062
            || "23000".equals(exception.getSQLState());
    }

    /**
     * Rolls back a failed database transaction.
     *
     * @param connection active database connection
     * @param originalException original transaction error
     */
    private static void rollbackQuietly(
        Connection connection,
        Exception originalException
    ) {

        try {

            connection.rollback();

        } catch (SQLException rollbackError) {

            originalException.addSuppressed(rollbackError);
        }
    }
}
