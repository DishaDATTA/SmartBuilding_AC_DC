package com.esisar.smartbuilding;

import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.model.UserPreferences;
import com.eteks.sweethome3d.plugin.Plugin;
import com.eteks.sweethome3d.plugin.PluginAction;
import com.eteks.sweethome3d.viewcontroller.HomeController;

import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.Dimension;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Bootstrap entry point for the Smart Building AC/DC Simulation Sweet Home 3D plugin.
 * Loads SmartBuildingRuntime from SmartBuildingSim-impl.jar in memory (zero Windows file locks)
 * and automatically hot-reloads both Java classes and SmartBuildingDevices.sh3f when rebuilt.
 */
public class SmartBuildingPlugin extends Plugin {
    private static final String RUNTIME_CLASS = "com.esisar.smartbuilding.runtime.SmartBuildingRuntime";

    private Object runtimeInstance;
    private long lastImplModified = -1L;
    private long lastSh3fModified = -1L;
    private Timer hotReloadTimer;

    private static File getAppDataBaseDir() {
        String appData = System.getenv("APPDATA");
        return appData != null
            ? new File(appData, "eTeks\\Sweet Home 3D")
            : new File(System.getProperty("user.home"));
    }

    private static File getImplJarFile() {
        return new File(new File(getAppDataBaseDir(), "plugins"), "SmartBuildingSim-impl.jar");
    }

    private static File getSh3fFile() {
        return new File(new File(getAppDataBaseDir(), "furniture"), "SmartBuildingDevices.sh3f");
    }

    @Override
    public void init() {
        ensureRuntimeLoaded();
        startHotReloadWatcher();
    }

    @Override
    public void destroy() {
        if (hotReloadTimer != null) {
            hotReloadTimer.stop();
            hotReloadTimer = null;
        }
        disposeRuntime();
    }

    @Override
    public PluginAction[] getActions() {
        ensureRuntimeLoaded();
        startHotReloadWatcher();
        return new PluginAction[] {
            new DelegatingAction("Smart Building Dashboard", "openBmsDashboard"),
            new DelegatingAction("Smart Building: Sensor Dashboard", "openSensorDashboard"),
            new DelegatingAction("Smart Building: Inspect Model", "inspectModel"),
            new DelegatingAction("Smart Building: Generate Reference Apartment", "generateReferenceApartment"),
            new DelegatingAction("Smart Building: Export .jltf", "exportJltf"),
            new ReloadPluginAction()
        };
    }

    private synchronized void ensureRuntimeLoaded() {
        if (runtimeInstance == null) {
            try {
                reloadRuntimeAndCatalog(false, false);
            } catch (Throwable ex) {
                showError("Smart Building Plugin Load Error", ex);
            }
        }
    }

    private void startHotReloadWatcher() {
        if (hotReloadTimer != null) return;
        hotReloadTimer = new Timer(2000, e -> checkForUpdates());
        hotReloadTimer.start();
    }

    private void checkForUpdates() {
        invokeRuntimeMethod("ensure3DAttached");
        File implJar = getImplJarFile();
        File sh3f = getSh3fFile();

        long now = System.currentTimeMillis();
        boolean implChanged = implJar.isFile()
            && implJar.lastModified() > lastImplModified
            && (now - implJar.lastModified()) > 450;
        boolean sh3fChanged = sh3f.isFile()
            && sh3f.lastModified() > lastSh3fModified
            && (now - sh3f.lastModified()) > 450;

        if (implChanged) {
            try {
                reloadRuntimeAndCatalog(sh3f.isFile(), false);
            } catch (Throwable ignored) { }
        } else if (sh3fChanged) {
            try {
                reloadCatalogOnly();
            } catch (Throwable ignored) { }
        }
    }

    private synchronized int reloadRuntimeAndCatalog(boolean alsoReloadCatalog, boolean showDialog) throws Exception {
        disposeRuntime();

        File implJar = getImplJarFile();
        ClassLoader cl;
        if (implJar.isFile()) {
            cl = new InMemoryJarClassLoader(implJar, SmartBuildingPlugin.class.getClassLoader());
            lastImplModified = implJar.lastModified();
        } else {
            cl = SmartBuildingPlugin.class.getClassLoader();
        }

        Class<?> rtClass = Class.forName(RUNTIME_CLASS, true, cl);
        Constructor<?> ctor = rtClass.getConstructor(Home.class, UserPreferences.class, HomeController.class);
        runtimeInstance = ctor.newInstance(getHome(), getUserPreferences(), getHomeController());

        int catalogCount = 0;
        if (alsoReloadCatalog) {
            catalogCount = reloadCatalogOnly();
        } else {
            File sh3f = getSh3fFile();
            if (sh3f.isFile()) lastSh3fModified = sh3f.lastModified();
        }

        if (showDialog) {
            JOptionPane.showMessageDialog(null,
                "Plugin runtime reloaded successfully without restarting Sweet Home 3D.\n"
                    + "Smart Catalog devices synced: " + catalogCount,
                "Hot-Reload Complete", JOptionPane.INFORMATION_MESSAGE);
        }
        return catalogCount;
    }

    private synchronized int reloadCatalogOnly() throws Exception {
        ensureRuntimeLoaded();
        File sh3f = getSh3fFile();
        if (runtimeInstance == null || !sh3f.isFile()) return 0;
        Method m = runtimeInstance.getClass().getMethod("reloadCatalog", File.class);
        Object res = m.invoke(runtimeInstance, sh3f);
        lastSh3fModified = sh3f.lastModified();
        return (res instanceof Number) ? ((Number) res).intValue() : 0;
    }

    private synchronized void disposeRuntime() {
        if (runtimeInstance != null) {
            try {
                Method m = runtimeInstance.getClass().getMethod("dispose");
                m.invoke(runtimeInstance);
            } catch (Throwable ignored) { }
            runtimeInstance = null;
        }
    }

    private void invokeRuntimeMethod(String methodName) {
        try {
            ensureRuntimeLoaded();
            if (runtimeInstance != null) {
                Method m = runtimeInstance.getClass().getMethod(methodName);
                m.invoke(runtimeInstance);
            }
        } catch (Throwable ex) {
            showError("Plugin Action Error (" + methodName + ")", ex);
        }
    }

    private static void showError(String title, Throwable ex) {
        Throwable root = ex.getCause() != null ? ex.getCause() : ex;
        StringWriter sw = new StringWriter();
        root.printStackTrace(new PrintWriter(sw));
        JTextArea ta = new JTextArea(sw.toString());
        ta.setEditable(false);
        JScrollPane sp = new JScrollPane(ta);
        sp.setPreferredSize(new Dimension(560, 320));
        SwingUtilities.invokeLater(() ->
            JOptionPane.showMessageDialog(null, sp, title, JOptionPane.ERROR_MESSAGE));
    }

    private class DelegatingAction extends PluginAction {
        private final String methodName;

        DelegatingAction(String label, String methodName) {
            this.methodName = methodName;
            putPropertyValue(Property.NAME, label);
            putPropertyValue(Property.MENU, "Tools");
            setEnabled(true);
        }

        @Override
        public void execute() {
            invokeRuntimeMethod(methodName);
        }
    }

    private class ReloadPluginAction extends PluginAction {
        ReloadPluginAction() {
            putPropertyValue(Property.NAME, "Smart Building: Reload Plugin & Catalog");
            putPropertyValue(Property.MENU, "Tools");
            setEnabled(true);
        }

        @Override
        public void execute() {
            try {
                reloadRuntimeAndCatalog(true, true);
            } catch (Throwable ex) {
                showError("Reload Error", ex);
            }
        }
    }

    /**
     * Reads all classes from SmartBuildingSim-impl.jar into memory so Windows never locks the JAR file.
     */
    private static class InMemoryJarClassLoader extends ClassLoader {
        private final Map<String, byte[]> classBytes = new HashMap<>();

        InMemoryJarClassLoader(File jarFile, ClassLoader parent) throws IOException {
            super(parent);
            byte[] buf = new byte[8192];
            try (ZipInputStream zis = new ZipInputStream(new FileInputStream(jarFile))) {
                ZipEntry entry;
                while ((entry = zis.getNextEntry()) != null) {
                    if (!entry.isDirectory() && entry.getName().endsWith(".class")) {
                        ByteArrayOutputStream baos = new ByteArrayOutputStream();
                        int n;
                        while ((n = zis.read(buf)) > 0) {
                            baos.write(buf, 0, n);
                        }
                        String className = entry.getName()
                            .substring(0, entry.getName().length() - 6)
                            .replace('/', '.');
                        classBytes.put(className, baos.toByteArray());
                    }
                    zis.closeEntry();
                }
            }
        }

        @Override
        protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
            synchronized (getClassLoadingLock(name)) {
                Class<?> c = findLoadedClass(name);
                if (c == null) {
                    boolean isBootstrap = name.equals("com.esisar.smartbuilding.SmartBuildingPlugin")
                        || name.startsWith("com.esisar.smartbuilding.SmartBuildingPlugin$");
                    if (!isBootstrap && classBytes.containsKey(name)) {
                        byte[] bytes = classBytes.get(name);
                        c = defineClass(name, bytes, 0, bytes.length);
                    } else {
                        c = super.loadClass(name, false);
                    }
                }
                if (resolve) resolveClass(c);
                return c;
            }
        }
    }
}
