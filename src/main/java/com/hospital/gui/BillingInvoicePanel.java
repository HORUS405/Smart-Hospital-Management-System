package com.hospital.gui;

import com.hospital.auth.Permission;
import com.hospital.billing.DiscountStrategy;
import com.hospital.billing.Invoice;
import com.hospital.billing.InvoiceItem;
import com.hospital.billing.PaymentRecord;
import com.hospital.billing.PaymentStrategy;
import com.hospital.core.ApplicationContext;
import com.hospital.patient.Patient;
import com.hospital.util.DateTimeUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

/**
 * Billing & Invoices screen (Member 4):
 * Displays invoices, dynamic Decorator charge breakdown, Discount Strategy selector,
 * Process Payment dialog with Strategy pattern, and full payment history.
 */
public class BillingInvoicePanel extends RefreshablePanel {
    private final ApplicationContext ctx;

    private final DefaultTableModel invoiceModel = new DefaultTableModel(
            new String[]{"Invoice ID", "Patient", "Subtotal", "Discount", "Total", "Paid", "Balance", "Status"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable invoiceTable = new JTable(invoiceModel);

    private final DefaultTableModel itemsModel = new DefaultTableModel(
            new String[]{"Description", "Category", "Qty", "Unit Price", "Line Total"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final DefaultTableModel paymentsModel = new DefaultTableModel(
            new String[]{"Pay ID", "Date", "Amount (EGP)", "Method", "Reference"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };

    private final JLabel summaryLabel = new JLabel("Select an invoice to view line items and payment history.");

    public BillingInvoicePanel(ApplicationContext ctx) {
        this.ctx = ctx;
        setLayout(new BorderLayout(12, 12));
        setBorder(new EmptyBorder(16, 18, 16, 18));
        buildUi();
    }

    private void buildUi() {
        boolean canManage = ctx.getSession().getCurrentUser()
                .map(u -> u.hasPermission(Permission.MANAGE_BILLING)).orElse(false);

        JPanel topBar = new JPanel(new BorderLayout());
        summaryLabel.setFont(Theme.SUBTITLE_FONT);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton syncBtn = Theme.secondaryButton("Sync Dispensed Meds");
        JButton discountBtn = Theme.secondaryButton("Apply Discount");
        JButton payBtn = Theme.primaryButton("Process Payment");

        syncBtn.setEnabled(canManage);
        discountBtn.setEnabled(canManage);
        payBtn.setEnabled(canManage);

        syncBtn.addActionListener(e -> syncSelectedInvoice());
        discountBtn.addActionListener(e -> applyDiscountToSelected());
        payBtn.addActionListener(e -> processPaymentForSelected());

        actions.add(syncBtn);
        actions.add(discountBtn);
        actions.add(payBtn);

        topBar.add(summaryLabel, BorderLayout.WEST);
        topBar.add(actions, BorderLayout.EAST);

        Theme.styleTable(invoiceTable);
        invoiceTable.getColumnModel().getColumn(7).setCellRenderer(Theme.statusBadgeRenderer());
        invoiceTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                loadSelectedInvoiceDetails();
            }
        });

        JTable itemsTable = new JTable(itemsModel);
        Theme.styleTable(itemsTable);
        JPanel itemsPanel = new JPanel(new BorderLayout());
        itemsPanel.setBorder(BorderFactory.createTitledBorder("Invoice Charge Breakdown (Decorator Items)"));
        itemsPanel.add(new JScrollPane(itemsTable), BorderLayout.CENTER);

        JTable paymentsTable = new JTable(paymentsModel);
        Theme.styleTable(paymentsTable);
        JPanel paymentsPanel = new JPanel(new BorderLayout());
        paymentsPanel.setBorder(BorderFactory.createTitledBorder("Payment History"));
        paymentsPanel.add(new JScrollPane(paymentsTable), BorderLayout.CENTER);

        JSplitPane detailsSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, itemsPanel, paymentsPanel);
        detailsSplit.setResizeWeight(0.55);
        detailsSplit.setBorder(null);

        JSplitPane mainSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT, new JScrollPane(invoiceTable), detailsSplit);
        mainSplit.setResizeWeight(0.52);
        mainSplit.setBorder(null);

        add(topBar, BorderLayout.NORTH);
        add(mainSplit, BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        List<Invoice> invoices = ctx.getBillingService().findAll();
        invoiceModel.setRowCount(0);
        for (Invoice inv : invoices) {
            String pName = ctx.getPatientService().findById(inv.getPatientId())
                    .map(Patient::getFullName).orElse(inv.getPatientId());
            invoiceModel.addRow(new Object[]{
                    inv.getId(), pName,
                    String.format("%.2f", inv.getSubtotal()),
                    String.format("%.2f", inv.getDiscountAmount()),
                    String.format("%.2f", inv.getTotalAmount()),
                    String.format("%.2f", inv.getAmountPaid()),
                    String.format("%.2f", inv.getRemainingBalance()),
                    inv.getStatus().getDisplayName()
            });
        }
        summaryLabel.setText(String.format("Total Collected: %.2f EGP  |  Outstanding Balance: %.2f EGP",
                ctx.getBillingService().getTotalRevenueCollected(),
                ctx.getBillingService().getTotalOutstandingBalance()));
        itemsModel.setRowCount(0);
        paymentsModel.setRowCount(0);
    }

    private void loadSelectedInvoiceDetails() {
        int row = invoiceTable.getSelectedRow();
        if (row < 0) {
            return;
        }
        String invId = (String) invoiceModel.getValueAt(row, 0);
        Theme.runSafely(this, () -> {
            Invoice inv = ctx.getBillingService().getByIdOrThrow(invId);
            itemsModel.setRowCount(0);
            for (InvoiceItem item : inv.getItems()) {
                itemsModel.addRow(new Object[]{
                        item.getDescription(), item.getCategory(), item.getQuantity(),
                        String.format("%.2f", item.getUnitPrice()),
                        String.format("%.2f", item.getLineTotal())
                });
            }
            paymentsModel.setRowCount(0);
            for (PaymentRecord pr : inv.getPayments()) {
                paymentsModel.addRow(new Object[]{
                        pr.getId(), DateTimeUtil.formatDateTime(pr.getPaidAt()),
                        String.format("%.2f", pr.getAmount()),
                        pr.getPaymentMethod(), pr.getReferenceNote()
                });
            }
        });
    }

    private void syncSelectedInvoice() {
        int row = invoiceTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select an invoice first.");
            return;
        }
        String invId = (String) invoiceModel.getValueAt(row, 0);
        Theme.runSafely(this, () -> {
            ctx.getBillingService().syncDispensedMedications(invId);
            refreshData();
            JOptionPane.showMessageDialog(this, "Synced dispensed pharmacy medications onto " + invId + ".");
        });
    }

    private void applyDiscountToSelected() {
        int row = invoiceTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select an invoice first.");
            return;
        }
        String invId = (String) invoiceModel.getValueAt(row, 0);
        String[] options = {
                "No Discount (0%)",
                "Staff / Loyalty Discount (10%)",
                "Senior Citizen Discount (15%)",
                "Insurance Coverage (50%)",
                "Insurance Coverage (80%)"
        };
        String choice = (String) JOptionPane.showInputDialog(
                this, "Choose Discount Strategy for " + invId + ":",
                "Apply Discount Strategy", JOptionPane.QUESTION_MESSAGE, null, options, options[0]);
        if (choice == null) {
            return;
        }
        DiscountStrategy strategy = switch (choice) {
            case "Staff / Loyalty Discount (10%)" -> new DiscountStrategy.PercentageDiscountStrategy("Staff/Loyalty", 10);
            case "Senior Citizen Discount (15%)" -> new DiscountStrategy.SeniorCitizenDiscountStrategy();
            case "Insurance Coverage (50%)" -> new DiscountStrategy.InsuranceDiscountStrategy(50);
            case "Insurance Coverage (80%)" -> new DiscountStrategy.InsuranceDiscountStrategy(80);
            default -> new DiscountStrategy.NoDiscountStrategy();
        };
        Theme.runSafely(this, () -> {
            ctx.getBillingService().applyDiscount(invId, strategy);
            refreshData();
        });
    }

    private void processPaymentForSelected() {
        int row = invoiceTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select an invoice first.");
            return;
        }
        String invId = (String) invoiceModel.getValueAt(row, 0);
        Theme.runSafely(this, () -> {
            Invoice inv = ctx.getBillingService().getByIdOrThrow(invId);
            JTextField amountF = new JTextField(String.format("%.2f", inv.getRemainingBalance()), 12);
            JComboBox<String> methodC = new JComboBox<>(new String[]{
                    "Cash", "Credit/Debit Card", "Insurance Claim", "Mobile Wallet (InstaPay)"
            });
            JTextField refF = new JTextField(16);

            JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
            form.add(new JLabel("Remaining Balance:")); form.add(new JLabel(String.format("%.2f EGP", inv.getRemainingBalance())));
            form.add(new JLabel("Payment Amount (EGP) *:")); form.add(amountF);
            form.add(new JLabel("Payment Strategy *:")); form.add(methodC);
            form.add(new JLabel("Reference / Receipt Note:")); form.add(refF);

            if (JOptionPane.showConfirmDialog(this, form, "Process Payment — " + invId,
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
                double amount = Double.parseDouble(amountF.getText().trim());
                PaymentStrategy strategy = switch (methodC.getSelectedIndex()) {
                    case 1 -> new PaymentStrategy.CardPaymentStrategy();
                    case 2 -> new PaymentStrategy.InsurancePaymentStrategy();
                    case 3 -> new PaymentStrategy.MobileWalletPaymentStrategy();
                    default -> new PaymentStrategy.CashPaymentStrategy();
                };
                ctx.getBillingService().recordPayment(invId, amount, strategy, refF.getText());
                refreshData();
            }
        });
    }
}
