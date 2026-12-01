package edu.khas.cmpe343.report;

import java.sql.SQLException;

/**
 * Service layer coordinating system-wide reporting operations.
 */
public class ReportService {
    private final ReportRepository repository;

    /**
     * Constructs a ReportService connected to the database via ReportRepository.
     *
     * @param dbPassword the MySQL database password
     */
    public ReportService(String dbPassword) {
        this.repository = new ReportRepository(dbPassword);
    }

    /**
     * Generates a snapshot of current system-wide statistics.
     *
     * @return a SystemReport containing aggregated user, seller, and admin metrics
     * @throws SQLException if a database access error occurs
     */
    public SystemReport generateSystemReport() throws SQLException {
        return repository.fetchSystemReport();
    }
}