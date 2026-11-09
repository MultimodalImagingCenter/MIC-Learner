package fr.curie.miclearner;

import ij.WindowManager;
import ij.plugin.PlugIn;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

/**
 * ImageJ entry point of the MIC-Learner plugin.
 * Opens the main window, or brings it to the front if it is already open.
 */
public class MicLearner_Plugin implements PlugIn {

    // the window currently open, only accessed from the Swing event thread
    private static MainApplication_Frame instance;

    @Override
    public void run(String arg) {
        // build and show the Swing UI on the event dispatch thread
        SwingUtilities.invokeLater(() -> {
            if (instance != null) {
                instance.setState(JFrame.NORMAL);
                instance.toFront();
                return;
            }

            open(null);
        });
    }

    /**
     * Closes the main window and opens a new one at the same place,
     *  Must be called from the Swing event thread.
     */
    public static void reopen() {
        Point location = null;
        if (instance != null) {
            location = instance.getLocation();
            instance.dispose();
        }
        open(location);
    }

    private static void open(Point location) {
        MainApplication_Frame frame = new MainApplication_Frame();
        if (location != null) frame.setLocation(location);
        instance = frame;
        // register the window so it appears in ImageJ's Window menu
        WindowManager.addWindow(frame);

        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                WindowManager.removeWindow(frame);
                // the window may already have been replaced by a new one
                if (instance == frame) instance = null;
            }
        });
    }
}