package com.hospital.gui;

import com.hospital.core.ApplicationContext;
import com.hospital.core.HospitalEventListener;
import com.hospital.doctor.Doctor;
import com.hospital.patient.Patient;
import com.hospital.queue.QueueStatus;
import com.hospital.queue.QueueToken;
import com.hospital.util.DateTimeUtil;
import com.hospital.util.HospitalEvent;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

/**
 * Live Patient Queue screen (Member 2):
 * Real-time metrics cards, priority-sorted token table, "Call Next Patient",
 * start consultation, and non-responding patient recall / no-show actions.
 * Auto-refreshes via Observer pattern ({@link HospitalEventListener}).
 */
public class LiveQueuePanel extends RefreshablePanel implements HospitalEventListener {
    private final ApplicationContext ctx;

    private final JLabel waitingVal = new JLabel("0");
    private final JLabel calledVal = new JLabel("0");
    private final JLabel inConsultVal = new JLabel("0");
    private final JComboBox<Object> doctorFilter = new JComboBox<>();

    private final DefaultTableModel tableModel = new DefaultTableModel(
            new String[]{"Token ID", "Token #", "Priority", "Patient", "Doctor", "Check-In", "Calls", "Status"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable table = new JTable(tableModel);

    public LiveQueuePanel(ApplicationContext ctx) {
        this.ctx = ctx;
        setLayout(new BorderLayout(12, 12));
        setBorder(new EmptyBorder(16, 18, 16, 18));
        buildUi();
        ctx.getEventBus().subscribe(this);
    }

    private void buildUi() {
        JPanel metricsRow = new JPanel(new GridLayout(1, 3, 12, 0));
        metricsRow.add(Theme.createKpiCard("WAITING", waitingVal, "Patients in waiting room", Theme.ACCENT_BLUE));
        metricsRow.add(Theme.createKpiCard("CALLED", calledVal, "Currently called to room", Theme.WARNING));
        metricsRow.add(Theme.createKpiCard("IN CONSULTATION", inConsultVal, "Active with physician", Theme.SUCCESS));

        JPanel controls = new JPanel(new BorderLayout(8, 0));
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.add(new JLabel("Filter Doctor:"));
        left.add(doctorFilter);
        doctorFilter.addActionListener(e -> refreshTableOnly());

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        JButton callNextBtn = Theme.primaryButton("Call Next Patient");
        JButton startBtn = Theme.secondaryButton("Start Consultation");
        JButton recallBtn = Theme.secondaryButton("Recall Non-Responding");
        JButton noShowBtn = Theme.dangerButton("Mark No-Show");

        callNextBtn.addActionListener(e -> callNext());
        startBtn.addActionListener(e -> startSelected());
        recallBtn.addActionListener(e -> handleNonResponding(false));
        noShowBtn.addActionListener(e -> handleNonResponding(true));

        right.add(callNextBtn);
        right.add(startBtn);
        right.add(recallBtn);
        right.add(noShowBtn);

        controls.add(left, BorderLayout.WEST);
        controls.add(right, BorderLayout.EAST);

        JPanel north = new JPanel(new BorderLayout(0, 12));
        north.add(metricsRow, BorderLayout.NORTH);
        north.add(controls, BorderLayout.SOUTH);

        Theme.styleTable(table);
        table.getColumnModel().getColumn(2).setCellRenderer(Theme.statusBadgeRenderer());
        table.getColumnModel().getColumn(7).setCellRenderer(Theme.statusBadgeRenderer());

        add(north, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        Object prev = doctorFilter.getSelectedItem();
        doctorFilter.removeAllItems();
        doctorFilter.addItem("All Doctors");
        for (Doctor d : ctx.getDoctorService().findActiveDoctors()) {
            doctorFilter.addItem(d);
        }
        if (prev != null) {
            doctorFilter.setSelectedItem(prev);
        }
        refreshTableOnly();
    }

    private void refreshTableOnly() {
        waitingVal.setText(String.valueOf(ctx.getQueueService().countByStatus(QueueStatus.WAITING)));
        calledVal.setText(String.valueOf(ctx.getQueueService().countByStatus(QueueStatus.CALLED)));
        inConsultVal.setText(String.valueOf(ctx.getQueueService().countByStatus(QueueStatus.IN_CONSULTATION)));

        String docId = doctorFilter.getSelectedItem() instanceof Doctor d ? d.getId() : null;
        List<QueueToken> tokens = ctx.getQueueService().getOrderedActiveQueue(docId);

        tableModel.setRowCount(0);
        for (QueueToken t : tokens) {
            String pName = ctx.getPatientService().findById(t.getPatientId())
                    .map(Patient::getFullName).orElse(t.getPatientId());
            String dName = ctx.getDoctorService().findDoctorById(t.getDoctorId())
                    .map(Doctor::getFullName).orElse(t.getDoctorId());
            tableModel.addRow(new Object[]{
                    t.getId(), t.getTokenNumber(), t.getPriority().getDisplayName(),
                    pName, dName, DateTimeUtil.formatDateTime(t.getCheckInTime()),
                    t.getCallAttempts(), t.getStatus().getDisplayName()
            });
        }
    }

    private void callNext() {
        String docId = doctorFilter.getSelectedItem() instanceof Doctor d ? d.getId() : null;
        Theme.runSafely(this, () -> {
            QueueToken called = ctx.getQueueService().callNextPatient(docId);
            JOptionPane.showMessageDialog(this, "Now Calling Token: " + called.getTokenNumber());
            refreshTableOnly();
        });
    }

    private void startSelected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a queue token first.");
            return;
        }
        String tokenId = (String) tableModel.getValueAt(row, 0);
        Theme.runSafely(this, () -> {
            ctx.getQueueService().startConsultation(tokenId);
            refreshTableOnly();
        });
    }

    private void handleNonResponding(boolean markNoShow) {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a CALLED queue token first.");
            return;
        }
        String tokenId = (String) tableModel.getValueAt(row, 0);
        Theme.runSafely(this, () -> {
            QueueToken updated = ctx.getQueueService().handleNonRespondingPatient(tokenId, markNoShow);
            JOptionPane.showMessageDialog(this, "Token " + updated.getTokenNumber()
                    + " status: " + updated.getStatus().getDisplayName()
                    + " (Call attempts: " + updated.getCallAttempts() + ")");
            refreshTableOnly();
        });
    }

    @Override
    public void onEvent(HospitalEvent event) {
        if (event.getType() == HospitalEvent.Type.QUEUE_UPDATED
                || event.getType() == HospitalEvent.Type.APPOINTMENT_UPDATED
                || event.getType() == HospitalEvent.Type.CONSULTATION_COMPLETED) {
            SwingUtilities.invokeLater(this::refreshTableOnly);
        }
    }
}
