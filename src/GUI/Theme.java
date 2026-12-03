import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.RenderingHints;
import java.util.Locale;
import javax.swing.UIManager;
import javax.swing.plaf.ColorUIResource;
import javax.swing.plaf.FontUIResource;

/**
 * Colours, fonts and number formats for the whole GUI, kept in one place so
 * every screen looks the same. Change a colour here and it changes everywhere.
 *
 * Owner: Rinn (Interface and Quality Developer), Group 6.
 */
public final class Theme {

    // ---- brand colours (indigo and violet) ----
    public static final Color INDIGO_950 = new Color(0x17153B);
    public static final Color INDIGO_900 = new Color(0x1E1B4B);
    public static final Color INDIGO_800 = new Color(0x312E81);
    public static final Color INDIGO_700 = new Color(0x4338CA);
    public static final Color INDIGO_600 = new Color(0x4F46E5);
    public static final Color INDIGO_500 = new Color(0x6366F1);
    public static final Color INDIGO_300 = new Color(0xA5B4FC);
    public static final Color INDIGO_100 = new Color(0xE0E7FF);
    public static final Color INDIGO_50 = new Color(0xEEF2FF);
    public static final Color VIOLET_700 = new Color(0x6D28D9);
    public static final Color VIOLET_600 = new Color(0x7C3AED);
    public static final Color VIOLET_100 = new Color(0xEDE9FE);
    public static final Color GOLD = new Color(0xF5C451);

    // ---- page colours ----
    public static final Color BG = new Color(0xF4F6FB);
    public static final Color CARD = Color.WHITE;
    public static final Color SOFT = new Color(0xF8FAFC);
    public static final Color BORDER = new Color(0xE2E8F0);
    public static final Color TEXT = new Color(0x0F172A);
    public static final Color TEXT_2 = new Color(0x475569);
    public static final Color MUTED = new Color(0x94A3B8);

    // ---- meaning colours (text colour and a light background to go with it) ----
    public static final Color GREEN = new Color(0x047857);
    public static final Color GREEN_BG = new Color(0xD1FAE5);
    public static final Color RED = new Color(0xDC2626);
    public static final Color RED_BG = new Color(0xFEE2E2);
    public static final Color AMBER = new Color(0xB45309);
    public static final Color AMBER_BG = new Color(0xFEF3C7);
    public static final Color BLUE = new Color(0x0369A1);
    public static final Color BLUE_BG = new Color(0xE0F2FE);

    /** Colours for the letter circles (avatars); one is picked from the person's name. */
    private static final Color[] AVATAR_COLOURS = {
        new Color(0x4F46E5), new Color(0x7C3AED), new Color(0xDB2777), new Color(0xEA580C),
        new Color(0x059669), new Color(0x0284C7), new Color(0xCA8A04), new Color(0x475569)
    };

    /** The font family used everywhere: the first nice one this computer has. */
    public static final String FONT_FAMILY = pickFontFamily();

    /** No objects are made from this class: it only holds constants and static helpers. */
    private Theme() {
    }

    /**
     * Makes a font in the app's font family.
     * @param style Font.PLAIN or Font.BOLD
     * @param size the size in points
     * @return the font
     */
    public static Font font(int style, int size) {
        return new Font(FONT_FAMILY, style, size);
    }

    /** Looks for Segoe UI (Windows), Inter, Helvetica Neue (macOS) or Arial; falls back to Java's sans-serif. */
    private static String pickFontFamily() {
        String[] wanted = {"Segoe UI", "Inter", "Helvetica Neue", "Roboto", "Arial"};
        String[] installed;
        try {
            installed = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
        } catch (RuntimeException e) {
            return Font.SANS_SERIF;
        }
        for (int i = 0; i < wanted.length; i++) {
            for (int j = 0; j < installed.length; j++) {
                if (installed[j].equalsIgnoreCase(wanted[i])) {
                    return installed[j];
                }
            }
        }
        return Font.SANS_SERIF;
    }

    /** Sets the default fonts and colours of the standard Swing parts (labels, tables, tooltips...). */
    public static void installDefaults() {
        FontUIResource base = new FontUIResource(font(Font.PLAIN, 14));
        String[] keys = {"Label.font", "Button.font", "TextField.font", "PasswordField.font", "TextArea.font",
            "Table.font", "TableHeader.font", "List.font", "ToolTip.font", "OptionPane.messageFont",
            "OptionPane.buttonFont", "ScrollPane.font", "Panel.font", "ToggleButton.font"};
        for (int i = 0; i < keys.length; i++) {
            UIManager.put(keys[i], base);
        }
        UIManager.put("Panel.background", new ColorUIResource(BG));
        UIManager.put("ToolTip.background", new ColorUIResource(INDIGO_900));
        UIManager.put("ToolTip.foreground", new ColorUIResource(Color.WHITE));
        UIManager.put("ToolTip.border", javax.swing.BorderFactory.createEmptyBorder(6, 10, 6, 10));
        UIManager.put("ScrollBar.width", 12);
        UIManager.put("TextField.caretForeground", new ColorUIResource(INDIGO_600));
        UIManager.put("PasswordField.caretForeground", new ColorUIResource(INDIGO_600));
        UIManager.put("TextField.selectionBackground", new ColorUIResource(INDIGO_100));
        UIManager.put("PasswordField.selectionBackground", new ColorUIResource(INDIGO_100));
        UIManager.put("TextArea.selectionBackground", new ColorUIResource(INDIGO_100));
    }

    /** Turns on smooth (anti-aliased) drawing for shapes and text. */
    public static void smooth(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
    }

    /**
     * Money with "RM", thousands commas and 2 decimals, e.g. RM 1,250.00.
     * Locale.US makes the decimal point a dot on every computer.
     */
    public static String money(double amount) {
        return String.format(Locale.US, "RM %,.2f", amount + 0.0);   // + 0.0 turns -0 into 0
    }

    /** Money without "RM", e.g. 1,250.00. */
    public static String number(double amount) {
        return String.format(Locale.US, "%,.2f", amount + 0.0);
    }

    /** A colour between a and b: t = 0 gives a, t = 1 gives b. */
    public static Color mix(Color a, Color b, double t) {
        double k = Math.max(0, Math.min(1, t));
        return new Color((int) Math.round(a.getRed() + (b.getRed() - a.getRed()) * k),
                (int) Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * k),
                (int) Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * k));
    }

    /** The same colour with a different transparency (0 = invisible, 255 = solid). */
    public static Color alpha(Color c, int alpha) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.max(0, Math.min(255, alpha)));
    }

    /** Text colour for a transaction type. */
    public static Color typeColour(String type) {
        if ("TOPUP".equals(type)) {
            return GREEN;
        } else if ("PAYMENT".equals(type)) {
            return INDIGO_600;
        } else if ("TRANSFER".equals(type)) {
            return VIOLET_600;
        } else if ("REFUND".equals(type)) {
            return AMBER;
        }
        return TEXT_2;
    }

    /** Light background colour for a transaction type. */
    public static Color typeBackground(String type) {
        if ("TOPUP".equals(type)) {
            return GREEN_BG;
        } else if ("PAYMENT".equals(type)) {
            return INDIGO_50;
        } else if ("TRANSFER".equals(type)) {
            return VIOLET_100;
        } else if ("REFUND".equals(type)) {
            return AMBER_BG;
        }
        return SOFT;
    }

    /** A friendly name for a transaction type, e.g. TOPUP becomes Top-up. */
    public static String typeName(String type) {
        if ("TOPUP".equals(type)) {
            return "Top-up";
        } else if ("PAYMENT".equals(type)) {
            return "Payment";
        } else if ("TRANSFER".equals(type)) {
            return "Transfer";
        } else if ("REFUND".equals(type)) {
            return "Refund";
        }
        return type == null ? "-" : type;
    }

    /** The icon name for a transaction type (see Icons). */
    public static String typeIcon(String type) {
        if ("TOPUP".equals(type)) {
            return "plus";
        } else if ("PAYMENT".equals(type)) {
            return "store";
        } else if ("TRANSFER".equals(type)) {
            return "send";
        } else if ("REFUND".equals(type)) {
            return "refund";
        }
        return "receipt";
    }

    /** Picks an avatar colour from a name, so the same person always gets the same colour. */
    public static Color avatarColour(String name) {
        int hash = name == null ? 0 : name.hashCode();
        return AVATAR_COLOURS[Math.floorMod(hash, AVATAR_COLOURS.length)];
    }
}
