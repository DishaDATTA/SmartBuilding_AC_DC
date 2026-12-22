package com.esisar.smartbuilding.runtime;

import com.esisar.smartbuilding.ExportJltfAction;
import com.esisar.smartbuilding.GenerateApartmentAction;
import com.esisar.smartbuilding.InspectModelAction;
import com.esisar.smartbuilding.OpenBmsDashboardAction;
import com.esisar.smartbuilding.OpenDashboardAction;
import com.esisar.smartbuilding.bms.BmsDataService;
import com.esisar.smartbuilding.bms.ui.View3DInteractionHandler;
import com.eteks.sweethome3d.io.DefaultFurnitureCatalog;
import com.eteks.sweethome3d.model.CatalogPieceOfFurniture;
import com.eteks.sweethome3d.model.FurnitureCatalog;
import com.eteks.sweethome3d.model.FurnitureCategory;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.UserPreferences;
import com.eteks.sweethome3d.viewcontroller.HomeController;

import javax.swing.SwingUtilities;
import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/**
 * Hot-reloadable runtime holding the shared BmsDataService, 3D click handler,
 * plugin actions, and live .sh3f furniture catalog reloader.
 */
public class SmartBuildingRuntime {
    private final Home home;
    private final UserPreferences preferences;
    private final HomeController homeController;

    private final BmsDataService bms;
    private final View3DInteractionHandler view3DHandler;
    private final OpenBmsDashboardAction bmsAction;
    private final OpenDashboardAction sensorDashboardAction;
    private final InspectModelAction inspectAction;
    private final GenerateApartmentAction generateApartmentAction;
    private final ExportJltfAction exportJltfAction;
    private File lastTempSh3f;

    public SmartBuildingRuntime(Home home, UserPreferences preferences, HomeController homeController) {
        this.home = home;
        this.preferences = preferences;
        this.homeController = homeController;

        this.bms = new BmsDataService(home);
        this.bmsAction = new OpenBmsDashboardAction(home, bms);
        this.sensorDashboardAction = new OpenDashboardAction(home, preferences);
        this.inspectAction = new InspectModelAction(home);
        this.generateApartmentAction = new GenerateApartmentAction(home, preferences);
        this.exportJltfAction = new ExportJltfAction(bms);
        this.view3DHandler = new View3DInteractionHandler(bms, homeController, () -> bmsAction.execute());

        SwingUtilities.invokeLater(view3DHandler::attach);
    }

    public void ensure3DAttached() {
        SwingUtilities.invokeLater(view3DHandler::attach);
    }

    public void openBmsDashboard() {
        ensure3DAttached();
        bmsAction.execute();
    }

    public void openSensorDashboard() {
        ensure3DAttached();
        sensorDashboardAction.execute();
    }

    public void inspectModel() {
        inspectAction.execute();
    }

    public void generateReferenceApartment() {
        generateApartmentAction.execute();
        bms.syncWithHome();
    }

    public void exportJltf() {
        exportJltfAction.execute();
    }

    /**
     * Hot-reloads the SmartBuildingDevices.sh3f catalog into the running Sweet Home 3D UI
     * without locking the source .sh3f file or requiring an application restart.
     */
    public int reloadCatalog(File sourceSh3f) throws IOException {
        if (preferences == null || sourceSh3f == null || !sourceSh3f.isFile()) {
            return 0;
        }
        File tempCopy = Files.createTempFile("sh3d_smart_devices_", ".sh3f").toFile();
        tempCopy.deleteOnExit();
        Files.copy(sourceSh3f.toPath(), tempCopy.toPath(), StandardCopyOption.REPLACE_EXISTING);

        DefaultFurnitureCatalog freshCatalog = new DefaultFurnitureCatalog(new URL[] { tempCopy.toURI().toURL() });
        FurnitureCatalog liveCatalog = preferences.getFurnitureCatalog();

        // Remove existing Smart Sensors / Smart Actuators pieces
        List<CatalogPieceOfFurniture> toRemove = new ArrayList<>();
        for (FurnitureCategory cat : liveCatalog.getCategories()) {
            for (CatalogPieceOfFurniture piece : cat.getFurniture()) {
                String id = piece.getId();
                if (id != null && id.toLowerCase().startsWith("esisar#")) {
                    toRemove.add(piece);
                }
            }
        }
        for (CatalogPieceOfFurniture piece : toRemove) {
            liveCatalog.delete(piece);
        }

        // Inject updated pieces into live catalog
        int added = 0;
        for (FurnitureCategory cat : freshCatalog.getCategories()) {
            for (CatalogPieceOfFurniture piece : cat.getFurniture()) {
                String id = piece.getId();
                if (id != null && id.toLowerCase().startsWith("esisar#")) {
                    liveCatalog.add(cat, piece);
                    added++;
                }
            }
        }

        if (lastTempSh3f != null && lastTempSh3f.exists() && !lastTempSh3f.equals(tempCopy)) {
            lastTempSh3f.delete();
        }
        lastTempSh3f = tempCopy;
        bms.syncWithHome();
        return added;
    }

    public void dispose() {
        view3DHandler.dispose();
        bmsAction.disposeFrame();
        bms.dispose();
        if (lastTempSh3f != null && lastTempSh3f.exists()) {
            lastTempSh3f.delete();
            lastTempSh3f = null;
        }
    }
}
