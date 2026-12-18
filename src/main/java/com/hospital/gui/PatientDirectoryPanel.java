package com.hospital.gui;

import com.hospital.auth.Permission;
import com.hospital.consultation.ConsultationRecord;
import com.hospital.core.ApplicationContext;
import com.hospital.patient.Patient;
import com.hospital.util.DateTimeUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.util.List;

/**
 * Patient Directory screen (Member 1):
 * Multi-criteria search, blood type filtering, Add/Edit dialogs, and Patient Medical History viewer.
 */
public class PatientDirectoryPanel extends RefreshablePanel {
    private final ApplicationContext ctx;
    private final JTextField searchField = new JTextField(24);
    private final JComboBox<String> bloodFilter = new JComboBox<>(
            new String[]{"All", "A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-", "Unknown"});
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new String[]{"ID", "Full Name", "National ID", "Age", "Gender", "Phone", "Blood", "Allergies"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable table = new JTable(tableModel);

    public PatientDirectoryPanel(ApplicationContext ctx) {
        this.ctx = ctx;
        setLayout(new BorderLayout(12, 12));
        setBorder(new EmptyBorder(16, 18, 16, 18));
        buildUi();
    }

    private void buildUi() {
        JPanel topBar = new JPanel(new BorderLayout(10, 0));

        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        searchField.putClientProperty("JTextField.placeholderText", "Search by ID, Name, National ID, or Phone...");
        JButton searchBtn = Theme.secondaryButton("Search");
        searchBtn.addActionListener(e -> refreshData());
        searchField.addActionListener(e -> refreshData());
        bloodFilter.addActionListener(e -> refreshData());

        searchPanel.add(searchField);
        searchPanel.add(new JLabel("Blood Type:"));
        searchPanel.add(bloodFilter);
        searchPanel.add(searchBtn);

        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton historyBtn = Theme.secondaryButton("Medical History");
        JButton editBtn = Theme.secondaryButton("Edit Patient");
        JButton addBtn = Theme.primaryButton("+ Register Patient");

        boolean canManage = ctx.getSession().getCurrentUser()
                .map(u -> u.hasPermission(Permission.MANAGE_PATIENTS)).orElse(false);
        addBtn.setEnabled(canManage);
        editBtn.setEnabled(canManage);

        historyBtn.addActionListener(e -> showSelectedMedicalHistory());
        editBtn.addActionListener(e -> openEditDialog());
        addBtn.addActionListener(e -> openPatientDialog(null));

        actionPanel.add(historyBtn);
        actionPanel.add(editBtn);
        actionPanel.add(addBtn);

        topBar.add(searchPanel, BorderLayout.WEST);
        topBar.add(actionPanel, BorderLayout.EAST);

        Theme.styleTable(table);
        add(topBar, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        Theme.runSafely(this, () -> {
            List<Patient> patients = ctx.getPatientService().search(
                    searchField.getText(), (String) bloodFilter.getSelectedItem());
            tableModel.setRowCount(0);
            for (Patient p : patients) {
                tableModel.addRow(new Object[]{
                        p.getId(), p.getFullName(), p.getNationalId(), p.getAge(),
                        p.getGender(), p.getPhone(), p.getBloodType(), p.getAllergies()
                });
            }
        });
    }

    private void openEditDialog() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Please select a patient first.");
            return;
        }
        String id = (String) tableModel.getValueAt(row, 0);
        Theme.runSafely(this, () -> {
            Patient p = ctx.getPatientService().getByIdOrThrow(id);
            openPatientDialog(p);
        });
    }

    private void openPatientDialog(Patient existing) {
        JTextField nameF = new JTextField(existing != null ? existing.getFullName() : "", 20);
        JTextField natIdF = new JTextField(existing != null ? existing.getNationalId() : "", 20);
        JTextField dobF = new JTextField(existing != null && existing.getDateOfBirth() != null
                ? existing.getDateOfBirth().toString() : "1995-01-01", 20);
        JComboBox<String> genderC = new JComboBox<>(new String[]{"Male", "Female"});
        if (existing != null && existing.getGender() != null) {
            genderC.setSelectedItem(existing.getGender());
        }
        JTextField phoneF = new JTextField(existing != null ? existing.getPhone() : "", 20);
        JTextField emailF = new JTextField(existing != null ? existing.getEmail() : "", 20);
        JTextField addrF = new JTextField(existing != null ? existing.getAddress() : "", 20);
        JComboBox<String> bloodC = new JComboBox<>(new String[]{"O+", "O-", "A+", "A-", "B+", "B-", "AB+", "AB-", "Unknown"});
        if (existing != null && existing.getBloodType() != null) {
            bloodC.setSelectedItem(existing.getBloodType());
        }
        JTextField allergiesF = new JTextField(existing != null ? existing.getAllergies() : "None", 20);
        JTextField emergencyF = new JTextField(existing != null ? existing.getEmergencyContact() : "", 20);

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Full Name *:")); form.add(nameF);
        form.add(new JLabel("National ID (10-16 digits) *:")); form.add(natIdF);
        form.add(new JLabel("Date of Birth (YYYY-MM-DD) *:")); form.add(dobF);
        form.add(new JLabel("Gender *:")); form.add(genderC);
        form.add(new JLabel("Phone *:")); form.add(phoneF);
        form.add(new JLabel("Email:")); form.add(emailF);
        form.add(new JLabel("Address:")); form.add(addrF);
        form.add(new JLabel("Blood Type:")); form.add(bloodC);
        form.add(new JLabel("Allergies:")); form.add(allergiesF);
        form.add(new JLabel("Emergency Contact:")); form.add(emergencyF);

        int res = JOptionPane.showConfirmDialog(this, form,
                existing == null ? "Register New Patient" : "Edit Patient — " + existing.getId(),
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res != JOptionPane.OK_OPTION) {
            return;
        }
        Theme.runSafely(this, () -> {
            LocalDate dob;
            try {
                dob = LocalDate.parse(dobF.getText().trim());
            } catch (Exception ex) {
                throw new com.hospital.exception.ValidationException("Date of Birth must use YYYY-MM-DD format.");
            }
            if (existing == null) {
                ctx.getPatientService().registerPatient(
                        nameF.getText(), natIdF.getText(), dob, (String) genderC.getSelectedItem(),
                        phoneF.getText(), emailF.getText(), addrF.getText(),
                        (String) bloodC.getSelectedItem(), allergiesF.getText(), emergencyF.getText());
            } else {
                ctx.getPatientService().updatePatient(
                        existing.getId(), nameF.getText(), natIdF.getText(), dob, (String) genderC.getSelectedItem(),
                        phoneF.getText(), emailF.getText(), addrF.getText(),
                        (String) bloodC.getSelectedItem(), allergiesF.getText(), emergencyF.getText());
            }
            refreshData();
        });
    }

    private void showSelectedMedicalHistory() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Please select a patient first.");
            return;
        }
        String patientId = (String) tableModel.getValueAt(row, 0);
        String patientName = (String) tableModel.getValueAt(row, 1);
        List<ConsultationRecord> history = ctx.getConsultationService().findByPatientId(patientId);

        StringBuilder sb = new StringBuilder();
        sb.append("Medical History for ").append(patientName).append(" (").append(patientId).append(")\n");
        sb.append("==========================================================\n\n");
        if (history.isEmpty()) {
            sb.append("No recorded consultations yet.");
        } else {
            for (ConsultationRecord r : history) {
                sb.append("Date: ").append(DateTimeUtil.formatDateTime(r.getRecordedAt()))
                        .append("  |  Consultation: ").append(r.getId()).append("\n");
                if (r.getVitalSigns() != null) {
                    sb.append("Vitals: ").append(r.getVitalSigns()).append("\n");
                }
                sb.append("Symptoms: ").append(r.getSymptoms()).append("\n");
                sb.append("Diagnosis: ").append(r.getDiagnosis()).append("\n");
                sb.append("Notes: ").append(r.getClinicalNotes()).append("\n");
                if (r.getPrescriptionId() != null) {
                    sb.append("Prescription: ").append(r.getPrescriptionId()).append("\n");
                }
                sb.append("----------------------------------------------------------\n");
            }
        }
        JTextArea area = new JTextArea(sb.toString(), 18, 56);
        area.setEditable(false);
        area.setFont(new Font("Monospaced", Font.PLAIN, 12));
        JOptionPane.showMessageDialog(this, new JScrollPane(area),
                "Patient Medical History", JOptionPane.INFORMATION_MESSAGE);
    }
}
