package com.hospital.gui;

import com.hospital.exception.HospitalException;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;

/**
 * Shared visual theme, typography, styled component factories, and safe UI error handling.
 */
public final class Theme {
    public static final Color PRIMARY = new Color(15, 118, 110);       // Medical Teal
    public static final Color PRIMARY_LIGHT = new Color(20, 184, 166);
    public static final Color SIDEBAR_BG = new Color(15, 23, 42);      // Deep Slate Navy
    public static final Color SIDEBAR_HOVER = new Color(30, 41, 59);
    public static final Color SIDEBAR_TEXT = new Color(226, 232, 240);
    public static final Color ACCENT_BLUE = new Color(2, 132, 199);
    public static final Color SUCCESS = new Color(22, 163, 74);
    public static final Color WARNING = new Color(217, 119, 6);
    public static final Color DANGER = new Color(220, 38, 38);
    public static final Color MUTED_TEXT = new Color(100, 116, 139);
    public static final Color BORDER_LIGHT = new Color(226, 232, 240);

    public static final Font TITLE_FONT = new Font("SansSerif", Font.BOLD, 20);
    public static final Font SUBTITLE_FONT = new Font("SansSerif", Font.BOLD, 14);
    public static final Font KPI_VALUE_FONT = new Font("SansSerif", Font.BOLD, 24);
    public static final Font BODY_FONT = new Font("SansSerif", Font.PLAIN, 13);

    private Theme() {
    }

    public static JButton primaryButton(String text) {
        JButton btn = new JButton(text);
        btn.setBackground(PRIMARY);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setFont(new Font("SansSerif", Font.BOLD, 13));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.putClientProperty("JButton.buttonType", "roundRect");
        return btn;
    }

    public static JButton secondaryButton(String text) {
        JButton btn = new JButton(text);
        btn.setFocusPainted(false);
        btn.setFont(new Font("SansSerif", Font.PLAIN, 13));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.putClientProperty("JButton.buttonType", "roundRect");
        return btn;
    }

    public static JButton dangerButton(String text) {
        JButton btn = new JButton(text);
        btn.setBackground(DANGER);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setFont(new Font("SansSerif", Font.BOLD, 13));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.putClientProperty("JButton.buttonType", "roundRect");
        return btn;
    }

    public static JPanel createKpiCard(String title, JLabel valueLabel, String subtitle, Color accentColor) {
        JPanel card = new JPanel(new BorderLayout(8, 4));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 4, 0, 0, accentColor),
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(BORDER_LIGHT, 1),
                        new EmptyBorder(12, 14, 12, 14)
                )
        ));
        card.setOpaque(true);

        JLabel titleLbl = new JLabel(title);
        titleLbl.setFont(new Font("SansSerif", Font.BOLD, 12));
        titleLbl.setForeground(MUTED_TEXT);

        valueLabel.setFont(KPI_VALUE_FONT);
        valueLabel.setForeground(accentColor);

        JLabel subLbl = new JLabel(subtitle);
        subLbl.setFont(new Font("SansSerif", Font.PLAIN, 11));
        subLbl.setForeground(MUTED_TEXT);

        card.add(titleLbl, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        card.add(subLbl, BorderLayout.SOUTH);
        return card;
    }

    public static void styleTable(JTable table) {
        table.setRowHeight(30);
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFont(BODY_FONT);
        table.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 12));
        table.getTableHeader().setReorderingAllowed(false);
    }

    public static DefaultTableCellRenderer statusBadgeRenderer() {
        return new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                                                           boolean isSelected, boolean hasFocus, int row, int column) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                lbl.setHorizontalAlignment(SwingConstants.CENTER);
                lbl.setFont(new Font("SansSerif", Font.BOLD, 12));
                if (!isSelected && value != null) {
                    String s = value.toString().toUpperCase();
                    if (s.contains("PAID") && !s.contains("UNPAID") && !s.contains("PARTIAL")
                            || s.contains("COMPLETED") || s.contains("DISPENSED") && !s.contains("PARTIAL")
                            || s.equals("ACTIVE") || s.equals("IN STOCK")) {
                        lbl.setForeground(SUCCESS);
                    } else if (s.contains("CANCEL") || s.contains("NO SHOW") || s.contains("REJECT")
                            || s.contains("OUT OF STOCK") || s.equals("INACTIVE") || s.equals("UNPAID")
                            || s.equals("EMERGENCY")) {
                        lbl.setForeground(DANGER);
                    } else if (s.contains("LOW") || s.contains("PARTIAL") || s.contains("CALLED")
                            || s.equals("URGENT") || s.equals("PENDING")) {
                        lbl.setForeground(WARNING);
                    } else {
                        lbl.setForeground(ACCENT_BLUE);
                    }
                }
                return lbl;
            }
        };
    }

    public static void runSafely(Component parent, Runnable action) {
        try {
            action.run();
        } catch (HospitalException ex) {
            JOptionPane.showMessageDialog(parent, ex.getMessage(),
                    "Operation Notice (" + ex.getErrorCode() + ")", JOptionPane.WARNING_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(parent, "Unexpected error: " + ex.getMessage(),
                    "System Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
