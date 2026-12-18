package com.hospital.gui;

import com.hospital.appointment.Appointment;
import com.hospital.appointment.AppointmentStatus;
import com.hospital.consultation.ConsultationFacade;
import com.hospital.consultation.ConsultationRecord;
import com.hospital.consultation.LabTestRequest;
import com.hospital.consultation.VitalSigns;
import com.hospital.core.ApplicationContext;
import com.hospital.patient.Patient;
import com.hospital.pharmacy.Medication;
import com.hospital.pharmacy.PrescriptionItem;
import com.hospital.util.DateTimeUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Medical Consultation Workspace (Member 3):
 * Patient summary, allergy warning banner, previous medical history,
 * tabbed Vitals / Diagnosis & Notes / Lab Tests / Prescription builder,
 * and unified "Complete Visit" button powered by {@link ConsultationFacade}.
 */
public class ConsultationWorkspacePanel extends RefreshablePanel {
    private final ApplicationContext ctx;

    private final JComboBox<AppointmentItem> activeApptCombo = new JComboBox<>();
    private final JLabel patientSummaryLabel = new JLabel("Select an active appointment to begin consultation.");
    private final JLabel allergyBanner = new JLabel(" ");
    private final JTextArea historyArea = new JTextArea(6, 30);

    // Vitals fields
    private final JTextField bpField = new JTextField("120/80");
    private final JTextField hrField = new JTextField("75");
    private final JTextField tempField = new JTextField("36.8");
    private final JTextField respField = new JTextField("16");
    private final JTextField spo2Field = new JTextField("98");
    private final JTextField weightField = new JTextField("72.0");

    // Clinical fields
    private final JTextArea symptomsArea = new JTextArea(3, 30);
    private final JTextField diagnosisField = new JTextField();
    private final JTextArea notesArea = new JTextArea(4, 30);
    private final JTextField followUpField = new JTextField();

    // Lab tests
    private final List<LabTestRequest> pendingLabTests = new ArrayList<>();
    private final DefaultTableModel labTableModel = new DefaultTableModel(
            new String[]{"Test Name", "Fee (EGP)", "Instructions"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };

    // Prescription items
    private final List<PrescriptionItem> pendingRxItems = new ArrayList<>();
    private final DefaultTableModel rxTableModel = new DefaultTableModel(
            new String[]{"Medication", "Dosage", "Frequency", "Days", "Qty", "Unit Price"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };

    public ConsultationWorkspacePanel(ApplicationContext ctx) {
        this.ctx = ctx;
        setLayout(new BorderLayout(12, 12));
        setBorder(new EmptyBorder(16, 18, 16, 18));
        buildUi();
    }

    private void buildUi() {
        // Top selector + patient summary card
        JPanel top = new JPanel(new BorderLayout(8, 8));
        JPanel selectorRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        selectorRow.add(new JLabel("Active Consultation Appointment:"));
        activeApptCombo.setPreferredSize(new Dimension(440, 32));
        activeApptCombo.addActionListener(e -> loadSelectedPatientInfo());
        selectorRow.add(activeApptCombo);

        JButton completeBtn = Theme.primaryButton("Complete Visit & Generate Invoice");
        completeBtn.addActionListener(e -> completeVisit());
        selectorRow.add(completeBtn);

        JPanel summaryBox = new JPanel(new GridLayout(2, 1, 4, 4));
        summaryBox.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER_LIGHT),
                new EmptyBorder(10, 12, 10, 12)
        ));
        patientSummaryLabel.setFont(Theme.SUBTITLE_FONT);
        allergyBanner.setFont(new Font("SansSerif", Font.BOLD, 12));
        allergyBanner.setForeground(Theme.DANGER);
        summaryBox.add(patientSummaryLabel);
        summaryBox.add(allergyBanner);

        top.add(selectorRow, BorderLayout.NORTH);
        top.add(summaryBox, BorderLayout.SOUTH);

        // Left: Previous visits history
        JPanel historyPanel = new JPanel(new BorderLayout(6, 6));
        historyPanel.setBorder(BorderFactory.createTitledBorder("Previous Medical Visits"));
        historyArea.setEditable(false);
        historyArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        historyPanel.add(new JScrollPane(historyArea), BorderLayout.CENTER);

        // Right: Tabbed consultation form
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("1. Vital Signs", buildVitalsTab());
        tabs.addTab("2. Symptoms & Diagnosis", buildDiagnosisTab());
        tabs.addTab("3. Lab Tests", buildLabTestsTab());
        tabs.addTab("4. Prescription", buildPrescriptionTab());

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, historyPanel, tabs);
        split.setResizeWeight(0.32);
        split.setBorder(null);

        add(top, BorderLayout.NORTH);
        add(split, BorderLayout.CENTER);
    }

    private JPanel buildVitalsTab() {
        JPanel p = new JPanel(new GridLayout(0, 2, 10, 10));
        p.setBorder(new EmptyBorder(16, 16, 16, 16));
        p.add(new JLabel("Blood Pressure (mmHg):")); p.add(bpField);
        p.add(new JLabel("Heart Rate (bpm):")); p.add(hrField);
        p.add(new JLabel("Temperature (°C):")); p.add(tempField);
        p.add(new JLabel("Respiratory Rate (/min):")); p.add(respField);
        p.add(new JLabel("SpO2 Oxygen Saturation (%):")); p.add(spo2Field);
        p.add(new JLabel("Weight (kg):")); p.add(weightField);

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.add(p, BorderLayout.NORTH);
        return wrapper;
    }

    private JPanel buildDiagnosisTab() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBorder(new EmptyBorder(14, 16, 14, 16));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(6, 6, 6, 6);
        g.fill = GridBagConstraints.HORIZONTAL;
        g.anchor = GridBagConstraints.NORTHWEST;

        g.gridx = 0; g.gridy = 0; g.weightx = 0.2;
        p.add(new JLabel("Symptoms:"), g);
        g.gridx = 1; g.weightx = 0.8;
        p.add(new JScrollPane(symptomsArea), g);

        g.gridx = 0; g.gridy = 1; g.weightx = 0.2;
        p.add(new JLabel("Diagnosis *:"), g);
        g.gridx = 1; g.weightx = 0.8;
        p.add(diagnosisField, g);

        g.gridx = 0; g.gridy = 2; g.weightx = 0.2;
        p.add(new JLabel("Clinical Notes:"), g);
        g.gridx = 1; g.weightx = 0.8;
        p.add(new JScrollPane(notesArea), g);

        g.gridx = 0; g.gridy = 3; g.weightx = 0.2;
        p.add(new JLabel("Follow-Up Date (YYYY-MM-DD):"), g);
        g.gridx = 1; g.weightx = 0.8;
        followUpField.putClientProperty("JTextField.placeholderText", "Optional, e.g. 2026-12-30");
        p.add(followUpField, g);

        return p;
    }

    private JPanel buildLabTestsTab() {
        JPanel p = new JPanel(new BorderLayout(8, 8));
        p.setBorder(new EmptyBorder(12, 12, 12, 12));

        JPanel bar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton addTestBtn = Theme.secondaryButton("+ Add Lab Test");
        JButton clearBtn = Theme.secondaryButton("Clear");
        addTestBtn.addActionListener(e -> addLabTestDialog());
        clearBtn.addActionListener(e -> {
            pendingLabTests.clear();
            labTableModel.setRowCount(0);
        });
        bar.add(clearBtn);
        bar.add(addTestBtn);

        JTable table = new JTable(labTableModel);
        Theme.styleTable(table);

        p.add(bar, BorderLayout.NORTH);
        p.add(new JScrollPane(table), BorderLayout.CENTER);
        return p;
    }

    private JPanel buildPrescriptionTab() {
        JPanel p = new JPanel(new BorderLayout(8, 8));
        p.setBorder(new EmptyBorder(12, 12, 12, 12));

        JPanel bar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton addRxBtn = Theme.secondaryButton("+ Add Medication");
        JButton clearBtn = Theme.secondaryButton("Clear");
        addRxBtn.addActionListener(e -> addPrescriptionItemDialog());
        clearBtn.addActionListener(e -> {
            pendingRxItems.clear();
            rxTableModel.setRowCount(0);
        });
        bar.add(clearBtn);
        bar.add(addRxBtn);

        JTable table = new JTable(rxTableModel);
        Theme.styleTable(table);

        p.add(bar, BorderLayout.NORTH);
        p.add(new JScrollPane(table), BorderLayout.CENTER);
        return p;
    }

    private void addLabTestDialog() {
        JTextField nameF = new JTextField(18);
        JTextField feeF = new JTextField("200", 10);
        JTextField instrF = new JTextField("Standard protocol", 18);
        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Test Name *:")); form.add(nameF);
        form.add(new JLabel("Fee (EGP) *:")); form.add(feeF);
        form.add(new JLabel("Instructions:")); form.add(instrF);

        if (JOptionPane.showConfirmDialog(this, form, "Request Lab Test",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            Theme.runSafely(this, () -> {
                double fee = Double.parseDouble(feeF.getText().trim());
                LabTestRequest req = new LabTestRequest(nameF.getText().trim(), fee, instrF.getText().trim());
                pendingLabTests.add(req);
                labTableModel.addRow(new Object[]{req.getTestName(), String.format("%.2f", req.getFee()), req.getInstructions()});
            });
        }
    }

    private void addPrescriptionItemDialog() {
        List<Medication> meds = ctx.getPharmacyService().findAllMedications();
        if (meds.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No medications available in pharmacy catalog.");
            return;
        }
        JComboBox<Medication> medC = new JComboBox<>(meds.toArray(new Medication[0]));
        JTextField dosageF = new JTextField("1 tablet", 14);
        JTextField freqF = new JTextField("Twice daily", 14);
        JTextField daysF = new JTextField("7", 8);
        JTextField qtyF = new JTextField("1", 8);

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Medication *:")); form.add(medC);
        form.add(new JLabel("Dosage *:")); form.add(dosageF);
        form.add(new JLabel("Frequency *:")); form.add(freqF);
        form.add(new JLabel("Duration (days) *:")); form.add(daysF);
        form.add(new JLabel("Quantity *:")); form.add(qtyF);

        if (JOptionPane.showConfirmDialog(this, form, "Add Prescribed Medication",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            Theme.runSafely(this, () -> {
                Medication med = (Medication) medC.getSelectedItem();
                int days = Integer.parseInt(daysF.getText().trim());
                int qty = Integer.parseInt(qtyF.getText().trim());
                PrescriptionItem item = new PrescriptionItem(
                        med.getId(), med.getName(), dosageF.getText().trim(),
                        freqF.getText().trim(), days, qty, med.getUnitPrice());
                pendingRxItems.add(item);
                rxTableModel.addRow(new Object[]{
                        item.getMedicationName(), item.getDosage(), item.getFrequency(),
                        item.getDurationDays(), item.getPrescribedQuantity(), String.format("%.2f", item.getUnitPrice())
                });
            });
        }
    }

    private void completeVisit() {
        AppointmentItem selected = (AppointmentItem) activeApptCombo.getSelectedItem();
        if (selected == null) {
            JOptionPane.showMessageDialog(this, "No checked-in or in-progress appointment selected.");
            return;
        }
        Theme.runSafely(this, () -> {
            VitalSigns vitals = new VitalSigns(
                    bpField.getText().trim(),
                    Integer.parseInt(hrField.getText().trim()),
                    Double.parseDouble(tempField.getText().trim()),
                    Integer.parseInt(respField.getText().trim()),
                    Integer.parseInt(spo2Field.getText().trim()),
                    Double.parseDouble(weightField.getText().trim())
            );
            LocalDate followUp = followUpField.getText().trim().isEmpty()
                    ? null : LocalDate.parse(followUpField.getText().trim());

            ConsultationFacade.ConsultationResult result = ctx.getConsultationFacade().completeConsultation(
                    selected.appointment.getId(),
                    vitals,
                    symptomsArea.getText(),
                    diagnosisField.getText(),
                    notesArea.getText(),
                    new ArrayList<>(pendingLabTests),
                    new ArrayList<>(pendingRxItems),
                    followUp
            );

            String rxInfo = result.getPrescription() != null
                    ? "\nPrescription Issued: " + result.getPrescription().getId()
                    : "\nNo prescription issued.";
            JOptionPane.showMessageDialog(this,
                    "Visit Completed Successfully!\n"
                            + "Consultation Record: " + result.getRecord().getId()
                            + rxInfo
                            + "\nInvoice Generated: " + result.getInvoiceId(),
                    "Consultation Complete", JOptionPane.INFORMATION_MESSAGE);

            clearForm();
            refreshData();
        });
    }

    private void clearForm() {
        symptomsArea.setText("");
        diagnosisField.setText("");
        notesArea.setText("");
        followUpField.setText("");
        pendingLabTests.clear();
        labTableModel.setRowCount(0);
        pendingRxItems.clear();
        rxTableModel.setRowCount(0);
    }

    @Override
    public void refreshData() {
        activeApptCombo.removeAllItems();
        List<Appointment> candidates = ctx.getAppointmentService().findAll().stream()
                .filter(a -> a.getStatus() == AppointmentStatus.IN_PROGRESS
                        || a.getStatus() == AppointmentStatus.CHECKED_IN)
                .toList();
        for (Appointment a : candidates) {
            String pName = ctx.getPatientService().findById(a.getPatientId())
                    .map(Patient::getFullName).orElse(a.getPatientId());
            activeApptCombo.addItem(new AppointmentItem(a,
                    a.getId() + " | " + pName + " (" + a.getStatus().getDisplayName() + ") - " + a.getReason()));
        }
        loadSelectedPatientInfo();
    }

    private void loadSelectedPatientInfo() {
        AppointmentItem item = (AppointmentItem) activeApptCombo.getSelectedItem();
        if (item == null) {
            patientSummaryLabel.setText("No checked-in or in-progress appointments awaiting consultation.");
            allergyBanner.setText("Check in a patient from Appointments or Live Queue first.");
            historyArea.setText("");
            return;
        }
        Patient p = ctx.getPatientService().findById(item.appointment.getPatientId()).orElse(null);
        if (p != null) {
            patientSummaryLabel.setText(String.format("%s (%s)  |  Age: %d  |  %s  |  Blood: %s",
                    p.getFullName(), p.getId(), p.getAge(), p.getGender(), p.getBloodType()));
            allergyBanner.setText("ALLERGIES: " + p.getAllergies());

            List<ConsultationRecord> prev = ctx.getConsultationService().findByPatientId(p.getId());
            StringBuilder sb = new StringBuilder();
            if (prev.isEmpty()) {
                sb.append("No previous consultation records on file.");
            } else {
                for (ConsultationRecord r : prev) {
                    sb.append(DateTimeUtil.formatDateTime(r.getRecordedAt())).append("\n")
                            .append("Diagnosis: ").append(r.getDiagnosis()).append("\n")
                            .append("Notes: ").append(r.getClinicalNotes()).append("\n")
                            .append("------------------------------\n");
                }
            }
            historyArea.setText(sb.toString());
        }
    }

    private record AppointmentItem(Appointment appointment, String label) {
        @Override
        public String toString() {
            return label;
        }
    }
}
