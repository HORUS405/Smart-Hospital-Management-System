package com.hospital.gui;

import com.hospital.appointment.Appointment;
import com.hospital.core.ApplicationContext;
import com.hospital.core.HospitalEventListener;
import com.hospital.dashboard.DashboardMetrics;
import com.hospital.doctor.Doctor;
import com.hospital.patient.Patient;
import com.hospital.pharmacy.Medication;
import com.hospital.util.DateTimeUtil;
import com.hospital.util.HospitalEvent;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Overview Dashboard (Member 4):
 * Live KPI cards, weekly appointments bar chart, today's schedule, low-stock alerts,
 * and filterable/sortable recent activity feed updated automatically via Observer pattern.
 */
public class OverviewDashboardPanel extends RefreshablePanel implements HospitalEventListener {
    private final ApplicationContext ctx;

    private final JLabel patientsTodayVal = new JLabel("0");
    private final JLabel appointmentsVal = new JLabel("0");
    private final JLabel queueWaitingVal = new JLabel("0");
    private final JLabel revenueVal = new JLabel("0 EGP");
    private final JLabel lowStockVal = new JLabel("0");

    private final WeeklyBarChartPanel chartPanel = new WeeklyBarChartPanel();
    private final DefaultTableModel scheduleModel = new DefaultTableModel(
            new String[]{"Time", "Patient", "Doctor", "Reason", "Status"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final DefaultListModel<String> lowStockListModel = new DefaultListModel<>();
    private final DefaultTableModel activityModel = new DefaultTableModel(
            new String[]{"Time", "Category", "Event", "Actor"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };

    private final JComboBox<String> categoryFilter = new JComboBox<>(
            new String[]{"All", "Patients", "Doctors", "Appointments", "Queue", "Consultation", "Pharmacy", "Billing"});
    private final JComboBox<String> sortCombo = new JComboBox<>(new String[]{"Newest First", "Oldest First"});

    public OverviewDashboardPanel(ApplicationContext ctx) {
        this.ctx = ctx;
        setLayout(new BorderLayout(14, 14));
        setBorder(new EmptyBorder(16, 18, 16, 18));
        buildUi();
        ctx.getEventBus().subscribe(this);
    }

    private void buildUi() {
        // KPI row
        JPanel kpiRow = new JPanel(new GridLayout(1, 5, 12, 0));
        kpiRow.add(Theme.createKpiCard("PATIENTS TODAY", patientsTodayVal, "Unique patients scheduled", Theme.PRIMARY));
        kpiRow.add(Theme.createKpiCard("APPOINTMENTS TODAY", appointmentsVal, "Total visits today", Theme.ACCENT_BLUE));
        kpiRow.add(Theme.createKpiCard("WAITING QUEUE", queueWaitingVal, "Checked-in patients", Theme.WARNING));
        kpiRow.add(Theme.createKpiCard("COLLECTED REVENUE", revenueVal, "Confirmed payments", Theme.SUCCESS));
        kpiRow.add(Theme.createKpiCard("LOW STOCK ALERTS", lowStockVal, "Needs pharmacy restock", Theme.DANGER));

        // Middle row: Weekly chart + Low stock alerts
        JPanel middleLeft = new JPanel(new BorderLayout(8, 8));
        middleLeft.setBorder(BorderFactory.createTitledBorder("Weekly Appointments Overview (Last 7 Days)"));
        middleLeft.add(chartPanel, BorderLayout.CENTER);

        JPanel middleRight = new JPanel(new BorderLayout(8, 8));
        middleRight.setBorder(BorderFactory.createTitledBorder("Pharmacy Low-Stock Alerts"));
        JList<String> lowStockList = new JList<>(lowStockListModel);
        lowStockList.setFont(Theme.BODY_FONT);
        middleRight.add(new JScrollPane(lowStockList), BorderLayout.CENTER);

        JSplitPane middleSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, middleLeft, middleRight);
        middleSplit.setResizeWeight(0.68);
        middleSplit.setBorder(null);
        middleSplit.setPreferredSize(new Dimension(0, 230));

        // Bottom row: Today's Schedule + Recent Activity Feed
        JPanel schedulePanel = new JPanel(new BorderLayout(6, 6));
        schedulePanel.setBorder(BorderFactory.createTitledBorder("Today's Appointment Schedule"));
        JTable scheduleTable = new JTable(scheduleModel);
        Theme.styleTable(scheduleTable);
        scheduleTable.getColumnModel().getColumn(4).setCellRenderer(Theme.statusBadgeRenderer());
        schedulePanel.add(new JScrollPane(scheduleTable), BorderLayout.CENTER);

        JPanel activityPanel = new JPanel(new BorderLayout(6, 6));
        activityPanel.setBorder(BorderFactory.createTitledBorder("Live Hospital Activity Feed"));
        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        filterBar.add(new JLabel("Category:"));
        filterBar.add(categoryFilter);
        filterBar.add(new JLabel("Order:"));
        filterBar.add(sortCombo);
        categoryFilter.addActionListener(e -> refreshData());
        sortCombo.addActionListener(e -> refreshData());

        JTable activityTable = new JTable(activityModel);
        Theme.styleTable(activityTable);
        activityPanel.add(filterBar, BorderLayout.NORTH);
        activityPanel.add(new JScrollPane(activityTable), BorderLayout.CENTER);

        JSplitPane bottomSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, schedulePanel, activityPanel);
        bottomSplit.setResizeWeight(0.48);
        bottomSplit.setBorder(null);

        JSplitPane verticalSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT, middleSplit, bottomSplit);
        verticalSplit.setResizeWeight(0.42);
        verticalSplit.setBorder(null);

        add(kpiRow, BorderLayout.NORTH);
        add(verticalSplit, BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        String cat = (String) categoryFilter.getSelectedItem();
        boolean newestFirst = sortCombo.getSelectedIndex() == 0;
        DashboardMetrics m = ctx.getDashboardService().getLiveMetrics(cat, newestFirst);

        patientsTodayVal.setText(String.valueOf(m.getPatientsToday()));
        appointmentsVal.setText(String.valueOf(m.getAppointmentsToday()));
        queueWaitingVal.setText(m.getWaitingQueueCount() + " (" + m.getInConsultationCount() + " active)");
        revenueVal.setText(String.format("%.0f EGP", m.getTotalRevenue()));
        lowStockVal.setText(String.valueOf(m.getLowStockCount()));

        chartPanel.setData(m.getWeeklyAppointmentCounts());

        scheduleModel.setRowCount(0);
        for (Appointment a : m.getTodaysSchedule()) {
            String patient = ctx.getPatientService().findById(a.getPatientId())
                    .map(Patient::getFullName).orElse(a.getPatientId());
            String doctor = ctx.getDoctorService().findDoctorById(a.getDoctorId())
                    .map(Doctor::getFullName).orElse(a.getDoctorId());
            scheduleModel.addRow(new Object[]{
                    DateTimeUtil.formatTime(a.getStartTime()),
                    patient, doctor, a.getReason(), a.getStatus().getDisplayName()
            });
        }

        lowStockListModel.clear();
        if (m.getLowStockMedications().isEmpty()) {
            lowStockListModel.addElement("All medications are above reorder thresholds.");
        } else {
            for (Medication med : m.getLowStockMedications()) {
                lowStockListModel.addElement(String.format("[%s] %s — %d %s left (min %d)",
                        med.getStockStatusLabel(), med.getName(), med.getStockQuantity(),
                        med.getUnit(), med.getReorderThreshold()));
            }
        }

        activityModel.setRowCount(0);
        for (HospitalEvent ev : m.getRecentActivity()) {
            activityModel.addRow(new Object[]{
                    DateTimeUtil.formatDateTime(ev.getTimestamp()),
                    ev.getCategory(),
                    ev.getMessage(),
                    ev.getActor()
            });
        }
    }

    @Override
    public void onEvent(HospitalEvent event) {
        SwingUtilities.invokeLater(this::refreshData);
    }

    /**
     * Custom Java2D bar chart showing the last 7 days of appointment volume.
     */
    private static class WeeklyBarChartPanel extends JPanel {
        private Map<LocalDate, Integer> data = new LinkedHashMap<>();

        public void setData(Map<LocalDate, Integer> data) {
            this.data = data != null ? new LinkedHashMap<>(data) : new LinkedHashMap<>();
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (data.isEmpty()) {
                return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            int padLeft = 36, padRight = 20, padTop = 24, padBottom = 34;
            int chartW = Math.max(10, w - padLeft - padRight);
            int chartH = Math.max(10, h - padTop - padBottom);

            int maxVal = Math.max(5, data.values().stream().mapToInt(Integer::intValue).max().orElse(5));

            // Baseline
            g2.setColor(Theme.BORDER_LIGHT);
            g2.drawLine(padLeft, padTop + chartH, padLeft + chartW, padTop + chartH);

            int n = data.size();
            int slotW = chartW / Math.max(1, n);
            int barW = Math.max(18, Math.min(44, slotW - 18));

            int idx = 0;
            for (Map.Entry<LocalDate, Integer> entry : data.entrySet()) {
                int val = entry.getValue();
                int barH = (int) ((val / (double) maxVal) * (chartH - 12));
                int x = padLeft + idx * slotW + (slotW - barW) / 2;
                int y = padTop + chartH - barH;

                boolean isToday = entry.getKey().equals(LocalDate.now());
                g2.setColor(isToday ? Theme.PRIMARY : Theme.ACCENT_BLUE);
                g2.fillRoundRect(x, y, barW, Math.max(barH, 2), 8, 8);

                // Value label
                g2.setColor(getForeground());
                g2.setFont(new Font("SansSerif", Font.BOLD, 11));
                String valStr = String.valueOf(val);
                int vw = g2.getFontMetrics().stringWidth(valStr);
                g2.drawString(valStr, x + (barW - vw) / 2, y - 5);

                // Day label
                g2.setColor(Theme.MUTED_TEXT);
                g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
                String dayLbl = entry.getKey().getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.ENGLISH);
                int dw = g2.getFontMetrics().stringWidth(dayLbl);
                g2.drawString(dayLbl, x + (barW - dw) / 2, padTop + chartH + 18);

                idx++;
            }
            g2.dispose();
        }
    }
}
