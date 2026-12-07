package com.esisar.smartbuilding;

import com.eteks.sweethome3d.plugin.Plugin;
import com.eteks.sweethome3d.plugin.PluginAction;

/**
 * Entry point for the Smart Building AC/DC Simulation Sweet Home 3D plugin.
 */
public class SmartBuildingPlugin extends Plugin {
    @Override
    public PluginAction[] getActions() {
        return new PluginAction[] {
            new OpenBmsDashboardAction(getHome()),
            new OpenDashboardAction(getHome(), getUserPreferences()),
            new InspectModelAction(getHome()),
            new GenerateApartmentAction(getHome(), getUserPreferences())
        };
    }
}
