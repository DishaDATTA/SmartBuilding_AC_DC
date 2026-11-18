package com.esisar.smartbuilding;

import com.esisar.smartbuilding.ui.SensorDashboardFrame;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.UserPreferences;
import com.eteks.sweethome3d.plugin.PluginAction;

import javax.swing.SwingUtilities;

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
        SwingUtilities.invokeLater(() -> {
            if (dashboard == null || !dashboard.isDisplayable()) {
                dashboard = new SensorDashboardFrame(home, preferences);
            }
            dashboard.setVisible(true);
            dashboard.toFront();
        });
    }
}
