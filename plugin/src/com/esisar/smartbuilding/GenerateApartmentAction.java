package com.esisar.smartbuilding;

import com.eteks.sweethome3d.model.CatalogPieceOfFurniture;
import com.eteks.sweethome3d.model.Compass;
import com.eteks.sweethome3d.model.DoorOrWindow;
import com.eteks.sweethome3d.model.FurnitureCategory;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomeDoorOrWindow;
import com.eteks.sweethome3d.model.HomeLight;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.Light;
import com.eteks.sweethome3d.model.Room;
import com.eteks.sweethome3d.model.UserPreferences;
import com.eteks.sweethome3d.model.Wall;
import com.eteks.sweethome3d.plugin.PluginAction;

import javax.swing.JOptionPane;
import java.util.List;

/**
 * Generates the reference 71.5 m^2 5-room residential smart-building model
 * (Living Room, Kitchen, Bedroom 1, Bedroom 2, Bathroom) with walls, doors,
 * windows, lights, and appliances/furniture.
 */
public class GenerateApartmentAction extends PluginAction {
    private final Home home;
    private final UserPreferences preferences;

    public GenerateApartmentAction(Home home, UserPreferences preferences) {
        this.home = home;
        this.preferences = preferences;
        putPropertyValue(Property.NAME, "Smart Building: Generate Reference Apartment");
        putPropertyValue(Property.MENU, "Tools");
        setEnabled(true);
    }

    @Override
    public void execute() {
        if (!home.getWalls().isEmpty() || !home.getRooms().isEmpty()) {
            int choice = JOptionPane.showConfirmDialog(
                null,
                "The current home is not empty. Generate the reference apartment anyway?\n"
                    + "(Tip: Use File -> New first for a clean model.)",
                "Generate Reference Apartment",
                JOptionPane.YES_NO_OPTION
            );
            if (choice != JOptionPane.YES_OPTION) {
                return;
            }
        }

        float wallHeight = 260f; // 2.60 m
        float extThick = 25f;    // 0.25 m exterior wall
        float intThick = 12f;    // 0.12 m interior partition

        // 1. Exterior perimeter walls (1100 cm x 650 cm)
        home.addWall(new Wall(0f, 0f, 1100f, 0f, extThick, wallHeight));       // North
        home.addWall(new Wall(1100f, 0f, 1100f, 650f, extThick, wallHeight));  // East
        home.addWall(new Wall(1100f, 650f, 0f, 650f, extThick, wallHeight));   // South
        home.addWall(new Wall(0f, 650f, 0f, 0f, extThick, wallHeight));        // West

        // 2. Interior partition walls
        home.addWall(new Wall(0f, 350f, 1100f, 350f, intThick, wallHeight));   // Horizontal divider
        home.addWall(new Wall(400f, 0f, 400f, 350f, intThick, wallHeight));    // Bed1 | Bed2
        home.addWall(new Wall(750f, 0f, 750f, 350f, intThick, wallHeight));    // Bed2 | Kitchen
        home.addWall(new Wall(250f, 350f, 250f, 650f, intThick, wallHeight));  // Bath | Living

        // 3. Five rooms
        addRoom("Bedroom 1", 200f, 175f, new float[][]{{0f, 0f}, {400f, 0f}, {400f, 350f}, {0f, 350f}});
        addRoom("Bedroom 2", 575f, 175f, new float[][]{{400f, 0f}, {750f, 0f}, {750f, 350f}, {400f, 350f}});
        addRoom("Kitchen", 925f, 175f, new float[][]{{750f, 0f}, {1100f, 0f}, {1100f, 350f}, {750f, 350f}});
        addRoom("Bathroom", 125f, 500f, new float[][]{{0f, 350f}, {250f, 350f}, {250f, 650f}, {0f, 650f}});
        addRoom("Living Room", 675f, 500f, new float[][]{{250f, 350f}, {1100f, 350f}, {1100f, 650f}, {250f, 650f}});

        // 4. Doors and Windows from catalog
        DoorOrWindow doorTemplate = findDoorOrWindow("door");
        DoorOrWindow windowTemplate = findDoorOrWindow("window");

        if (doorTemplate != null) {
            placeDoorOrWindow(doorTemplate, "Door_Entrance", 320f, 650f, 0f, 0f);
            placeDoorOrWindow(doorTemplate, "Door_Bath", 250f, 500f, (float) (Math.PI / 2.0), 0f);
            placeDoorOrWindow(doorTemplate, "Door_Bed1", 325f, 350f, 0f, 0f);
            placeDoorOrWindow(doorTemplate, "Door_Bed2", 575f, 350f, 0f, 0f);
            placeDoorOrWindow(doorTemplate, "Door_Kitchen", 925f, 350f, 0f, 0f);
        }

        if (windowTemplate != null) {
            placeDoorOrWindow(windowTemplate, "Window_Living_S1", 550f, 650f, 0f, 90f);
            placeDoorOrWindow(windowTemplate, "Window_Living_S2", 850f, 650f, 0f, 90f);
            placeDoorOrWindow(windowTemplate, "Window_Kitchen_E1", 1100f, 175f, (float) (Math.PI / 2.0), 90f);
            placeDoorOrWindow(windowTemplate, "Window_Bed1_N1", 200f, 0f, (float) Math.PI, 90f);
            placeDoorOrWindow(windowTemplate, "Window_Bed2_N1", 575f, 0f, (float) Math.PI, 90f);
            placeDoorOrWindow(windowTemplate, "Window_Bath_W1", 0f, 500f, (float) (-Math.PI / 2.0), 120f);
        }

        // 5. Ceiling Lighting fixtures (different Smart LED types, unified color, reduced height, flush on ceiling)
        placeCeilingLight(wallHeight, "esisar#act_led", "Light_Living_Panel", 675f, 500f, 0.5f);
        placeCeilingLight(wallHeight, "esisar#act_led_linear", "Light_Kitchen_Linear", 925f, 175f, 0.5f);
        placeCeilingLight(wallHeight, "esisar#act_led_round", "Light_Bed1_Plafond", 200f, 175f, 0.0f);
        placeCeilingLight(wallHeight, "esisar#act_led_round", "Light_Bed2_Plafond", 575f, 175f, 0.0f);
        placeCeilingLight(wallHeight, "esisar#act_led_spot", "Light_Bath_Spot", 125f, 500f, 0.0f);

        // 6. Key furniture & electrical appliances
        placeCatalogMatch("sofa", "Sofa_Living", 675f, 440f, 0f);
        placeCatalogMatch("tv", "TV_Living", 675f, 610f, (float) Math.PI);
        placeCatalogMatch("fridge", "Fridge_Kitchen", 1040f, 60f, 0f);
        placeCatalogMatch("bed", "Bed_1", 150f, 140f, 0f);
        placeCatalogMatch("bed", "Bed_2", 575f, 140f, 0f);
        placeCatalogMatch("desk", "Desk_PC_Bed2", 680f, 260f, (float) (-Math.PI / 2.0));

        // Ensure North is up (-Y)
        Compass compass = home.getCompass();
        if (compass != null) {
            compass.setNorthDirection(0f);
        }

        JOptionPane.showMessageDialog(
            null,
            "Reference 5-room Smart Building apartment generated (71.50 m^2).\n"
                + "Save it as:\n"
                + "SmartBuilding_AC_DC\\sweethome3d\\models\\Smart_Building_Model.sh3d",
            "Reference Apartment Generated",
            JOptionPane.INFORMATION_MESSAGE
        );
    }

    private void addRoom(String name, float xCenter, float yCenter, float[][] points) {
        Room room = new Room(points);
        room.setName(name);
        room.setAreaVisible(true);
        room.setNameXOffset(0f);
        room.setNameYOffset(-15f);
        home.addRoom(room);
    }

    private void placeDoorOrWindow(DoorOrWindow template, String name, float x, float y, float angle, float elevation) {
        HomeDoorOrWindow item = new HomeDoorOrWindow(template);
        item.setName(name);
        item.setX(x);
        item.setY(y);
        item.setAngle(angle);
        item.setElevation(elevation);
        item.setBoundToWall(true);
        home.addPieceOfFurniture(item);
    }

    private void placeCeilingLight(float wallHeight, String catalogId, String name, float x, float y, float power) {
        Light template = findLightByCatalogId(catalogId);
        if (template == null) {
            template = findLight();
        }
        if (template == null) return;
        float heightCm = template.getHeight() > 0f ? template.getHeight() : 3.5f;
        float ceilingElev = Math.max(0f, wallHeight - heightCm);
        placeLight(template, name, x, y, ceilingElev, power);
    }

    private void placeLight(Light template, String name, float x, float y, float elevation, float power) {
        HomeLight light = new HomeLight(template);
        light.setName(name);
        light.setX(x);
        light.setY(y);
        light.setElevation(elevation);
        light.setPower(power);
        home.addPieceOfFurniture(light);
    }

    private void placeCatalogMatch(String keyword, String customName, float x, float y, float angle) {
        CatalogPieceOfFurniture match = findCatalogPiece(keyword);
        if (match == null) {
            return;
        }
        HomePieceOfFurniture piece = new HomePieceOfFurniture(match);
        piece.setName(customName);
        piece.setX(x);
        piece.setY(y);
        piece.setAngle(angle);
        home.addPieceOfFurniture(piece);
    }

    private DoorOrWindow findDoorOrWindow(String keyword) {
        String lower = keyword.toLowerCase();
        for (FurnitureCategory cat : preferences.getFurnitureCatalog().getCategories()) {
            for (CatalogPieceOfFurniture piece : cat.getFurniture()) {
                if (piece instanceof DoorOrWindow && piece.getName().toLowerCase().contains(lower)) {
                    return (DoorOrWindow) piece;
                }
            }
        }
        for (FurnitureCategory cat : preferences.getFurnitureCatalog().getCategories()) {
            for (CatalogPieceOfFurniture piece : cat.getFurniture()) {
                if (piece instanceof DoorOrWindow) {
                    return (DoorOrWindow) piece;
                }
            }
        }
        return null;
    }

    private Light findLightByCatalogId(String catalogId) {
        if (preferences == null || catalogId == null) return null;
        for (FurnitureCategory cat : preferences.getFurnitureCatalog().getCategories()) {
            for (CatalogPieceOfFurniture piece : cat.getFurniture()) {
                if (piece instanceof Light && catalogId.equalsIgnoreCase(piece.getId())) {
                    return (Light) piece;
                }
            }
        }
        return null;
    }

    private Light findLight() {
        for (FurnitureCategory cat : preferences.getFurnitureCatalog().getCategories()) {
            for (CatalogPieceOfFurniture piece : cat.getFurniture()) {
                if (piece instanceof Light) {
                    return (Light) piece;
                }
            }
        }
        return null;
    }

    private CatalogPieceOfFurniture findCatalogPiece(String keyword) {
        String lower = keyword.toLowerCase();
        for (FurnitureCategory cat : preferences.getFurnitureCatalog().getCategories()) {
            for (CatalogPieceOfFurniture piece : cat.getFurniture()) {
                if (!(piece instanceof DoorOrWindow) && !(piece instanceof Light)
                        && piece.getName().toLowerCase().contains(lower)) {
                    return piece;
                }
            }
        }
        return null;
    }
}
