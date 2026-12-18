package com.hospital.reports;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Structured report payload supporting tabular GUI display and CSV/TXT export.
 */
public class HospitalReport {
    private final String title;
    private final String summary;
    private final List<String> columns;
    private final List<List<String>> rows;
    private final LocalDateTime generatedAt;

    public HospitalReport(String title, String summary, List<String> columns, List<List<String>> rows) {
        this.title = title;
        this.summary = summary;
        this.columns = columns;
        this.rows = rows;
        this.generatedAt = LocalDateTime.now();
    }

    public String getTitle() {
        return title;
    }

    public String getSummary() {
        return summary;
    }

    public List<String> getColumns() {
        return columns;
    }

    public List<List<String>> getRows() {
        return rows;
    }

    public LocalDateTime getGeneratedAt() {
        return generatedAt;
    }

    public String toCsv() {
        StringBuilder sb = new StringBuilder();
        sb.append(String.join(",", columns.stream().map(this::escapeCsv).toList())).append("\n");
        for (List<String> row : rows) {
            sb.append(String.join(",", row.stream().map(this::escapeCsv).toList())).append("\n");
        }
        return sb.toString();
    }

    private String escapeCsv(String value) {
        String safe = value == null ? "" : value;
        if (safe.contains(",") || safe.contains("\"") || safe.contains("\n")) {
            return "\"" + safe.replace("\"", "\"\"") + "\"";
        }
        return safe;
    }
}
