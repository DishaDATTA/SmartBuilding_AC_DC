package com.esisar.smartbuilding.bms.ui;

import com.esisar.smartbuilding.bms.BmsDataService;
import com.esisar.smartbuilding.bms.DeviceMetadata;
import com.eteks.sweethome3d.model.HomePieceOfFurniture;
import com.eteks.sweethome3d.model.Selectable;
import com.eteks.sweethome3d.swing.HomeComponent3D;
import com.eteks.sweethome3d.viewcontroller.HomeController;
import com.eteks.sweethome3d.viewcontroller.View;

import javax.swing.SwingUtilities;
import java.awt.Point;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Attaches a non-intrusive click listener to Sweet Home 3D's HomeComponent3D
 * so clicking any Smart Sensor, Actuator, or Appliance opens a live control popup.
 */
public class View3DInteractionHandler {
    private final BmsDataService bms;
    private final HomeController homeController;
    private final Runnable onOpenDashboard;

    private HomeComponent3D attachedView;
    private MouseAdapter mouseListener;
    private DeviceQuickPopupDialog activePopup;

    public View3DInteractionHandler(BmsDataService bms, HomeController homeController, Runnable onOpenDashboard) {
        this.bms = bms;
        this.homeController = homeController;
        this.onOpenDashboard = onOpenDashboard;
    }

    public void attach() {
        if (homeController == null || homeController.getHomeController3D() == null) return;
        View view = homeController.getHomeController3D().getView();
        if (!(view instanceof HomeComponent3D)) return;
        HomeComponent3D comp3d = (HomeComponent3D) view;
        if (comp3d == attachedView) return;

        detach();
        this.attachedView = comp3d;
        this.mouseListener = new MouseAdapter() {
            private int pressX;
            private int pressY;

            @Override
            public void mousePressed(MouseEvent e) {
                pressX = e.getX();
                pressY = e.getY();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (!SwingUtilities.isLeftMouseButton(e)) return;
                if (Math.hypot(e.getX() - pressX, e.getY() - pressY) > 5.0) return;
                handlePick(comp3d, e);
            }
        };
        comp3d.addMouseListener(mouseListener);
    }

    private void handlePick(HomeComponent3D comp3d, MouseEvent e) {
        Selectable hit = comp3d.getClosestSelectableItemAt(e.getX(), e.getY());
        if (!(hit instanceof HomePieceOfFurniture)) return;

        HomePieceOfFurniture piece = (HomePieceOfFurniture) hit;
        DeviceMetadata dev = bms.findDeviceForPiece(piece);
        if (dev == null) return;

        Point screenPt = e.getLocationOnScreen();
        Window owner = SwingUtilities.getWindowAncestor(comp3d);
        if (activePopup != null && activePopup.isDisplayable()) {
            activePopup.setTargetDevice(dev, screenPt);
            activePopup.setVisible(true);
            activePopup.toFront();
        } else {
            activePopup = new DeviceQuickPopupDialog(owner, bms, dev, screenPt, onOpenDashboard);
            activePopup.setVisible(true);
        }
    }

    public void detach() {
        if (attachedView != null && mouseListener != null) {
            attachedView.removeMouseListener(mouseListener);
        }
        attachedView = null;
        mouseListener = null;
    }

    public void dispose() {
        detach();
        if (activePopup != null) {
            activePopup.dispose();
            activePopup = null;
        }
    }
}
