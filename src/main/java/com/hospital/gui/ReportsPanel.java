package com.hospital.gui;

import com.hospital.core.ApplicationContext;
import com.hospital.reports.HospitalReport;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.List;

/**
 * Reports & Analytics screen (Member 4):
 * Generates Financial, Daily Operations, Pharmacy Inventory, and Doctor Workload reports
 * with one-click CSV export.
 */
public class ReportsPanel extends RefreshablePanel {
    private final ApplicationContext ctx;
    private final JComboBox<String> reportTypeCombo = new JComboBox<>(new String[]{
            "Financial & Revenue Report",
            "Daily Operations Report",
            "Pharmacy Inventory & Stock Health Report",
            "Doctor Workload & Utilization Report"
    });
    private final JTextField dateField = new JTextField(LocalDate.now().toString(), 11);
    private final JLabel summaryLabel = new JLabel(" ");
    private final DefaultTableModel tableModel = new DefaultTableModel() {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable table = new JTable(tableModel);
    private HospitalReport currentReport;

    public ReportsPanel(ApplicationContext ctx) {
        this.ctx = ctx;
        setLayout(new BorderLayout(12, 12));
        setBorder(new EmptyBorder(16, 18, 16, 18));
        buildUi();
    }

    private void buildUi() {
        JPanel top = new JPanel(new BorderLayout(10, 8));

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        controls.add(new JLabel("Report:"));
        controls.add(reportTypeCombo);
        controls.add(new JLabel("Date (Daily Ops):"));
        controls.add(dateField);
        JButton genBtn = Theme.primaryButton("Generate Report");
        JButton exportBtn = Theme.secondaryButton("Export CSV");

        genBtn.addActionListener(e -> refreshData());
        reportTypeCombo.addActionListener(e -> refreshData());
        exportBtn.addActionListener(e -> exportCsv());

        controls.add(genBtn);
        controls.add(exportBtn);

        summaryLabel.setFont(Theme.SUBTITLE_FONT);
        summaryLabel.setForeground(Theme.PRIMARY);
        summaryLabel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER_LIGHT),
                new EmptyBorder(8, 12, 8, 12)
        ));

        top.add(controls, BorderLayout.NORTH);
        top.add(summaryLabel, BorderLayout.SOUTH);

        Theme.styleTable(table);
        add(top, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        Theme.runSafely(this, () -> {
            currentReport = switch (reportTypeCombo.getSelectedIndex()) {
                case 0 -> ctx.getReportService().generateFinancialReport();
                case 1 -> ctx.getReportService().generateDailyOperationsReport(LocalDate.parse(dateField.getText().trim()));
                case 2 -> ctx.getReportService().generatePharmacyInventoryReport();
                default -> ctx.getReportService().generateDoctorWorkloadReport();
            };

            summaryLabel.setText(currentReport.getSummary());
            tableModel.setColumnIdentifiers(currentReport.getColumns().toArray());
            tableModel.setRowCount(0);
            for (List<String> row : currentReport.getRows()) {
                tableModel.addRow(row.toArray());
            }
        });
    }

    private void exportCsv() {
        if (currentReport == null) {
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File(currentReport.getTitle().toLowerCase()
                .replaceAll("[^a-z0-9]+", "_") + ".csv"));
        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            Theme.runSafely(this, () -> {
                try {
                    Files.writeString(chooser.getSelectedFile().toPath(),
                            currentReport.toCsv(), StandardCharsets.UTF_8);
                    JOptionPane.showMessageDialog(this, "Report exported successfully to:\n"
                            + chooser.getSelectedFile().getAbsolutePath());
                } catch (Exception ex) {
                    throw new com.hospital.exception.DataPersistenceException("Failed to export report: " + ex.getMessage(), ex);
                }
            });
        }
    }
}
