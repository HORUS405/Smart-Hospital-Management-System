package com.hospital.gui;

import javax.swing.*;

/**
 * Base class for workspace panels managed by {@link MainFrame}.
 */
public abstract class RefreshablePanel extends JPanel {
    public abstract void refreshData();
}
