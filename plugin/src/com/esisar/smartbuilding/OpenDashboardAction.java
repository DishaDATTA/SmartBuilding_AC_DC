package com.esisar.smartbuilding;

import com.esisar.smartbuilding.ui.SensorDashboardFrame;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.UserPreferences;
import com.eteks.sweethome3d.plugin.PluginAction;

import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import java.awt.Dimension;
import java.io.PrintWriter;
import java.io.StringWriter;

/**
 * Opens the interactive Smart Building Sensor Dashboard & Environmental Simulation window.
 */
public class OpenDashboardAction extends PluginAction {
    private final Home home;
    private final UserPreferences preferences;
    private SensorDashboardFrame dashboard;

    public OpenDashboardAction(Home home, UserPreferences preferences) {
        this.home = home;
        this.preferences = preferences;
        putPropertyValue(Property.NAME, "Smart Building: Sensor Dashboard");
        putPropertyValue(Property.MENU, "Tools");
        setEnabled(true);
    }

    @Override
    public void execute() {
        try {
            if (dashboard == null || !dashboard.isDisplayable()) {
                dashboard = new SensorDashboardFrame(home, preferences);
                dashboard.setLocationRelativeTo(null);
            }
            dashboard.setVisible(true);
            dashboard.toFront();
            dashboard.requestFocus();
        } catch (Throwable ex) {
            StringWriter sw = new StringWriter();
            ex.printStackTrace(new PrintWriter(sw));
            JTextArea ta = new JTextArea(sw.toString());
            ta.setEditable(false);
            JScrollPane sp = new JScrollPane(ta);
            sp.setPreferredSize(new Dimension(560, 320));
            JOptionPane.showMessageDialog(null, sp, "Dashboard Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
