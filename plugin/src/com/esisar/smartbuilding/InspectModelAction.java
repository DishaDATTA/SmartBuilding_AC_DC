package com.esisar.smartbuilding;

import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.HomeDoorOrWindow;
import com.eteks.sweethome3d.model.HomeLight;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.Room;
import com.eteks.sweethome3d.model.Wall;
import com.eteks.sweethome3d.plugin.PluginAction;

import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import java.awt.Dimension;
import java.util.List;

/**
 * Minimal Phase 1 action that inspects the active Sweet Home 3D Home model
 * and reports rooms, walls, doors/windows, lights, and furniture in metric units.
 */
public class InspectModelAction extends PluginAction {
    private final Home home;

    public InspectModelAction(Home home) {
        this.home = home;
        putPropertyValue(Property.NAME, "Smart Building: Inspect Model");
        putPropertyValue(Property.MENU, "Tools");
        setEnabled(true);
    }

    @Override
    public void execute() {
        StringBuilder sb = new StringBuilder();
        sb.append("=== Smart Building Model Inspection ===\n\n");

        List<Room> rooms = home.getRooms();
        sb.append("Rooms (").append(rooms.size()).append("):\n");
        for (Room room : rooms) {
            String name = room.getName() != null ? room.getName() : "(Unnamed Room)";
            double areaM2 = room.getArea() / 10000.0; // cm^2 -> m^2
            sb.append(String.format("  - %s | Area: %.2f m^2\n", name, areaM2));
        }

        sb.append("\nWalls (").append(home.getWalls().size()).append("):\n");
        for (Wall wall : home.getWalls()) {
            double lenM = wall.getLength() / 100.0;
            double heightM = (wall.getHeight() != null ? wall.getHeight() : home.getWallHeight()) / 100.0;
            sb.append(String.format("  - Length: %.2f m, Height: %.2f m\n", lenM, heightM));
        }

        int doorsWindows = 0;
        int lights = 0;
        int otherFurniture = 0;
        for (HomePieceOfFurniture piece : home.getFurniture()) {
            if (piece instanceof HomeDoorOrWindow || piece.isDoorOrWindow()) {
                doorsWindows++;
            } else if (piece instanceof HomeLight) {
                lights++;
            } else {
                otherFurniture++;
            }
        }

        sb.append("\nFurniture Summary:\n");
        sb.append("  - Doors & Windows: ").append(doorsWindows).append("\n");
        sb.append("  - Lights: ").append(lights).append("\n");
        sb.append("  - Other Furniture / Appliances: ").append(otherFurniture).append("\n");

        JTextArea textArea = new JTextArea(sb.toString());
        textArea.setEditable(false);
        JScrollPane scrollPane = new JScrollPane(textArea);
        scrollPane.setPreferredSize(new Dimension(480, 320));
        JOptionPane.showMessageDialog(null, scrollPane, "Smart Building Model Inspector", JOptionPane.INFORMATION_MESSAGE);
    }
}
