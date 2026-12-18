package com.hospital.gui;

import com.hospital.auth.User;
import com.hospital.core.ApplicationContext;
import com.hospital.exception.HospitalException;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Role-based Login screen with validation feedback and quick demo-account helpers.
 */
public class LoginFrame extends JFrame {
    private final ApplicationContext ctx;
    private final JTextField usernameField = new JTextField(20);
    private final JPasswordField passwordField = new JPasswordField(20);
    private final JLabel feedbackLabel = new JLabel(" ");

    public LoginFrame(ApplicationContext ctx) {
        super("Smart Hospital Management System — Sign In");
        this.ctx = ctx;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(820, 500);
        setMinimumSize(new Dimension(760, 460));
        setLocationRelativeTo(null);
        buildUi();
    }

    private void buildUi() {
        JPanel root = new JPanel(new GridLayout(1, 2));

        // Left branding panel
        JPanel left = new JPanel(new BorderLayout(0, 16));
        left.setBackground(Theme.SIDEBAR_BG);
        left.setBorder(new EmptyBorder(44, 38, 44, 38));

        JLabel badge = new JLabel("ALEXANDRIA UNIVERSITY · FALL 2026");
        badge.setForeground(Theme.PRIMARY_LIGHT);
        badge.setFont(new Font("SansSerif", Font.BOLD, 11));

        JLabel title = new JLabel("<html>Smart Hospital<br>Management System</html>");
        title.setForeground(Color.WHITE);
        title.setFont(new Font("SansSerif", Font.BOLD, 30));

        JLabel subtitle = new JLabel("<html><body style='width:260px; color:#CBD5E1; line-height:1.45;'>"
                + "Integrated clinical operations, live patient queue, pharmacy inventory, "
                + "automated billing, and real-time analytics with role-based security."
                + "</body></html>");
        subtitle.setFont(Theme.BODY_FONT);

        JPanel centerText = new JPanel();
        centerText.setOpaque(false);
        centerText.setLayout(new BoxLayout(centerText, BoxLayout.Y_AXIS));
        centerText.add(Box.createVerticalGlue());
        centerText.add(title);
        centerText.add(Box.createVerticalStrut(14));
        centerText.add(subtitle);
        centerText.add(Box.createVerticalGlue());

        JLabel footer = new JLabel("<html><span style='color:#94A3B8;'>5 Roles · 8 Design Patterns · SOLID Architecture</span></html>");
        footer.setFont(new Font("SansSerif", Font.PLAIN, 11));

        left.add(badge, BorderLayout.NORTH);
        left.add(centerText, BorderLayout.CENTER);
        left.add(footer, BorderLayout.SOUTH);

        // Right login form panel
        JPanel right = new JPanel(new GridBagLayout());
        right.setBorder(new EmptyBorder(32, 40, 32, 40));

        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setOpaque(false);

        JLabel heading = new JLabel("Welcome Back");
        heading.setFont(new Font("SansSerif", Font.BOLD, 24));
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel prompt = new JLabel("Sign in with your hospital staff credentials");
        prompt.setForeground(Theme.MUTED_TEXT);
        prompt.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel userLbl = new JLabel("Username");
        userLbl.setFont(new Font("SansSerif", Font.BOLD, 12));
        userLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        usernameField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        usernameField.setAlignmentX(Component.LEFT_ALIGNMENT);
        usernameField.putClientProperty("JTextField.placeholderText", "e.g. admin, reception, doctor");

        JLabel passLbl = new JLabel("Password");
        passLbl.setFont(new Font("SansSerif", Font.BOLD, 12));
        passLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        passwordField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        passwordField.setAlignmentX(Component.LEFT_ALIGNMENT);
        passwordField.putClientProperty("JTextField.placeholderText", "Enter password");

        feedbackLabel.setForeground(Theme.DANGER);
        feedbackLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        feedbackLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton loginBtn = Theme.primaryButton("Sign In");
        loginBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        loginBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        loginBtn.addActionListener(e -> performLogin());
        passwordField.addActionListener(e -> performLogin());

        // Quick role demo selector
        JLabel demoLbl = new JLabel("Quick Fill Demo Role:");
        demoLbl.setFont(new Font("SansSerif", Font.BOLD, 11));
        demoLbl.setForeground(Theme.MUTED_TEXT);
        demoLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel demoGrid = new JPanel(new GridLayout(2, 3, 6, 6));
        demoGrid.setOpaque(false);
        demoGrid.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        demoGrid.setAlignmentX(Component.LEFT_ALIGNMENT);
        demoGrid.add(quickFillBtn("Admin", "admin", "admin123"));
        demoGrid.add(quickFillBtn("Reception", "reception", "rec123"));
        demoGrid.add(quickFillBtn("Doctor", "doctor", "doc123"));
        demoGrid.add(quickFillBtn("Pharmacist", "pharmacist", "pharm123"));
        demoGrid.add(quickFillBtn("Accountant", "accountant", "acc123"));

        form.add(heading);
        form.add(Box.createVerticalStrut(4));
        form.add(prompt);
        form.add(Box.createVerticalStrut(22));
        form.add(userLbl);
        form.add(Box.createVerticalStrut(4));
        form.add(usernameField);
        form.add(Box.createVerticalStrut(12));
        form.add(passLbl);
        form.add(Box.createVerticalStrut(4));
        form.add(passwordField);
        form.add(Box.createVerticalStrut(8));
        form.add(feedbackLabel);
        form.add(Box.createVerticalStrut(10));
        form.add(loginBtn);
        form.add(Box.createVerticalStrut(22));
        form.add(demoLbl);
        form.add(Box.createVerticalStrut(6));
        form.add(demoGrid);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        right.add(form, gbc);

        root.add(left);
        root.add(right);
        setContentPane(root);
        getRootPane().setDefaultButton(loginBtn);
    }

    private JButton quickFillBtn(String label, String user, String pass) {
        JButton b = Theme.secondaryButton(label);
        b.setFont(new Font("SansSerif", Font.PLAIN, 11));
        b.addActionListener(e -> {
            usernameField.setText(user);
            passwordField.setText(pass);
            feedbackLabel.setText(" ");
        });
        return b;
    }

    private void performLogin() {
        String user = usernameField.getText();
        String pass = new String(passwordField.getPassword());
        try {
            User authenticated = ctx.getAuthService().login(user, pass);
            dispose();
            MainFrame mainFrame = new MainFrame(ctx, authenticated);
            mainFrame.setVisible(true);
        } catch (HospitalException ex) {
            feedbackLabel.setText(ex.getMessage());
        }
    }
}
