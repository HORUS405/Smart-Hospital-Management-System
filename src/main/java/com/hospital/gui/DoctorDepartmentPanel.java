package com.hospital.gui;

import com.hospital.auth.Permission;
import com.hospital.core.ApplicationContext;
import com.hospital.doctor.Department;
import com.hospital.doctor.Doctor;
import com.hospital.doctor.WorkingHours;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Doctors & Departments Management screen (Member 1).
 */
public class DoctorDepartmentPanel extends RefreshablePanel {
    private final ApplicationContext ctx;

    private final DefaultTableModel doctorModel = new DefaultTableModel(
            new String[]{"ID", "Doctor Name", "Department", "Specialization", "Fee (EGP)", "Slot (min)", "Status"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable doctorTable = new JTable(doctorModel);

    private final DefaultTableModel deptModel = new DefaultTableModel(
            new String[]{"ID", "Department Name", "Description", "Status"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable deptTable = new JTable(deptModel);

    public DoctorDepartmentPanel(ApplicationContext ctx) {
        this.ctx = ctx;
        setLayout(new BorderLayout(12, 12));
        setBorder(new EmptyBorder(16, 18, 16, 18));
        buildUi();
    }

    private void buildUi() {
        JTabbedPane tabs = new JTabbedPane();

        boolean canManageDoctors = ctx.getSession().getCurrentUser()
                .map(u -> u.hasPermission(Permission.MANAGE_DOCTORS)).orElse(false);
        boolean canManageDepts = ctx.getSession().getCurrentUser()
                .map(u -> u.hasPermission(Permission.MANAGE_DEPARTMENTS)).orElse(false);

        // Doctors Tab
        JPanel docPanel = new JPanel(new BorderLayout(10, 10));
        docPanel.setBorder(new EmptyBorder(10, 4, 4, 4));
        JPanel docBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton addDocBtn = Theme.primaryButton("+ Add Doctor");
        JButton toggleDocBtn = Theme.secondaryButton("Activate / Deactivate");
        addDocBtn.setEnabled(canManageDoctors);
        toggleDocBtn.setEnabled(canManageDoctors);
        addDocBtn.addActionListener(e -> openAddDoctorDialog());
        toggleDocBtn.addActionListener(e -> toggleSelectedDoctor());
        docBar.add(toggleDocBtn);
        docBar.add(addDocBtn);

        Theme.styleTable(doctorTable);
        doctorTable.getColumnModel().getColumn(6).setCellRenderer(Theme.statusBadgeRenderer());
        docPanel.add(docBar, BorderLayout.NORTH);
        docPanel.add(new JScrollPane(doctorTable), BorderLayout.CENTER);

        // Departments Tab
        JPanel deptPanel = new JPanel(new BorderLayout(10, 10));
        deptPanel.setBorder(new EmptyBorder(10, 4, 4, 4));
        JPanel deptBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton addDeptBtn = Theme.primaryButton("+ Add Department");
        JButton toggleDeptBtn = Theme.secondaryButton("Toggle Active");
        addDeptBtn.setEnabled(canManageDepts);
        toggleDeptBtn.setEnabled(canManageDepts);
        addDeptBtn.addActionListener(e -> openAddDepartmentDialog());
        toggleDeptBtn.addActionListener(e -> toggleSelectedDepartment());
        deptBar.add(toggleDeptBtn);
        deptBar.add(addDeptBtn);

        Theme.styleTable(deptTable);
        deptTable.getColumnModel().getColumn(3).setCellRenderer(Theme.statusBadgeRenderer());
        deptPanel.add(deptBar, BorderLayout.NORTH);
        deptPanel.add(new JScrollPane(deptTable), BorderLayout.CENTER);

        tabs.addTab("Doctors Directory", docPanel);
        tabs.addTab("Departments", deptPanel);
        add(tabs, BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        doctorModel.setRowCount(0);
        for (Doctor d : ctx.getDoctorService().findAllDoctors()) {
            String deptName = ctx.getDoctorService().findDepartmentById(d.getDepartmentId())
                    .map(Department::getName).orElse(d.getDepartmentId());
            doctorModel.addRow(new Object[]{
                    d.getId(), d.getFullName(), deptName, d.getSpecialization(),
                    String.format("%.2f", d.getConsultationFee()),
                    d.getSlotDurationMinutes(),
                    d.isActive() ? "Active" : "Inactive"
            });
        }

        deptModel.setRowCount(0);
        for (Department dep : ctx.getDoctorService().findAllDepartments()) {
            deptModel.addRow(new Object[]{
                    dep.getId(), dep.getName(), dep.getDescription(),
                    dep.isActive() ? "Active" : "Inactive"
            });
        }
    }

    private void openAddDoctorDialog() {
        List<Department> depts = ctx.getDoctorService().findAllDepartments();
        if (depts.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Create a department first.");
            return;
        }
        JTextField nameF = new JTextField("Dr. ", 20);
        JComboBox<Department> deptC = new JComboBox<>(depts.toArray(new Department[0]));
        JTextField specF = new JTextField(20);
        JTextField phoneF = new JTextField("01000000000", 20);
        JTextField emailF = new JTextField(20);
        JTextField feeF = new JTextField("350", 10);
        JTextField slotF = new JTextField("30", 10);
        JTextField startF = new JTextField("09:00", 8);
        JTextField endF = new JTextField("17:00", 8);

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Doctor Name *:")); form.add(nameF);
        form.add(new JLabel("Department *:")); form.add(deptC);
        form.add(new JLabel("Specialization *:")); form.add(specF);
        form.add(new JLabel("Phone *:")); form.add(phoneF);
        form.add(new JLabel("Email:")); form.add(emailF);
        form.add(new JLabel("Consultation Fee (EGP) *:")); form.add(feeF);
        form.add(new JLabel("Slot Duration (min) *:")); form.add(slotF);
        form.add(new JLabel("Shift Start (HH:MM) *:")); form.add(startF);
        form.add(new JLabel("Shift End (HH:MM) *:")); form.add(endF);

        int res = JOptionPane.showConfirmDialog(this, form, "Add New Doctor",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res != JOptionPane.OK_OPTION) {
            return;
        }
        Theme.runSafely(this, () -> {
            Department dept = (Department) deptC.getSelectedItem();
            double fee = Double.parseDouble(feeF.getText().trim());
            int slot = Integer.parseInt(slotF.getText().trim());
            LocalTime start = LocalTime.parse(startF.getText().trim());
            LocalTime end = LocalTime.parse(endF.getText().trim());
            Map<DayOfWeek, WorkingHours> schedule = new EnumMap<>(DayOfWeek.class);
            for (DayOfWeek day : DayOfWeek.values()) {
                schedule.put(day, new WorkingHours(start, end));
            }
            ctx.getDoctorService().addDoctor(nameF.getText(), dept.getId(), specF.getText(),
                    phoneF.getText(), emailF.getText(), fee, slot, schedule);
            refreshData();
        });
    }

    private void toggleSelectedDoctor() {
        int row = doctorTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a doctor first.");
            return;
        }
        String docId = (String) doctorModel.getValueAt(row, 0);
        Theme.runSafely(this, () -> {
            Doctor doc = ctx.getDoctorService().getDoctorByIdOrThrow(docId);
            ctx.getDoctorService().setDoctorActive(docId, !doc.isActive());
            refreshData();
        });
    }

    private void openAddDepartmentDialog() {
        JTextField nameF = new JTextField(20);
        JTextField descF = new JTextField(20);
        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Department Name *:")); form.add(nameF);
        form.add(new JLabel("Description:")); form.add(descF);

        int res = JOptionPane.showConfirmDialog(this, form, "Add New Department",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res != JOptionPane.OK_OPTION) {
            return;
        }
        Theme.runSafely(this, () -> {
            ctx.getDoctorService().createDepartment(nameF.getText(), descF.getText());
            refreshData();
        });
    }

    private void toggleSelectedDepartment() {
        int row = deptTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a department first.");
            return;
        }
        String id = (String) deptModel.getValueAt(row, 0);
        Theme.runSafely(this, () -> {
            Department dep = ctx.getDoctorService().getDepartmentByIdOrThrow(id);
            ctx.getDoctorService().setDepartmentActive(id, !dep.isActive());
            refreshData();
        });
    }
}
