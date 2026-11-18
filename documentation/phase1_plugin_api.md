# Phase 1: Sweet Home 3D Java Architecture & Plugin API Investigation

## 1. Sweet Home 3D Java Architecture
Sweet Home 3D (v7.5) is a Java Swing + Java 3D desktop application structured around an MVC architecture (`com.eteks.sweethome3d.*`):
- **Model (`com.eteks.sweethome3d.model`)**: `Home`, `Room`, `Wall`, `HomePieceOfFurniture`, `HomeDoorOrWindow`, `HomeLight`, `Level`, `Catalog`, `UserPreferences`.
- **View / Controller (`com.eteks.sweethome3d.viewcontroller`, `com.eteks.sweethome3d.swing`)**: `HomeController`, `PlanController`, `HomeView`, `HomePane`.
- **Plugin API (`com.eteks.sweethome3d.plugin`)**: `Plugin`, `PluginAction`, `PluginManager`.

## 2. Official Plugin API & Loading Mechanism
- A plugin is a standard JAR archive renamed to `.sh3p`.
- It must contain `ApplicationPlugin.properties` at the archive root specifying `name`, `class`, `description`, `version`, `license`, `provider`, `applicationMinimumVersion`, and `javaMinimumVersion`.
- On Windows, Sweet Home 3D loads `.sh3p` files from `%APPDATA%\eTeks\Sweet Home 3D\plugins\` (e.g., `C:\Users\KIIT\AppData\Roaming\eTeks\Sweet Home 3D\plugins\`).
- `PluginManager` instantiates the `Plugin` subclass for each open `Home` and calls `getActions()` to register `PluginAction` entries into menus/toolbars (e.g., `Property.MENU = "Tools"`).

## 3. Accessing Building Geometry & Entities
- **Home**: `getHome()` provides the live `Home` instance.
- **Rooms**: `home.getRooms()` returns `List<Room>`. Each `Room` exposes `getName()`, `getArea()` (in cm²), `getPoints()` (2D polygon vertices in cm), and `containsPoint(x, y, margin)`.
- **Walls**: `home.getWalls()` returns `List<Wall>`. Each `Wall` exposes `getXStart()`, `getYStart()`, `getXEnd()`, `getYEnd()`, `getLength()`, `getThickness()`, and `getHeight()` (all in cm).
- **Furniture, Doors, Windows, Lights**: `home.getFurniture()` returns `List<HomePieceOfFurniture>`.
  - `HomeDoorOrWindow` (subclass / `isDoorOrWindow()`): exposes `getX()`, `getY()`, `getElevation()`, `getWidth()`, `getDepth()`, `getHeight()`, `getAngle()`, `isBoundToWall()`.
  - `HomeLight` (subclass): exposes `getPower()` (0.0–1.0 normalized dimmer power in SH3D) and `getLightSources()`.
- **Coordinate System**: Sweet Home 3D uses **centimeters (cm)** for all 2D/3D spatial coordinates (`100 cm = 1 m`, `10,000 cm² = 1 m²`), with `+X` right, `+Y` down on the 2D plan, and `Elevation` (`Z`) upward from the floor.

## 4. Detecting Model Changes & Dynamic Updates
- `home.addRoomsListener(CollectionListener<Room>)`
- `home.addWallsListener(CollectionListener<Wall>)`
- `home.addFurnitureListener(CollectionListener<HomePieceOfFurniture>)`
- Individual `Room`, `Wall`, and `HomePieceOfFurniture` instances support `addPropertyChangeListener(PropertyChangeListener)` to detect moves, resizes, name edits, or light power changes.

## 5. Custom UI, Sensor Objects, and API Limitations
- **Custom UI**: Plugins can open non-modal `JFrame` / `JDialog` Swing windows (e.g., the Sensor Dashboard & Simulation Controls) and drive periodic simulation steps via `javax.swing.Timer` on the EDT or a background worker marshalling UI updates to the EDT.
- **3D/2D Sensor Markers**: Sweet Home 3D's plugin API does not expose a direct scene-graph hook for arbitrary custom Java 3D nodes, **but** we can represent virtual sensors in both 2D and 3D using `HomePieceOfFurniture` objects (e.g., small color-coded boxes/spheres imported or cloned from catalog pieces with distinct names like `[SENSOR:LUX] Living Room`), which automatically render in the 2D plan and 3D view and can be moved by the user!
- **API Limitations & Design Decision**:
  1. Sweet Home 3D has **no built-in daylighting, thermal, humidity, or electrical distribution physics engine**.
  2. Therefore, we adopt a **hybrid architecture**:
     - **External Java Plugin (`.sh3p`)** inside Sweet Home 3D for geometry extraction, interactive sensor placement, real-time environmental/sensor simulation (`lux`, `°C`, `% RH`, `occupancy`, `W`), live Swing dashboard, and CSV export.
     - **Python Analysis Pipeline (`simulation/` + `plots/`)** consuming the exported CSV load profiles and running detailed AC vs. DC distribution comparisons and generating publication-ready plots.
