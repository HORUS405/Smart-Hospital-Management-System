package com.hospital.gui;

import com.hospital.auth.Permission;
import com.hospital.core.ApplicationContext;
import com.hospital.patient.Patient;
import com.hospital.pharmacy.Medication;
import com.hospital.pharmacy.Prescription;
import com.hospital.pharmacy.PrescriptionItem;
import com.hospital.util.DateTimeUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Pharmacy & Inventory screen (Member 3):
 * Pending Prescriptions (dispense, partial dispense, reject) and searchable Medication Inventory
 * with stock status indicators, Add Medication, and Restock dialogs.
 */
public class PharmacyInventoryPanel extends RefreshablePanel {
    private final ApplicationContext ctx;

    private final DefaultTableModel rxModel = new DefaultTableModel(
            new String[]{"Rx ID", "Issued At", "Patient", "Items", "Status", "Notes"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable rxTable = new JTable(rxModel);

    private final JTextField searchMedField = new JTextField(22);
    private final DefaultTableModel medModel = new DefaultTableModel(
            new String[]{"ID", "Medication", "Generic", "Category", "Price (EGP)", "Stock", "Reorder", "Status"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable medTable = new JTable(medModel);

    public PharmacyInventoryPanel(ApplicationContext ctx) {
        this.ctx = ctx;
        setLayout(new BorderLayout(12, 12));
        setBorder(new EmptyBorder(16, 18, 16, 18));
        buildUi();
    }

    private void buildUi() {
        boolean canDispense = ctx.getSession().getCurrentUser()
                .map(u -> u.hasPermission(Permission.DISPENSE_MEDICATION)).orElse(false);
        boolean canManageInv = ctx.getSession().getCurrentUser()
                .map(u -> u.hasPermission(Permission.MANAGE_INVENTORY)).orElse(false);

        JTabbedPane tabs = new JTabbedPane();

        // Tab 1: Prescriptions
        JPanel rxPanel = new JPanel(new BorderLayout(10, 10));
        rxPanel.setBorder(new EmptyBorder(10, 4, 4, 4));
        JPanel rxBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton dispenseBtn = Theme.primaryButton("Dispense / Partial Fulfill");
        JButton rejectBtn = Theme.dangerButton("Reject Prescription");
        dispenseBtn.setEnabled(canDispense);
        rejectBtn.setEnabled(canDispense);
        dispenseBtn.addActionListener(e -> openDispenseDialog());
        rejectBtn.addActionListener(e -> rejectSelectedPrescription());
        rxBar.add(rejectBtn);
        rxBar.add(dispenseBtn);

        Theme.styleTable(rxTable);
        rxTable.getColumnModel().getColumn(4).setCellRenderer(Theme.statusBadgeRenderer());
        rxPanel.add(rxBar, BorderLayout.NORTH);
        rxPanel.add(new JScrollPane(rxTable), BorderLayout.CENTER);

        // Tab 2: Inventory
        JPanel invPanel = new JPanel(new BorderLayout(10, 10));
        invPanel.setBorder(new EmptyBorder(10, 4, 4, 4));
        JPanel invBar = new JPanel(new BorderLayout(8, 0));
        JPanel searchRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        searchMedField.putClientProperty("JTextField.placeholderText", "Search medication name, generic, category...");
        JButton searchBtn = Theme.secondaryButton("Search");
        searchBtn.addActionListener(e -> refreshMedications());
        searchMedField.addActionListener(e -> refreshMedications());
        searchRow.add(searchMedField);
        searchRow.add(searchBtn);

        JPanel invActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton restockBtn = Theme.secondaryButton("+ Add Stock");
        JButton addMedBtn = Theme.primaryButton("+ New Medication");
        restockBtn.setEnabled(canManageInv);
        addMedBtn.setEnabled(canManageInv);
        restockBtn.addActionListener(e -> restockSelected());
        addMedBtn.addActionListener(e -> openAddMedicationDialog());
        invActions.add(restockBtn);
        invActions.add(addMedBtn);

        invBar.add(searchRow, BorderLayout.WEST);
        invBar.add(invActions, BorderLayout.EAST);

        Theme.styleTable(medTable);
        medTable.getColumnModel().getColumn(7).setCellRenderer(Theme.statusBadgeRenderer());
        invPanel.add(invBar, BorderLayout.NORTH);
        invPanel.add(new JScrollPane(medTable), BorderLayout.CENTER);

        tabs.addTab("Prescriptions Queue", rxPanel);
        tabs.addTab("Medication Inventory", invPanel);
        add(tabs, BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        rxModel.setRowCount(0);
        for (Prescription rx : ctx.getPharmacyService().findAllPrescriptions()) {
            String pName = ctx.getPatientService().findById(rx.getPatientId())
                    .map(Patient::getFullName).orElse(rx.getPatientId());
            String summary = rx.getItems().stream()
                    .map(i -> i.getMedicationName() + " (" + i.getDispensedQuantity() + "/" + i.getPrescribedQuantity() + ")")
                    .reduce((a, b) -> a + ", " + b).orElse("-");
            rxModel.addRow(new Object[]{
                    rx.getId(), DateTimeUtil.formatDateTime(rx.getIssuedAt()), pName,
                    summary, rx.getStatus().getDisplayName(),
                    rx.getPharmacistNotes() == null ? "" : rx.getPharmacistNotes()
            });
        }
        refreshMedications();
    }

    private void refreshMedications() {
        medModel.setRowCount(0);
        for (Medication m : ctx.getPharmacyService().searchMedications(searchMedField.getText())) {
            medModel.addRow(new Object[]{
                    m.getId(), m.getName(), m.getGenericName(), m.getCategory(),
                    String.format("%.2f", m.getUnitPrice()),
                    m.getStockQuantity() + " " + m.getUnit(),
                    m.getReorderThreshold(), m.getStockStatusLabel()
            });
        }
    }

    private void openDispenseDialog() {
        int row = rxTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a prescription first.");
            return;
        }
        String rxId = (String) rxModel.getValueAt(row, 0);
        Theme.runSafely(this, () -> {
            Prescription rx = ctx.getPharmacyService().getPrescriptionByIdOrThrow(rxId);
            JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
            Map<String, JSpinner> spinners = new LinkedHashMap<>();

            for (PrescriptionItem item : rx.getItems()) {
                Medication med = ctx.getPharmacyService().getMedicationByIdOrThrow(item.getMedicationId());
                int remaining = item.getRemainingQuantity();
                int defaultQty = Math.min(remaining, Math.max(0, med.getStockQuantity()));
                JSpinner spinner = new JSpinner(new SpinnerNumberModel(defaultQty, 0, Math.max(remaining, 100), 1));
                form.add(new JLabel(item.getMedicationName()
                        + " (Rem: " + remaining + ", Stock: " + med.getStockQuantity() + "):"));
                form.add(spinner);
                spinners.put(item.getMedicationId(), spinner);
            }
            JTextField notesF = new JTextField(18);
            form.add(new JLabel("Pharmacist Notes:"));
            form.add(notesF);

            int res = JOptionPane.showConfirmDialog(this, form, "Dispense Prescription " + rxId,
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (res != JOptionPane.OK_OPTION) {
                return;
            }
            Map<String, Integer> qtyMap = new LinkedHashMap<>();
            for (Map.Entry<String, JSpinner> e : spinners.entrySet()) {
                qtyMap.put(e.getKey(), (Integer) e.getValue().getValue());
            }
            ctx.getPharmacyService().dispensePrescription(rxId, qtyMap, notesF.getText());
            // Auto-sync dispensed medication charges to invoice if one exists
            ctx.getBillingService().findByAppointmentId(rx.getAppointmentId())
                    .ifPresent(inv -> ctx.getBillingService().syncDispensedMedications(inv.getId()));
            refreshData();
        });
    }

    private void rejectSelectedPrescription() {
        int row = rxTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a prescription first.");
            return;
        }
        String rxId = (String) rxModel.getValueAt(row, 0);
        String reason = JOptionPane.showInputDialog(this, "Reason for rejecting " + rxId + ":");
        if (reason == null) {
            return;
        }
        Theme.runSafely(this, () -> {
            ctx.getPharmacyService().rejectPrescription(rxId, reason);
            refreshData();
        });
    }

    private void restockSelected() {
        int row = medTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a medication to restock.");
            return;
        }
        String medId = (String) medModel.getValueAt(row, 0);
        String medName = (String) medModel.getValueAt(row, 1);
        String qtyStr = JOptionPane.showInputDialog(this, "Quantity to add to " + medName + ":", "20");
        if (qtyStr == null) {
            return;
        }
        Theme.runSafely(this, () -> {
            int qty = Integer.parseInt(qtyStr.trim());
            ctx.getPharmacyService().restockMedication(medId, qty);
            refreshMedications();
        });
    }

    private void openAddMedicationDialog() {
        JTextField nameF = new JTextField(18);
        JTextField genF = new JTextField(18);
        JTextField catF = new JTextField("General", 18);
        JTextField priceF = new JTextField("75.0", 10);
        JTextField stockF = new JTextField("50", 10);
        JTextField reorderF = new JTextField("15", 10);
        JTextField unitF = new JTextField("Box", 10);

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Brand Name *:")); form.add(nameF);
        form.add(new JLabel("Generic Name:")); form.add(genF);
        form.add(new JLabel("Category *:")); form.add(catF);
        form.add(new JLabel("Unit Price (EGP) *:")); form.add(priceF);
        form.add(new JLabel("Initial Stock *:")); form.add(stockF);
        form.add(new JLabel("Reorder Threshold *:")); form.add(reorderF);
        form.add(new JLabel("Unit *:")); form.add(unitF);

        if (JOptionPane.showConfirmDialog(this, form, "Add New Medication",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            Theme.runSafely(this, () -> {
                ctx.getPharmacyService().addMedication(
                        nameF.getText(), genF.getText(), catF.getText(),
                        Double.parseDouble(priceF.getText().trim()),
                        Integer.parseInt(stockF.getText().trim()),
                        Integer.parseInt(reorderF.getText().trim()),
                        unitF.getText());
                refreshMedications();
            });
        }
    }
}
