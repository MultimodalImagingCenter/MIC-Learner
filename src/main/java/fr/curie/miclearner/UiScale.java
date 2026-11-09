package fr.curie.miclearner;

import ij.Prefs;

import javax.swing.*;
import javax.swing.plaf.UIResource;
import java.awt.*;

/**
 * UI scale (zoom level) of the whole plugin window, stored in the ImageJ preferences.
 */
public class UiScale {

    public static final String PREF_UI_SCALE_KEY = "miclearner.uiscale";
    public static final double DEFAULT_UI_SCALE = 1;
    public static final double MIN_UI_SCALE = 0.25;
    public static final double MAX_UI_SCALE = 4.0;

    private static double current = load();

    private UiScale() {}

    /** Reads the scale stored in the ImageJ preferences, clamped to the allowed range. */
    private static double load() {
        return clamp(Prefs.get(PREF_UI_SCALE_KEY, DEFAULT_UI_SCALE));
    }

    private static double clamp(double scale) {
        if (Double.isNaN(scale)) return DEFAULT_UI_SCALE;
        return Math.max(MIN_UI_SCALE, Math.min(MAX_UI_SCALE, scale));
    }

    /** Returns the scale used by the components currently built. */
    public static double get() {
        return current;
    }

    /** Saves {@code scale} in the ImageJ preferences; it applies to the windows built afterwards. */
    public static void set(double scale) {
        current = clamp(scale);
        Prefs.set(PREF_UI_SCALE_KEY, current);
    }

    /** Creates a font whose size is scaled by the current scale. */
    public static Font font(String name, int style, int size) {
        return new Font(name, style, size).deriveFont((float) (size * current));
    }

    /** Scales a pixel dimension (width, height, margin, ...) by the current scale. */
    public static int scaled(int pixels) {
        return (int) Math.round(pixels * current);
    }

    /**
     * Recursively scales the fonts of {@code comp}'s subtree, and
     * the checkbox / radio button icons. Fonts set explicitly (with {@link #font}) are left as is.
     */
    public static void rescaleFonts(Component comp) {
        if (current == 1) return;

        Font font = comp.getFont();
        if (font instanceof UIResource) comp.setFont(font.deriveFont((float) (font.getSize2D() * current)));

        if (comp instanceof AbstractButton && ((AbstractButton) comp).getIcon() == null) {
            String iconKey = comp instanceof JCheckBox ? "CheckBox.icon"
                    : comp instanceof JRadioButton ? "RadioButton.icon" : null;
            Icon icon = iconKey == null ? null : UIManager.getIcon(iconKey);
            if (icon != null) ((AbstractButton) comp).setIcon(scaledIcon(icon, current));
        }

        // menu items are not children of their menu, but of its popup
        if (comp instanceof JMenu) {
            for (Component child : ((JMenu) comp).getMenuComponents()) rescaleFonts(child);
        }
        if (comp instanceof Container) {
            for (Component child : ((Container) comp).getComponents()) rescaleFonts(child);
        }
    }

    /** Wraps {@code icon}, painting it scaled by {@code scale} */
    private static Icon scaledIcon(Icon icon, double scale) {
        int w = (int) Math.round(icon.getIconWidth() * scale);
        int h = (int) Math.round(icon.getIconHeight() * scale);
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.translate(x, y);
                g2.scale((double) w / icon.getIconWidth(), (double) h / icon.getIconHeight());
                icon.paintIcon(c, g2, 0, 0);
                g2.dispose();
            }
            @Override public int getIconWidth() {return w;}
            @Override public int getIconHeight() {return h;}
        };
    }
}