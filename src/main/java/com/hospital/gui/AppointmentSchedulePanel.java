package com.hospital.gui;

import com.hospital.appointment.Appointment;
import com.hospital.auth.Permission;
import com.hospital.core.ApplicationContext;
import com.hospital.doctor.Doctor;
import com.hospital.patient.Patient;
import com.hospital.queue.QueuePriority;
import com.hospital.util.DateTimeUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Appointment Scheduling screen (Member 2):
 * Day / Week / All views, doctor filtering, booking with available slot discovery,
 * rescheduling, cancellation, check-in to live queue, and no-show handling.
 */
public class AppointmentSchedulePanel extends RefreshablePanel {
    private final ApplicationContext ctx;
    private final JComboBox<String> rangeFilter = new JComboBox<>(new String[]{"Today", "Next 7 Days", "All Appointments"});
    private final JComboBox<Object> doctorFilter = new JComboBox<>();

    private final DefaultTableModel tableModel = new DefaultTableModel(
            new String[]{"ID", "Date", "Time Slot", "Patient", "Doctor", "Reason", "Status"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable table = new JTable(tableModel);

    public AppointmentSchedulePanel(ApplicationContext ctx) {
        this.ctx = ctx;
        setLayout(new BorderLayout(12, 12));
        setBorder(new EmptyBorder(16, 18, 16, 18));
        buildUi();
    }

    private void buildUi() {
        JPanel topBar = new JPanel(new BorderLayout(10, 0));

        JPanel filterPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filterPanel.add(new JLabel("View:"));
        filterPanel.add(rangeFilter);
        filterPanel.add(new JLabel("Doctor:"));
        filterPanel.add(doctorFilter);
        rangeFilter.addActionListener(e -> refreshTableOnly());
        doctorFilter.addActionListener(e -> refreshTableOnly());

        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        boolean canManage = ctx.getSession().getCurrentUser()
                .map(u -> u.hasPermission(Permission.MANAGE_APPOINTMENTS)).orElse(false);

        JButton bookBtn = Theme.primaryButton("+ Book Appointment");
        JButton checkInBtn = Theme.secondaryButton("Check-In to Queue");
        JButton rescheduleBtn = Theme.secondaryButton("Reschedule");
        JButton cancelBtn = Theme.dangerButton("Cancel");

        bookBtn.setEnabled(canManage);
        checkInBtn.setEnabled(canManage);
        rescheduleBtn.setEnabled(canManage);
        cancelBtn.setEnabled(canManage);

        bookBtn.addActionListener(e -> openBookDialog());
        checkInBtn.addActionListener(e -> checkInSelected());
        rescheduleBtn.addActionListener(e -> rescheduleSelected());
        cancelBtn.addActionListener(e -> cancelSelected());

        actionPanel.add(checkInBtn);
        actionPanel.add(rescheduleBtn);
        actionPanel.add(cancelBtn);
        actionPanel.add(bookBtn);

        topBar.add(filterPanel, BorderLayout.WEST);
        topBar.add(actionPanel, BorderLayout.EAST);

        Theme.styleTable(table);
        table.getColumnModel().getColumn(6).setCellRenderer(Theme.statusBadgeRenderer());

        add(topBar, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        Object prevSelected = doctorFilter.getSelectedItem();
        doctorFilter.removeAllItems();
        doctorFilter.addItem("All Doctors");
        for (Doctor d : ctx.getDoctorService().findAllDoctors()) {
            doctorFilter.addItem(d);
        }
        if (prevSelected != null) {
            doctorFilter.setSelectedItem(prevSelected);
        }
        refreshTableOnly();
    }

    private void refreshTableOnly() {
        LocalDate today = LocalDate.now();
        int idx = rangeFilter.getSelectedIndex();
        List<Appointment> appts = switch (idx) {
            case 0 -> ctx.getAppointmentService().findByDate(today);
            case 1 -> ctx.getAppointmentService().findByDateRange(today, today.plusDays(7));
            default -> ctx.getAppointmentService().findAll();
        };

        Object selectedDoc = doctorFilter.getSelectedItem();
        if (selectedDoc instanceof Doctor doc) {
            appts = appts.stream()
                    .filter(a -> doc.getId().equals(a.getDoctorId()))
                    .collect(Collectors.toList());
        }

        tableModel.setRowCount(0);
        for (Appointment a : appts) {
            String pName = ctx.getPatientService().findById(a.getPatientId())
                    .map(Patient::getFullName).orElse(a.getPatientId());
            String dName = ctx.getDoctorService().findDoctorById(a.getDoctorId())
                    .map(Doctor::getFullName).orElse(a.getDoctorId());
            tableModel.addRow(new Object[]{
                    a.getId(),
                    DateTimeUtil.formatDate(a.getDate()),
                    DateTimeUtil.formatTime(a.getStartTime()) + " - " + DateTimeUtil.formatTime(a.getEndTime()),
                    pName, dName, a.getReason(), a.getStatus().getDisplayName()
            });
        }
    }

    private void openBookDialog() {
        List<Patient> patients = ctx.getPatientService().findAll();
        List<Doctor> doctors = ctx.getDoctorService().findActiveDoctors();
        if (patients.isEmpty() || doctors.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Need at least one registered patient and one active doctor.");
            return;
        }

        JComboBox<Patient> patientC = new JComboBox<>(patients.toArray(new Patient[0]));
        JComboBox<Doctor> doctorC = new JComboBox<>(doctors.toArray(new Doctor[0]));
        JTextField dateF = new JTextField(LocalDate.now().toString(), 14);
        JComboBox<LocalTime> slotC = new JComboBox<>();
        JTextField reasonF = new JTextField(22);

        Runnable reloadSlots = () -> {
            slotC.removeAllItems();
            Doctor doc = (Doctor) doctorC.getSelectedItem();
            try {
                LocalDate d = LocalDate.parse(dateF.getText().trim());
                if (doc != null) {
                    for (LocalTime t : ctx.getAppointmentService().getAvailableSlots(doc.getId(), d)) {
                        slotC.addItem(t);
                    }
                }
            } catch (Exception ignored) {
            }
        };
        doctorC.addActionListener(e -> reloadSlots.run());
        JButton loadSlotsBtn = Theme.secondaryButton("Load Slots");
        loadSlotsBtn.addActionListener(e -> reloadSlots.run());
        reloadSlots.run();

        JPanel dateRow = new JPanel(new BorderLayout(6, 0));
        dateRow.add(dateF, BorderLayout.CENTER);
        dateRow.add(loadSlotsBtn, BorderLayout.EAST);

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Patient *:")); form.add(patientC);
        form.add(new JLabel("Doctor *:")); form.add(doctorC);
        form.add(new JLabel("Date (YYYY-MM-DD) *:")); form.add(dateRow);
        form.add(new JLabel("Available Slot *:")); form.add(slotC);
        form.add(new JLabel("Visit Reason *:")); form.add(reasonF);

        int res = JOptionPane.showConfirmDialog(this, form, "Book New Appointment",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res != JOptionPane.OK_OPTION) {
            return;
        }
        Theme.runSafely(this, () -> {
            Patient p = (Patient) patientC.getSelectedItem();
            Doctor d = (Doctor) doctorC.getSelectedItem();
            LocalDate date = LocalDate.parse(dateF.getText().trim());
            LocalTime slot = (LocalTime) slotC.getSelectedItem();
            if (slot == null) {
                throw new com.hospital.exception.ValidationException("No available slot selected for this doctor and date.");
            }
            ctx.getAppointmentService().bookAppointment(p.getId(), d.getId(), date, slot, reasonF.getText());
            refreshTableOnly();
        });
    }

    private void checkInSelected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select an appointment to check in.");
            return;
        }
        String apptId = (String) tableModel.getValueAt(row, 0);
        QueuePriority priority = (QueuePriority) JOptionPane.showInputDialog(
                this, "Select queue triage priority for " + apptId + ":",
                "Patient Check-In", JOptionPane.QUESTION_MESSAGE, null,
                QueuePriority.values(), QueuePriority.NORMAL);
        if (priority == null) {
            return;
        }
        Theme.runSafely(this, () -> {
            var token = ctx.getQueueService().checkInPatient(apptId, priority);
            JOptionPane.showMessageDialog(this, "Checked in! Assigned Live Queue Token: " + token.getTokenNumber());
            refreshTableOnly();
        });
    }

    private void rescheduleSelected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select an appointment to reschedule.");
            return;
        }
        String apptId = (String) tableModel.getValueAt(row, 0);
        JTextField dateF = new JTextField(LocalDate.now().plusDays(1).toString(), 14);
        JTextField timeF = new JTextField("10:00", 10);
        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("New Date (YYYY-MM-DD):")); form.add(dateF);
        form.add(new JLabel("New Start Time (HH:MM):")); form.add(timeF);

        int res = JOptionPane.showConfirmDialog(this, form, "Reschedule " + apptId,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res != JOptionPane.OK_OPTION) {
            return;
        }
        Theme.runSafely(this, () -> {
            ctx.getAppointmentService().rescheduleAppointment(
                    apptId, LocalDate.parse(dateF.getText().trim()), LocalTime.parse(timeF.getText().trim()));
            refreshTableOnly();
        });
    }

    private void cancelSelected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select an appointment to cancel.");
            return;
        }
        String apptId = (String) tableModel.getValueAt(row, 0);
        String reason = JOptionPane.showInputDialog(this, "Cancellation reason for " + apptId + ":");
        if (reason == null) {
            return;
        }
        Theme.runSafely(this, () -> {
            ctx.getAppointmentService().cancelAppointment(apptId, reason);
            refreshTableOnly();
        });
    }
}
