package com.esisar.smartbuilding;

import com.esisar.smartbuilding.bms.BmsDataService;
import com.esisar.smartbuilding.bms.ui.BmsDashboardFrame;
import com.eteks.sweethome3d.model.Home;
import com.eteks.sweethome3d.plugin.PluginAction;

import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import java.awt.Dimension;
import java.io.PrintWriter;
import java.io.StringWriter;

/**
 * Opens the full 6-tab Smart Building Monitoring Dashboard (BMS).
 */
public class OpenBmsDashboardAction extends PluginAction {
    private final Home home;
    private final BmsDataService sharedBms;
    private BmsDashboardFrame bmsFrame;

    public OpenBmsDashboardAction(Home home) {
        this(home, null);
    }

    public OpenBmsDashboardAction(Home home, BmsDataService sharedBms) {
        this.home = home;
        this.sharedBms = sharedBms;
        putPropertyValue(Property.NAME, "Smart Building Dashboard");
        putPropertyValue(Property.MENU, "Tools");
        setEnabled(true);
    }

    @Override
    public void execute() {
        try {
            if (bmsFrame == null || !bmsFrame.isDisplayable()) {
                bmsFrame = sharedBms != null
                    ? new BmsDashboardFrame(sharedBms)
                    : new BmsDashboardFrame(home);
                bmsFrame.setLocationRelativeTo(null);
            }
            bmsFrame.setVisible(true);
            bmsFrame.toFront();
            bmsFrame.requestFocus();
        } catch (Throwable ex) {
            StringWriter sw = new StringWriter();
            ex.printStackTrace(new PrintWriter(sw));
            JTextArea ta = new JTextArea(sw.toString());
            ta.setEditable(false);
            JScrollPane sp = new JScrollPane(ta);
            sp.setPreferredSize(new Dimension(560, 320));
            JOptionPane.showMessageDialog(null, sp, "BMS Dashboard Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    public void disposeFrame() {
        if (bmsFrame != null) {
            bmsFrame.dispose();
            bmsFrame = null;
        }
    }
}
