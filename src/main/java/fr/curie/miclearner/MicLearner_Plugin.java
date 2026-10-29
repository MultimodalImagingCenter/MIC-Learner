package fr.curie.miclearner;

import ij.WindowManager;
import ij.plugin.PlugIn;

import javax.swing.*;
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

            instance = new MainApplication_Frame();
            // register the window so it appears in ImageJ's Window menu
            WindowManager.addWindow(instance);

            instance.addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosed(WindowEvent e) {
                    WindowManager.removeWindow(instance);
                    instance = null;
                }
            });
        });
    }
}