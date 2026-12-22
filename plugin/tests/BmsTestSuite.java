import com.esisar.smartbuilding.bms.AlertManager;
import com.esisar.smartbuilding.bms.AlertRecord;
import com.esisar.smartbuilding.bms.AutomationRuleEngine;
import com.esisar.smartbuilding.bms.BmsDataService;
import com.esisar.smartbuilding.bms.DeviceCategory;
import com.esisar.smartbuilding.bms.DeviceMetadata;
import com.esisar.smartbuilding.bms.PowerType;
import com.esisar.smartbuilding.io.JltfExporter;
import com.esisar.smartbuilding.runtime.SmartBuildingRuntime;
import com.esisar.smartbuilding.sim.HomeModelExtractor;
import com.eteks.sweethome3d.io.DefaultUserPreferences;
import com.eteks.sweethome3d.model.CatalogPieceOfFurniture;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.Room;
import com.eteks.sweethome3d.model.Wall;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * Automated Java validation tests for BMS metadata, AC/DC energy math,
 * alert deduplication/acknowledgment, automation rules, and Home integration.
 */
public class BmsTestSuite {
    private static int passed = 0;

    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError("FAILED: " + msg);
        passed++;
        System.out.println("PASS: " + msg);
    }

    public static void main(String[] args) {
        // 1. Metadata & "Not configured" power handling
        DeviceMetadata unconf = new DeviceMetadata("APP-1", "Mystery Load", DeviceCategory.APPLIANCE,
            PowerType.AC, 230.0, null, "AC Mains", "Living Room");
        check(!unconf.isPowerConfigured(), "Null rated power reports unconfigured");
        check("Not configured".equals(unconf.getRatedPowerDisplay()), "Displays 'Not configured'");

        // 2. Alert deduplication, acknowledge, and clearResolved preserving history
        AlertManager am = new AlertManager();
        am.raise("TEMP:1", 10.0, "Temp Sensor", "High temp", AlertRecord.Severity.WARNING, "28 C", "<= 26 C");
        am.raise("TEMP:1", 20.0, "Temp Sensor", "High temp", AlertRecord.Severity.WARNING, "29 C", "<= 26 C");
        check(am.getActiveAlerts().size() == 1, "Duplicate unresolved alert is suppressed");
        long aid = am.getActiveAlerts().get(0).id;
        am.acknowledgeById(aid);
        check(am.getActiveAlerts().get(0).acknowledged, "Alert acknowledged");
        am.resolve("TEMP:1");
        am.clearResolved();
        check(am.getActiveAlerts().isEmpty(), "Resolved alert cleared from active list");
        check(am.getEventHistory().size() == 1, "Event history preserved after clearResolved");

        // 3. Automation rules (occupancy lighting + off-delay, high temp -> HVAC)
        AutomationRuleEngine rules = new AutomationRuleEngine();
        DeviceMetadata led = new DeviceMetadata("LED-1", "Smart LED Actuator", DeviceCategory.ACTUATOR,
            PowerType.DC, 48.0, 18.0, "PoDL", "Room 1");
        led.actuatorType = "Lighting";
        led.operatingState = false;
        DeviceMetadata hvac = new DeviceMetadata("HVAC-1", "Smart HVAC Split Unit", DeviceCategory.ACTUATOR,
            PowerType.AC, 230.0, 850.0, "BACnet/IP", "Room 1");
        hvac.actuatorType = "HVAC";
        hvac.operatingState = false;

        rules.applyRulesForRoom("Room 1", true, 26.0, 100.0, 10.0,
            java.util.Arrays.asList(led, hvac));
        check(led.operatingState, "Occupancy + low lux turns ON LED");
        check(hvac.operatingState, "High temperature (>24C) turns ON HVAC");

        rules.applyRulesForRoom("Room 1", false, 20.0, 500.0, 35.0,
            java.util.Arrays.asList(led, hvac));
        check(!led.operatingState, "Unoccupied past delay turns OFF LED");
        check(!hvac.operatingState, "Low temp turns OFF HVAC");

        // 4. End-to-end BmsDataService integration with Sweet Home 3D Home
        Home home = new Home();
        home.addWall(new Wall(0f, 0f, 400f, 0f, 10f, 250f));
        home.addWall(new Wall(400f, 0f, 400f, 400f, 10f, 250f));
        home.addWall(new Wall(400f, 400f, 0f, 400f, 10f, 250f));
        home.addWall(new Wall(0f, 400f, 0f, 0f, 10f, 250f));
        Room r = new Room(new float[][]{{0f, 0f}, {400f, 0f}, {400f, 400f}, {0f, 400f}});
        r.setName("Test Lab");
        home.addRoom(r);

        home.addPieceOfFurniture(makeDummy("Temperature Sensor", 100f, 100f));
        home.addPieceOfFurniture(makeDummy("Smart LED Actuator", 200f, 200f));
        home.addPieceOfFurniture(makeDummy("Smart HVAC Split Unit", 250f, 150f));

        BmsDataService bms = new BmsDataService(home);
        check(bms.getDevices().size() == 3, "BmsDataService detects all 3 placed devices");
        bms.getRooms().get("Test Lab").occupied = true;
        bms.getRooms().get("Test Lab").indoorTempC = 28.0;
        bms.stepSimulation(3600.0); // 1 simulated hour
        check(bms.getTotalAcPowerW() == 850.0, "AC power = 850 W (HVAC)");
        check(bms.getTotalDcPowerW() > 0.0, "DC power > 0 W (Sensor + LED)");
        check(Math.abs(bms.getTotalAcEnergyKwh() - 0.850) < 1e-4, "1h AC energy = 0.850 kWh");
        check(bms.getAlertManager().countUnresolved(AlertRecord.Severity.WARNING) >= 1,
            "High temperature (>26C) triggers Warning alert");

        // 5. AC supply failure test
        bms.getRules().acSupplyAvailable = false;
        bms.stepSimulation(60.0);
        check(bms.getTotalAcPowerW() == 0.0, "AC power drops to 0 W on AC supply failure");
        check(bms.getSystemStatus() == BmsDataService.SystemStatus.CRITICAL,
            "AC supply failure sets SystemStatus to CRITICAL");

        // 6. Ceiling light detection, auto-sync on move, quick 3D control, and .jltf export
        bms.getRules().acSupplyAvailable = true;
        HomePieceOfFurniture spot = makeDummy("Smart LED Recessed Spot", 150f, 150f);
        spot.setHeight(2.5f);
        home.addPieceOfFurniture(spot);
        check(HomeModelExtractor.isSmartCeilingLight(spot), "Detects Smart LED Recessed Spot as ceiling light");
        check(Math.abs(spot.getElevation() - (250f - 2.5f)) < 0.5f,
            "Snaps newly placed Smart LED light flush to ceiling");

        DeviceMetadata spotMeta = bms.findDeviceForPiece(spot);
        check(spotMeta != null && "Lighting".equals(spotMeta.actuatorType),
            "findDeviceForPiece resolves 3D clicked ceiling light");

        bms.applyQuickDeviceControl(spotMeta, true, 50, true, false);
        check(spotMeta.operatingState && spotMeta.dimLevelPct == 50 && spotMeta.manualOverride,
            "Quick 3D control updates operatingState, dimLevelPct, and manualOverride");
        check(Math.abs(spotMeta.currentPowerW - 9.0) < 1e-4,
            "50% dimming on 18W LED yields 9.0W");

        spot.setX(222f);
        spot.setY(233f);
        DeviceMetadata spotAfterMove = bms.findDeviceForPiece(spot);
        check(spotAfterMove != null && Math.abs(spotAfterMove.xCm - 222f) < 0.1f,
            "Auto-sync updates device coordinates immediately on 3D/2D move");

        String jltfJson = JltfExporter.buildJson(bms);
        check(jltfJson.contains("\"format\": \"JLTF\""), "JLTF JSON contains format header");
        check(jltfJson.contains("\"rooms\": [") && jltfJson.contains("\"devices\": ["),
            "JLTF JSON contains rooms and devices");
        check(jltfJson.contains("Smart LED Recessed Spot"),
            "JLTF JSON includes newly added Smart LED Recessed Spot");

        try {
            File tmpJltf = Files.createTempFile("bms_test_export_", ".jltf").toFile();
            tmpJltf.deleteOnExit();
            JltfExporter.exportToFile(bms, tmpJltf);
            String diskJson = new String(Files.readAllBytes(tmpJltf.toPath()), StandardCharsets.UTF_8);
            check(tmpJltf.length() > 100 && diskJson.contains("\"Test Lab\""),
                "exportToFile writes valid .jltf file to disk");
        } catch (Exception ex) {
            throw new AssertionError("JLTF file export failed", ex);
        }

        bms.dispose();

        // 7. Hot-reload .sh3f catalog into live FurnitureCatalog without restarting
        File deployedSh3f = new File(System.getenv("APPDATA") + "\\eTeks\\Sweet Home 3D\\furniture\\SmartBuildingDevices.sh3f");
        if (deployedSh3f.isFile()) {
            DefaultUserPreferences prefs = new DefaultUserPreferences();
            SmartBuildingRuntime rt = new SmartBuildingRuntime(home, prefs, null);
            try {
                int reloaded = rt.reloadCatalog(deployedSh3f);
                check(reloaded == 13, "Hot-reload injects all 13 smart catalog items (including 4 ceiling lights)");
            } catch (Exception ex) {
                throw new AssertionError("Catalog hot-reload failed", ex);
            } finally {
                rt.dispose();
            }
        }

        System.out.println("ALL BMS TESTS PASSED: " + passed);
    }

    private static HomePieceOfFurniture makeDummy(String name, float x, float y) {
        CatalogPieceOfFurniture cat = new CatalogPieceOfFurniture(
            name, null, null, 20f, 20f, 20f, false, false);
        HomePieceOfFurniture hp = new HomePieceOfFurniture(cat);
        hp.setX(x);
        hp.setY(y);
        return hp;
    }
}
