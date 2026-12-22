package com.esisar.smartbuilding;

import com.esisar.smartbuilding.bms.BmsDataService;
import com.esisar.smartbuilding.io.JltfExporter;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.plugin.PluginAction;

/**
 * Exports the active Sweet Home 3D Smart Building project to a .jltf JSON file.
 */
public class ExportJltfAction extends PluginAction {
    private final BmsDataService bms;

    public ExportJltfAction(Home home) {
        this(new BmsDataService(home));
    }

    public ExportJltfAction(BmsDataService bms) {
        this.bms = bms;
        putPropertyValue(Property.NAME, "Smart Building: Export .jltf");
        putPropertyValue(Property.MENU, "Tools");
        setEnabled(true);
    }

    @Override
    public void execute() {
        JltfExporter.exportWithDialog(null, bms);
    }
}
