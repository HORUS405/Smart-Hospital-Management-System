package com.hospital;

import com.formdev.flatlaf.FlatLightLaf;
import com.hospital.core.ApplicationContext;
import com.hospital.gui.LoginFrame;

import javax.swing.*;
import java.nio.file.Path;

/**
 * Entry point for the Smart Hospital Management System desktop application.
 */
public class Main {
    public static void main(String[] args) {
        FlatLightLaf.setup();
        UIManager.put("Component.arc", 10);
        UIManager.put("Button.arc", 10);
        UIManager.put("TextComponent.arc", 8);

        Path dataDir = Path.of("data");
        ApplicationContext ctx = new ApplicationContext(dataDir, true);

        SwingUtilities.invokeLater(() -> {
            if (!ctx.getStartupRecoveryWarnings().isEmpty()) {
                String warningMsg = String.join("\n", ctx.getStartupRecoveryWarnings());
                JOptionPane.showMessageDialog(null,
                        "Data Recovery Notice:\n" + warningMsg,
                        "Persistence Recovery", JOptionPane.WARNING_MESSAGE);
            }
            LoginFrame loginFrame = new LoginFrame(ctx);
            loginFrame.setVisible(true);
        });
    }
}
