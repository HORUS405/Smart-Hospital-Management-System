package com.hospital.gui;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLightLaf;
import com.hospital.auth.Permission;
import com.hospital.auth.User;
import com.hospital.core.ApplicationContext;
import com.hospital.core.HospitalEventListener;
import com.hospital.util.DateTimeUtil;
import com.hospital.util.HospitalEvent;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Main Application Shell with Role-Based Sidebar Navigation, CardLayout workspace,
 * Light/Dark FlatLaf theme toggle, and live Observer status bar.
 */
public class MainFrame extends JFrame implements HospitalEventListener {
    private final ApplicationContext ctx;
    private final User currentUser;
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel contentPanel = new JPanel(cardLayout);
    private final Map<String, JButton> navButtons = new LinkedHashMap<>();
    private final Map<String, RefreshablePanel> panels = new LinkedHashMap<>();

    private final JLabel pageTitleLabel = new JLabel("Overview Dashboard");
    private final JLabel statusBarLabel = new JLabel("Ready");
    private boolean darkMode = false;

    public MainFrame(ApplicationContext ctx, User currentUser) {
        super("Smart Hospital Management System — " + currentUser.getFullName()
                + " (" + currentUser.getRole().getDisplayName() + ")");
        this.ctx = ctx;
        this.currentUser = currentUser;

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1340, 820);
        setMinimumSize(new Dimension(1120, 700));
        setLocationRelativeTo(null);

        buildUi();
        ctx.getEventBus().subscribe(this);

        // Navigate to role's default screen
        String defaultKey = currentUser.getDefaultScreenKey();
        if (navButtons.containsKey(defaultKey)) {
            navigateTo(defaultKey);
        } else if (!navButtons.isEmpty()) {
            navigateTo(navButtons.keySet().iterator().next());
        }
    }

    private void buildUi() {
        JPanel root = new JPanel(new BorderLayout());

        // Sidebar
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setPreferredSize(new Dimension(240, 0));
        sidebar.setBackground(Theme.SIDEBAR_BG);

        JPanel brandPanel = new JPanel();
        brandPanel.setOpaque(false);
        brandPanel.setLayout(new BoxLayout(brandPanel, BoxLayout.Y_AXIS));
        brandPanel.setBorder(new EmptyBorder(20, 18, 18, 18));

        JLabel appTitle = new JLabel("Smart Hospital");
        appTitle.setForeground(Color.WHITE);
        appTitle.setFont(new Font("SansSerif", Font.BOLD, 19));
        JLabel appSub = new JLabel("Management System");
        appSub.setForeground(Theme.PRIMARY_LIGHT);
        appSub.setFont(new Font("SansSerif", Font.PLAIN, 12));
        brandPanel.add(appTitle);
        brandPanel.add(appSub);

        JPanel navList = new JPanel();
        navList.setOpaque(false);
        navList.setLayout(new BoxLayout(navList, BoxLayout.Y_AXIS));
        navList.setBorder(new EmptyBorder(8, 12, 12, 12));

        registerScreenIfAllowed("DASHBOARD", "Overview Dashboard", Permission.VIEW_DASHBOARD,
                new OverviewDashboardPanel(ctx), navList);
        registerScreenIfAllowed("PATIENTS", "Patient Directory", Permission.VIEW_PATIENTS,
                new PatientDirectoryPanel(ctx), navList);
        registerScreenIfAllowed("DOCTORS", "Doctors & Departments", Permission.VIEW_DOCTORS,
                new DoctorDepartmentPanel(ctx), navList);
        registerScreenIfAllowed("APPOINTMENTS", "Appointments", Permission.VIEW_APPOINTMENTS,
                new AppointmentSchedulePanel(ctx), navList);
        registerScreenIfAllowed("QUEUE", "Live Patient Queue", Permission.MANAGE_QUEUE,
                new LiveQueuePanel(ctx), navList);
        registerScreenIfAllowed("CONSULTATION", "Consultation Workspace", Permission.CONDUCT_CONSULTATION,
                new ConsultationWorkspacePanel(ctx), navList);
        registerScreenIfAllowed("PHARMACY", "Pharmacy & Inventory", Permission.VIEW_PHARMACY,
                new PharmacyInventoryPanel(ctx), navList);
        registerScreenIfAllowed("BILLING", "Billing & Invoices", Permission.VIEW_BILLING,
                new BillingInvoicePanel(ctx), navList);
        registerScreenIfAllowed("REPORTS", "Reports & Analytics", Permission.VIEW_REPORTS,
                new ReportsPanel(ctx), navList);

        navList.add(Box.createVerticalGlue());

        // Sidebar footer with user info + logout
        JPanel userFooter = new JPanel();
        userFooter.setOpaque(false);
        userFooter.setLayout(new BoxLayout(userFooter, BoxLayout.Y_AXIS));
        userFooter.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.SIDEBAR_HOVER),
                new EmptyBorder(14, 16, 16, 16)
        ));

        JLabel userNameLbl = new JLabel(currentUser.getFullName());
        userNameLbl.setForeground(Color.WHITE);
        userNameLbl.setFont(new Font("SansSerif", Font.BOLD, 13));
        JLabel roleLbl = new JLabel("Role: " + currentUser.getRole().getDisplayName());
        roleLbl.setForeground(Theme.PRIMARY_LIGHT);
        roleLbl.setFont(new Font("SansSerif", Font.PLAIN, 12));

        JButton logoutBtn = new JButton("Sign Out");
        logoutBtn.setFocusPainted(false);
        logoutBtn.setBackground(Theme.SIDEBAR_HOVER);
        logoutBtn.setForeground(Color.WHITE);
        logoutBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        logoutBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        logoutBtn.addActionListener(e -> signOut());

        userFooter.add(userNameLbl);
        userFooter.add(Box.createVerticalStrut(2));
        userFooter.add(roleLbl);
        userFooter.add(Box.createVerticalStrut(10));
        userFooter.add(logoutBtn);

        sidebar.add(brandPanel, BorderLayout.NORTH);
        sidebar.add(navList, BorderLayout.CENTER);
        sidebar.add(userFooter, BorderLayout.SOUTH);

        // Top header bar
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER_LIGHT),
                new EmptyBorder(12, 20, 12, 20)
        ));
        pageTitleLabel.setFont(Theme.TITLE_FONT);

        JPanel rightControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightControls.setOpaque(false);
        JButton refreshBtn = Theme.secondaryButton("Refresh");
        refreshBtn.addActionListener(e -> refreshAllPanels());
        JButton themeBtn = Theme.secondaryButton("Dark Mode");
        themeBtn.addActionListener(e -> toggleTheme(themeBtn));
        rightControls.add(refreshBtn);
        rightControls.add(themeBtn);

        topBar.add(pageTitleLabel, BorderLayout.WEST);
        topBar.add(rightControls, BorderLayout.EAST);

        // Status bar
        JPanel statusBar = new JPanel(new BorderLayout());
        statusBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER_LIGHT),
                new EmptyBorder(5, 16, 5, 16)
        ));
        statusBarLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
        statusBarLabel.setForeground(Theme.MUTED_TEXT);
        statusBar.add(statusBarLabel, BorderLayout.WEST);

        JPanel rightShell = new JPanel(new BorderLayout());
        rightShell.add(topBar, BorderLayout.NORTH);
        rightShell.add(contentPanel, BorderLayout.CENTER);
        rightShell.add(statusBar, BorderLayout.SOUTH);

        root.add(sidebar, BorderLayout.WEST);
        root.add(rightShell, BorderLayout.CENTER);
        setContentPane(root);
    }

    private void registerScreenIfAllowed(String key, String label, Permission required,
                                         RefreshablePanel panel, JPanel navList) {
        if (!currentUser.hasPermission(required)) {
            return;
        }
        panels.put(key, panel);
        contentPanel.add(panel, key);

        JButton btn = new JButton(label);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setBackground(Theme.SIDEBAR_BG);
        btn.setForeground(Theme.SIDEBAR_TEXT);
        btn.setFont(new Font("SansSerif", Font.PLAIN, 13));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(new EmptyBorder(8, 12, 8, 12));
        btn.addActionListener(e -> navigateTo(key));

        navButtons.put(key, btn);
        navList.add(btn);
        navList.add(Box.createVerticalStrut(4));
    }

    private void navigateTo(String key) {
        cardLayout.show(contentPanel, key);
        for (Map.Entry<String, JButton> entry : navButtons.entrySet()) {
            boolean active = entry.getKey().equals(key);
            JButton btn = entry.getValue();
            btn.setBackground(active ? Theme.PRIMARY : Theme.SIDEBAR_BG);
            btn.setForeground(active ? Color.WHITE : Theme.SIDEBAR_TEXT);
            btn.setFont(new Font("SansSerif", active ? Font.BOLD : Font.PLAIN, 13));
            if (active) {
                pageTitleLabel.setText(btn.getText());
            }
        }
        RefreshablePanel panel = panels.get(key);
        if (panel != null) {
            panel.refreshData();
        }
    }

    private void refreshAllPanels() {
        for (RefreshablePanel panel : panels.values()) {
            panel.refreshData();
        }
        statusBarLabel.setText("All views refreshed.");
    }

    private void toggleTheme(JButton themeBtn) {
        try {
            darkMode = !darkMode;
            UIManager.setLookAndFeel(darkMode ? new FlatDarkLaf() : new FlatLightLaf());
            SwingUtilities.updateComponentTreeUI(this);
            themeBtn.setText(darkMode ? "Light Mode" : "Dark Mode");
        } catch (Exception ignored) {
        }
    }

    private void signOut() {
        ctx.getEventBus().unsubscribe(this);
        for (RefreshablePanel panel : panels.values()) {
            if (panel instanceof HospitalEventListener listener) {
                ctx.getEventBus().unsubscribe(listener);
            }
        }
        ctx.getAuthService().logout();
        dispose();
        new LoginFrame(ctx).setVisible(true);
    }

    @Override
    public void onEvent(HospitalEvent event) {
        SwingUtilities.invokeLater(() -> statusBarLabel.setText(
                "[" + DateTimeUtil.formatDateTime(event.getTimestamp()) + "] "
                        + event.getCategory() + ": " + event.getMessage()));
    }
}
