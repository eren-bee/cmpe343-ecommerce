package edu.khas.cmpe343.report;

import java.sql.SQLException;

public class ReportService {
    private final ReportRepository repository;

    public ReportService(String dbPassword) {
        this.repository = new ReportRepository(dbPassword);
    }

    public SystemReport generateSystemReport() throws SQLException {
        return repository.fetchSystemReport();
    }
}