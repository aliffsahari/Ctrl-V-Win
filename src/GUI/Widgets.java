import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.LayoutManager;
import java.awt.Rectangle;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.util.function.IntConsumer;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JViewport;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.Document;
import javax.swing.text.DocumentFilter;

/**
 * Our own building blocks for the screens: rounded cards, buttons, input boxes,
 * badges, letter circles, progress bars, tabs, banners and small layouts.
 * Each one draws itself with Java 2D, so the app looks modern on every computer.
 *
 * Owner: Rinn (Interface and Quality Developer), Group 6.
 */
public final class Widgets {

    /** No objects are made from this class: it only holds the widget classes and static helpers. */
    private Widgets() {
    }

    // =====================================================================
    // Small helpers
    // =====================================================================

    /** A text label with the app font. */
    public static JLabel label(String text, int style, int size, Color colour) {
        JLabel l = new JLabel(text);
        l.putClientProperty("html.disable", Boolean.TRUE);   // a name like "<html>..." is shown as plain text
        l.setFont(Theme.font(style, size));
        l.setForeground(colour);
        return l;
    }

    /**
     * The same text without a known start, e.g. "Payment failed. Not enough money." without
     * "Payment failed. " when a title already says it. Also adds a full stop at the end.
     */
    public static String withoutStart(String text, String start) {
        String t = text == null ? "" : text.trim();
        if (t.startsWith(start)) {
            t = t.substring(start.length()).trim();
        }
        return t.isEmpty() || t.endsWith(".") ? t : t + ".";
    }

    /** Text that wraps onto several lines, for longer sentences. It looks like a label. */
    public static JTextArea paragraph(String text, int size, Color colour) {
        JTextArea t = new JTextArea(text);
        t.setFont(Theme.font(Font.PLAIN, size));
        t.setForeground(colour);
        t.setLineWrap(true);
        t.setWrapStyleWord(true);
        t.setEditable(false);
        t.setFocusable(false);
        t.setOpaque(false);
        t.setBorder(null);
        t.setHighlighter(null);
        t.setCursor(Cursor.getDefaultCursor());
        return t;
    }

    /** A vertical stack: each part gets the full width and its own height, with a gap between. */
    public static JPanel column(int gap, Component... parts) {
        JPanel p = new JPanel(new StackLayout(gap));
        p.setOpaque(false);
        for (int i = 0; i < parts.length; i++) {
            p.add(parts[i]);
        }
        return p;
    }

    /** A horizontal row of parts at their own size, with a gap between, starting at the left. */
    public static JPanel row(int gap, Component... parts) {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.X_AXIS));
        p.setOpaque(false);
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) {
                p.add(Box.createHorizontalStrut(gap));
            }
            if (parts[i] instanceof JComponent) {
                ((JComponent) parts[i]).setAlignmentY(Component.CENTER_ALIGNMENT);
            }
            p.add(parts[i]);
        }
        p.add(Box.createHorizontalGlue());
        return p;
    }

    /** Side-by-side columns that share the width by the given ratios, e.g. 0.6 and 0.4. */
    public static JPanel columns(int gap, double[] ratios, Component... parts) {
        JPanel p = new JPanel(new ColumnsLayout(gap, ratios));
        p.setOpaque(false);
        for (int i = 0; i < parts.length; i++) {
            p.add(parts[i]);
        }
        return p;
    }

    /** Puts a page into a scroll pane that only scrolls up and down. */
    public static JScrollPane scroll(JComponent page) {
        JScrollPane s = new JScrollPane(page, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        s.setBorder(null);
        s.setViewportBorder(null);
        s.getViewport().setBackground(Theme.BG);
        s.setBackground(Theme.BG);
        s.getVerticalScrollBar().setUnitIncrement(18);
        slim(s);
        return s;
    }

    /** Gives a scroll pane thin, rounded scroll bars without arrow buttons. */
    public static void slim(JScrollPane s) {
        s.getVerticalScrollBar().setUI(new SlimBar());
        s.getHorizontalScrollBar().setUI(new SlimBar());
        s.getVerticalScrollBar().setPreferredSize(new Dimension(12, 10));
        s.getHorizontalScrollBar().setPreferredSize(new Dimension(10, 12));
    }

    /** A thin rounded scroll bar. */
    private static final class SlimBar extends javax.swing.plaf.basic.BasicScrollBarUI {
        @Override
        protected void configureScrollBarColors() {
            thumbColor = new Color(0xCBD5E1);
            trackColor = Theme.BG;
        }

        @Override
        protected JButton createDecreaseButton(int orientation) {
            return noButton();
        }

        @Override
        protected JButton createIncreaseButton(int orientation) {
            return noButton();
        }

        private static JButton noButton() {
            JButton b = new JButton();
            Dimension zero = new Dimension(0, 0);
            b.setPreferredSize(zero);
            b.setMinimumSize(zero);
            b.setMaximumSize(zero);
            b.setFocusable(false);
            return b;
        }

        @Override
        protected void paintTrack(Graphics g, JComponent c, Rectangle r) {
            Container owner = c.getParent();
            g.setColor(owner != null ? owner.getBackground() : Theme.BG);
            g.fillRect(r.x, r.y, r.width, r.height);
        }

        @Override
        protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
            if (r.isEmpty() || !scrollbar.isEnabled()) {
                return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.smooth(g2);
            g2.setColor(isThumbRollover() || isDragging ? new Color(0x94A3B8) : new Color(0xCBD5E1));
            double size = Math.min(r.width, r.height) - 6;
            g2.fill(round(r.x + 3, r.y + 3, r.width - 6, r.height - 6, size));
            g2.dispose();
        }
    }

    /** Cuts text that is too long and adds "...". */
    public static String shorten(String s, int max) {
        if (s == null) {
            return "";
        }
        return s.length() <= max ? s : s.substring(0, Math.max(0, max - 3)) + "...";
    }

    /** Draws text centred in a box. */
    static void centreText(Graphics2D g, String text, double x, double y, double w, double h) {
        FontMetrics fm = g.getFontMetrics();
        float tx = (float) (x + (w - fm.stringWidth(text)) / 2.0);
        float ty = (float) (y + (h - fm.getHeight()) / 2.0 + fm.getAscent());
        g.drawString(text, tx, ty);
    }

    /** A rounded rectangle shape. */
    static RoundRectangle2D round(double x, double y, double w, double h, double r) {
        return new RoundRectangle2D.Double(x, y, w, h, r, r);
    }

    // =====================================================================
    // Layouts
    // =====================================================================

    /** Stacks children from top to bottom at full width; extra space stays empty at the bottom. */
    public static final class StackLayout implements LayoutManager {
        private final int gap;
        private final Relayout relayout = new Relayout();

        public StackLayout(int gap) {
            this.gap = gap;
        }

        @Override
        public void addLayoutComponent(String name, Component comp) {
        }

        @Override
        public void removeLayoutComponent(Component comp) {
        }

        @Override
        public Dimension preferredLayoutSize(Container parent) {
            Insets in = parent.getInsets();
            int innerW = parent.getWidth() - in.left - in.right;
            int w = 0;
            int h = 0;
            int shown = 0;
            for (int i = 0; i < parent.getComponentCount(); i++) {
                Component c = parent.getComponent(i);
                if (!c.isVisible()) {
                    continue;
                }
                if (innerW > 0) {
                    c.setSize(innerW, Math.max(1, c.getHeight()));   // text areas need a width to know their height
                }
                Dimension d = c.getPreferredSize();
                w = Math.max(w, d.width);
                h += d.height;
                shown++;
            }
            if (shown > 1) {
                h += gap * (shown - 1);
            }
            Dimension d = new Dimension(w + in.left + in.right, h + in.top + in.bottom);
            relayout.reported(d.height);
            return d;
        }

        @Override
        public Dimension minimumLayoutSize(Container parent) {
            Dimension d = preferredLayoutSize(parent);
            return new Dimension(Math.min(d.width, 120), d.height);
        }

        @Override
        public void layoutContainer(Container parent) {
            Insets in = parent.getInsets();
            int w = parent.getWidth() - in.left - in.right;
            int y = in.top;
            int shown = 0;
            for (int i = 0; i < parent.getComponentCount(); i++) {
                Component c = parent.getComponent(i);
                if (!c.isVisible()) {
                    continue;
                }
                c.setSize(w, Math.max(1, c.getHeight()));
                int h = c.getPreferredSize().height;
                c.setBounds(in.left, y, w, h);
                y += h + gap;
                shown++;
            }
            int needed = (shown > 0 ? y - gap : y) + in.bottom;
            relayout.check(parent, needed, w);
        }
    }

    /**
     * Wrapped text only knows its height once it knows its width, and Swing measures
     * before it gives out widths. When the real height turns out different from the
     * height that was reported, this asks Swing once more to lay the window out.
     */
    private static final class Relayout {
        private int reportedHeight = -1;
        private int lastWidth = -1;
        private int asks;

        void reported(int height) {
            reportedHeight = height;
        }

        void check(Container parent, int neededHeight, int width) {
            if (width != lastWidth) {
                lastWidth = width;
                asks = 0;
            }
            if (reportedHeight < 0 || neededHeight == reportedHeight || asks >= 3) {
                return;
            }
            asks++;
            reportedHeight = neededHeight;
            javax.swing.SwingUtilities.invokeLater(() -> {
                parent.invalidate();
                if (parent instanceof JComponent) {
                    ((JComponent) parent).revalidate();
                }
                parent.repaint();
            });
        }
    }

    /**
     * Places children side by side; each gets a share of the width (ratios) and the full height.
     * Hidden children take no space, so the others share their width.
     */
    public static final class ColumnsLayout implements LayoutManager {
        private final int gap;
        private final double[] ratios;
        private final Relayout relayout = new Relayout();

        public ColumnsLayout(int gap, double[] ratios) {
            this.gap = gap;
            this.ratios = ratios;
        }

        @Override
        public void addLayoutComponent(String name, Component comp) {
        }

        @Override
        public void removeLayoutComponent(Component comp) {
        }

        private double ratio(int i) {
            return i < ratios.length && ratios[i] > 0 ? ratios[i] : 1.0;
        }

        /** The width each child gets when the row is w pixels wide (0 for hidden children). */
        private int[] widths(Container parent, int w) {
            int n = parent.getComponentCount();
            int[] result = new int[n];
            double total = 0;
            int shown = 0;
            for (int i = 0; i < n; i++) {
                if (parent.getComponent(i).isVisible()) {
                    total += ratio(i);
                    shown++;
                }
            }
            if (shown == 0) {
                return result;
            }
            int free = Math.max(0, w - gap * (shown - 1));
            for (int i = 0; i < n; i++) {
                if (parent.getComponent(i).isVisible()) {
                    result[i] = (int) Math.floor(free * ratio(i) / total);
                }
            }
            return result;
        }

        @Override
        public Dimension preferredLayoutSize(Container parent) {
            Insets in = parent.getInsets();
            int n = parent.getComponentCount();
            int innerW = parent.getWidth() - in.left - in.right;
            int[] ws = innerW > 0 ? widths(parent, innerW) : null;
            int w = 0;
            int h = 0;
            int shown = 0;
            for (int i = 0; i < n; i++) {
                Component c = parent.getComponent(i);
                if (!c.isVisible()) {
                    continue;
                }
                if (ws != null) {
                    c.setSize(ws[i], Math.max(1, c.getHeight()));
                }
                Dimension d = c.getPreferredSize();
                w += d.width;
                h = Math.max(h, d.height);
                shown++;
            }
            w += gap * Math.max(0, shown - 1);
            Dimension d = new Dimension(w + in.left + in.right, h + in.top + in.bottom);
            relayout.reported(d.height);
            return d;
        }

        @Override
        public Dimension minimumLayoutSize(Container parent) {
            Dimension d = preferredLayoutSize(parent);
            return new Dimension(Math.min(d.width, 200), d.height);
        }

        @Override
        public void layoutContainer(Container parent) {
            Insets in = parent.getInsets();
            int w = parent.getWidth() - in.left - in.right;
            int h = parent.getHeight() - in.top - in.bottom;
            int[] ws = widths(parent, w);
            int x = in.left;
            int tallest = 0;
            for (int i = 0; i < parent.getComponentCount(); i++) {
                Component c = parent.getComponent(i);
                if (!c.isVisible()) {
                    continue;
                }
                c.setSize(ws[i], Math.max(1, c.getHeight()));
                tallest = Math.max(tallest, c.getPreferredSize().height);
                c.setBounds(x, in.top, ws[i], h);
                x += ws[i] + gap;
            }
            relayout.check(parent, tallest + in.top + in.bottom, w);
        }
    }

    /** A page that fills the width of its scroll pane, so only up-and-down scrolling is needed. */
    public static final class ScrollPage extends JPanel implements Scrollable {
        private static final long serialVersionUID = 1L;

        public ScrollPage(int gap) {
            super(new StackLayout(gap));
            setBackground(Theme.BG);
            setBorder(new EmptyBorder(26, 30, 34, 30));
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) {
            return 18;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
            return Math.max(18, visible.height - 40);
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return getParent() instanceof JViewport && getParent().getHeight() > getPreferredSize().height;
        }
    }

    // =====================================================================
    // Cards and panels
    // =====================================================================

    /** A white rounded card with a thin border and a soft shadow. */
    public static final class Card extends JPanel {
        private static final long serialVersionUID = 1L;
        private Color fill = Theme.CARD;
        private Color line = Theme.BORDER;
        private boolean shadow = true;
        private final int radius = 20;

        public Card(LayoutManager layout) {
            super(layout);
            setOpaque(false);
            setBorder(new EmptyBorder(20, 22, 24, 22));
        }

        /** A card that stacks its parts from top to bottom. */
        public Card(int gap) {
            this(new StackLayout(gap));
        }

        public Card fill(Color c) {
            fill = c;
            repaint();
            return this;
        }

        public Card line(Color c) {
            line = c;
            repaint();
            return this;
        }

        public Card flat() {
            shadow = false;
            repaint();
            return this;
        }

        public Card pad(int top, int left, int bottom, int right) {
            setBorder(new EmptyBorder(top, left, bottom, right));
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.smooth(g2);
            double w = getWidth();
            double h = getHeight();
            if (shadow) {
                g2.setColor(new Color(15, 23, 42, 9));
                g2.fill(round(0, 2, w, h - 2, radius + 4));
                g2.setColor(new Color(15, 23, 42, 11));
                g2.fill(round(1, 3, w - 2, h - 3, radius + 2));
            }
            RoundRectangle2D shape = round(0.5, 0.5, w - 1, h - (shadow ? 3.5 : 1), radius);
            g2.setColor(fill);
            g2.fill(shape);
            if (line != null) {
                g2.setColor(line);
                g2.setStroke(new BasicStroke(1f));
                g2.draw(shape);
            }
            g2.dispose();
        }
    }

    /** A panel filled with a colour fade (gradient) and soft see-through circles. */
    public static final class GradientPanel extends JPanel {
        private static final long serialVersionUID = 1L;
        private final Color from;
        private final Color to;
        private final int radius;

        public GradientPanel(LayoutManager layout, Color from, Color to, int radius) {
            super(layout);
            this.from = from;
            this.to = to;
            this.radius = radius;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.smooth(g2);
            int w = getWidth();
            int h = getHeight();
            g2.setPaint(new GradientPaint(0, 0, from, w, h, to));
            if (radius > 0) {
                g2.fill(round(0, 0, w, h, radius));
                g2.setClip(round(0, 0, w, h, radius));
            } else {
                g2.fillRect(0, 0, w, h);
            }
            g2.setColor(new Color(255, 255, 255, 16));
            double big = Math.max(w, h) * 0.75;
            g2.fill(new Ellipse2D.Double(w - big * 0.62, -big * 0.38, big, big));
            g2.setColor(new Color(255, 255, 255, 10));
            g2.fill(new Ellipse2D.Double(-big * 0.3, h - big * 0.45, big * 0.8, big * 0.8));
            g2.dispose();
        }
    }

    /** A coloured circle with an icon in the middle. */
    public static final class IconCircle extends JComponent {
        private static final long serialVersionUID = 1L;
        private String icon;
        private Color fg;
        private Color bg;
        private final int size;

        public IconCircle(String icon, Color fg, Color bg, int size) {
            this.icon = icon;
            this.fg = fg;
            this.bg = bg;
            this.size = size;
            setPreferredSize(new Dimension(size, size));
            setMinimumSize(new Dimension(size, size));
            setMaximumSize(new Dimension(size, size));
        }

        public void set(String newIcon, Color newFg, Color newBg) {
            icon = newIcon;
            fg = newFg;
            bg = newBg;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.smooth(g2);
            double s = Math.min(getWidth(), getHeight());
            g2.setColor(bg);
            g2.fill(round(0, 0, s, s, s * 0.62));
            double is = Math.round(size * 0.5);
            Icons.paint(g2, icon, (s - is) / 2.0, (s - is) / 2.0, is, fg);
            g2.dispose();
        }
    }

    /** A circle with a person's initials, for example "JW" for John Wave. */
    public static final class Avatar extends JComponent {
        private static final long serialVersionUID = 1L;
        private final String name;
        private final int size;

        public Avatar(String name, int size) {
            this.name = name == null ? "" : name;
            this.size = size;
            setPreferredSize(new Dimension(size, size));
            setMinimumSize(new Dimension(size, size));
            setMaximumSize(new Dimension(size, size));
        }

        /** The first letter of the first word and of the last word, in capitals. */
        static String initials(String name) {
            String[] words = name.trim().split("\\s+");
            if (words.length == 0 || words[0].isEmpty()) {
                return "?";
            }
            String first = words[0].substring(0, 1);
            if (words.length == 1) {
                return first.toUpperCase();
            }
            return (first + words[words.length - 1].substring(0, 1)).toUpperCase();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.smooth(g2);
            Color c = Theme.avatarColour(name);
            g2.setPaint(new GradientPaint(0, 0, c, size, size, c.darker()));
            g2.fill(new Ellipse2D.Double(0, 0, size, size));
            g2.setColor(Color.WHITE);
            g2.setFont(Theme.font(Font.BOLD, Math.max(10, (int) (size * 0.38))));
            centreText(g2, initials(name), 0, 0, size, size);
            g2.dispose();
        }
    }

    /** A small rounded tag such as SUCCESS, FAILED, FROZEN or PAYMENT. */
    public static final class Badge extends JComponent {
        private static final long serialVersionUID = 1L;
        private String text;
        private Color fg;
        private Color bg;
        private String icon;

        public Badge(String text, Color fg, Color bg, String icon) {
            set(text, fg, bg, icon);
        }

        /** A badge for a transaction status. */
        public static Badge status(String status) {
            Badge b = new Badge("", Theme.TEXT_2, Theme.SOFT, null);
            b.setStatus(status);
            return b;
        }

        /** A badge for an account: ACTIVE (green) or FROZEN (blue with a snowflake). */
        public static Badge account(boolean frozen) {
            Badge b = new Badge("", Theme.TEXT_2, Theme.SOFT, null);
            b.setFrozen(frozen);
            return b;
        }

        public void setStatus(String status) {
            if ("SUCCESS".equals(status)) {
                set("SUCCESS", Theme.GREEN, Theme.GREEN_BG, null);
            } else if ("FAILED".equals(status)) {
                set("FAILED", Theme.RED, Theme.RED_BG, null);
            } else {
                set(status == null ? "-" : status, Theme.TEXT_2, Theme.SOFT, null);
            }
        }

        public void setFrozen(boolean frozen) {
            if (frozen) {
                set("FROZEN", Theme.BLUE, Theme.BLUE_BG, "snow");
            } else {
                set("ACTIVE", Theme.GREEN, Theme.GREEN_BG, null);
            }
        }

        public final void set(String newText, Color newFg, Color newBg, String newIcon) {
            text = newText == null ? "" : newText;
            fg = newFg;
            bg = newBg;
            icon = newIcon;
            setFont(Theme.font(Font.BOLD, 11));
            revalidate();
            repaint();
        }

        @Override
        public Dimension getPreferredSize() {
            FontMetrics fm = getFontMetrics(getFont());
            int w = fm.stringWidth(text) + 20 + (icon != null ? 16 : 0);
            return new Dimension(w, 24);
        }

        @Override
        public Dimension getMaximumSize() {
            return getPreferredSize();
        }

        @Override
        public Dimension getMinimumSize() {
            return getPreferredSize();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.smooth(g2);
            Dimension d = getPreferredSize();
            double y = (getHeight() - d.height) / 2.0;
            g2.setColor(bg);
            g2.fill(round(0, y, d.width, d.height, d.height));
            g2.setFont(getFont());
            g2.setColor(fg);
            double x = 10;
            if (icon != null) {
                Icons.paint(g2, icon, 8, y + 5, 14, fg);
                x += 16;
            }
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(text, (float) x, (float) (y + (d.height - fm.getHeight()) / 2.0 + fm.getAscent()));
            g2.dispose();
        }
    }

    /** A rounded bar that fills up: green, then amber, then red as it gets full. */
    public static final class ProgressBar extends JComponent {
        private static final long serialVersionUID = 1L;
        private double value;

        public ProgressBar() {
            setPreferredSize(new Dimension(200, 12));
        }

        /** @param v how full the bar is, from 0.0 (empty) to 1.0 (full) */
        public void setValue(double v) {
            value = Double.isNaN(v) ? 0 : Math.max(0, Math.min(1, v));
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.smooth(g2);
            double w = getWidth();
            double h = getHeight();
            g2.setColor(new Color(0xE9EDF5));
            g2.fill(round(0, 0, w, h, h));
            if (value > 0) {
                Color c = value < 0.6 ? new Color(0x10B981) : value < 0.85 ? new Color(0xF59E0B) : new Color(0xEF4444);
                double fillW = Math.max(h, w * value);
                g2.setPaint(new GradientPaint(0, 0, Theme.mix(c, Color.WHITE, 0.25), (float) fillW, 0, c));
                g2.fill(round(0, 0, fillW, h, h));
            }
            g2.dispose();
        }
    }

    /** A spinning circle that shows "please wait". Call start() and stop(). */
    public static final class Spinner extends JComponent {
        private static final long serialVersionUID = 1L;
        private int angle;
        private final Timer timer;

        public Spinner(int size) {
            setPreferredSize(new Dimension(size, size));
            setMaximumSize(new Dimension(size, size));
            timer = new Timer(16, e -> {
                angle = (angle + 7) % 360;
                repaint();
            });
        }

        public void start() {
            timer.start();
        }

        public void stop() {
            timer.stop();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.smooth(g2);
            double s = Math.min(getWidth(), getHeight()) - 4;
            g2.setStroke(new BasicStroke(3.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(Theme.INDIGO_100);
            g2.draw(new Ellipse2D.Double(2, 2, s, s));
            g2.setColor(Theme.INDIGO_600);
            g2.draw(new java.awt.geom.Arc2D.Double(2, 2, s, s, -angle, 100, java.awt.geom.Arc2D.OPEN));
            g2.dispose();
        }
    }

    // =====================================================================
    // Buttons
    // =====================================================================

    /** A rounded button. Kinds: PRIMARY (filled), SOFT, OUTLINE, DANGER, GHOST and LIGHT (for dark backgrounds). */
    public static final class Btn extends JButton {
        private static final long serialVersionUID = 1L;
        public static final int PRIMARY = 0;
        public static final int SOFT = 1;
        public static final int OUTLINE = 2;
        public static final int DANGER = 3;
        public static final int GHOST = 4;
        public static final int LIGHT = 5;
        public static final int DANGER_SOFT = 6;

        private final int kind;
        private String iconName;
        private int height = 46;
        private boolean hover;
        private boolean down;
        private boolean wide;

        public Btn(String text, int kind) {
            super(text);
            this.kind = kind;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setRolloverEnabled(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setFont(Theme.font(Font.BOLD, 14));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hover = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hover = false;
                    down = false;
                    repaint();
                }

                @Override
                public void mousePressed(MouseEvent e) {
                    down = true;
                    repaint();
                }

                @Override
                public void mouseReleased(MouseEvent e) {
                    down = false;
                    repaint();
                }
            });
        }

        /** Adds an icon in front of the text. */
        public Btn icon(String name) {
            iconName = name;
            revalidate();
            return this;
        }

        /** Makes a shorter button with smaller text. */
        public Btn small() {
            height = 36;
            setFont(Theme.font(Font.BOLD, 13));
            revalidate();
            return this;
        }

        /** Lets the button stretch to the full width of a column. */
        public Btn wide() {
            wide = true;
            revalidate();
            return this;
        }

        @Override
        public Dimension getMaximumSize() {
            return wide ? new Dimension(Integer.MAX_VALUE, height) : getPreferredSize();
        }

        @Override
        public Dimension getPreferredSize() {
            FontMetrics fm = getFontMetrics(getFont());
            String t = getText() == null ? "" : getText();
            int w = fm.stringWidth(t) + (height >= 46 ? 40 : 30) + (iconName != null ? 26 : 0);
            return new Dimension(w, height);
        }

        @Override
        public Dimension getMinimumSize() {
            return new Dimension(40, height);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.smooth(g2);
            double w = getWidth();
            double h = getHeight();
            boolean on = isEnabled();
            boolean over = on && (hover || getModel().isRollover());
            boolean pressed = on && (down || getModel().isPressed());
            Color bg;
            Color fg;
            Color border = null;
            switch (kind) {
                case SOFT:
                    bg = pressed ? Theme.INDIGO_100.darker() : over ? Theme.INDIGO_100 : Theme.INDIGO_50;
                    fg = Theme.INDIGO_700;
                    break;
                case OUTLINE:
                    bg = pressed ? new Color(0xEEF2F7) : over ? Theme.SOFT : Color.WHITE;
                    fg = Theme.TEXT;
                    border = over ? Theme.INDIGO_300 : Theme.BORDER;
                    break;
                case DANGER:
                    bg = pressed ? new Color(0x991B1B) : over ? new Color(0xB91C1C) : Theme.RED;
                    fg = Color.WHITE;
                    break;
                case DANGER_SOFT:
                    bg = pressed ? new Color(0xFECACA) : over ? new Color(0xFEE2E2) : new Color(0xFEF2F2);
                    fg = Theme.RED;
                    border = new Color(0xFECACA);
                    break;
                case GHOST:
                    bg = pressed ? new Color(0xE9EDF5) : over ? new Color(0xF1F4F9) : new Color(0, 0, 0, 0);
                    fg = over ? Theme.TEXT : Theme.TEXT_2;
                    break;
                case LIGHT:
                    bg = new Color(255, 255, 255, pressed ? 70 : over ? 52 : 34);
                    fg = Color.WHITE;
                    break;
                default:
                    bg = pressed ? Theme.INDIGO_800 : over ? Theme.INDIGO_700 : Theme.INDIGO_600;
                    fg = Color.WHITE;
                    break;
            }
            if (!on) {
                bg = kind == GHOST ? new Color(0, 0, 0, 0) : new Color(0xE2E8F0);
                fg = Theme.MUTED;
                border = null;
            }
            RoundRectangle2D shape = round(0.5, 0.5, w - 1, h - 1, 14);
            if (kind == PRIMARY && on) {
                g2.setColor(Theme.alpha(Theme.INDIGO_600, over ? 50 : 30));
                g2.fill(round(2, 4, w - 4, h - 3, 14));
                shape = round(0.5, 0.5, w - 1, h - 3, 14);
            }
            g2.setColor(bg);
            g2.fill(shape);
            if (border != null) {
                g2.setColor(border);
                g2.setStroke(new BasicStroke(1f));
                g2.draw(shape);
            }
            if (isFocusOwner() && on) {
                g2.setColor(Theme.alpha(Theme.INDIGO_500, 130));
                g2.setStroke(new BasicStroke(2f));
                g2.draw(round(1.5, 1.5, w - 3, shape.getHeight() - 2, 13));
            }
            String t = getText() == null ? "" : getText();
            g2.setFont(getFont());
            FontMetrics fm = g2.getFontMetrics();
            int iconSize = height >= 46 ? 18 : 16;
            double content = fm.stringWidth(t) + (iconName != null ? iconSize + 8 : 0);
            double x = Math.max(8, (w - content) / 2.0);
            double boxH = shape.getHeight();
            if (iconName != null) {
                Icons.paint(g2, iconName, x, (boxH - iconSize) / 2.0, iconSize, fg);
                x += iconSize + 8;
            }
            g2.setColor(fg);
            g2.drawString(t, (float) x, (float) ((boxH - fm.getHeight()) / 2.0 + fm.getAscent()));
            g2.dispose();
        }
    }

    /** A big clickable tile for the quick actions: coloured icon, title and a short hint. */
    public static final class Tile extends JButton {
        private static final long serialVersionUID = 1L;
        private final String title;
        private final String hint;
        private final String icon;
        private final Color colour;
        private boolean hover;

        public Tile(String title, String hint, String icon, Color colour) {
            super(title);
            this.title = title;
            this.hint = hint;
            this.icon = icon;
            this.colour = colour;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(190, 92));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hover = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hover = false;
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.smooth(g2);
            double w = getWidth();
            double h = getHeight();
            double lift = hover ? 1.5 : 0;
            g2.setColor(new Color(15, 23, 42, hover ? 20 : 10));
            g2.fill(round(1, 3, w - 2, h - 3, 20));
            RoundRectangle2D shape = round(0.5, 0.5 - lift + 1.5, w - 1, h - 4, 18);
            g2.setColor(Color.WHITE);
            g2.fill(shape);
            g2.setColor(hover || isFocusOwner() ? Theme.alpha(colour, 150) : Theme.BORDER);
            g2.setStroke(new BasicStroke(hover || isFocusOwner() ? 1.5f : 1f));
            g2.draw(shape);
            double top = shape.getY();
            double boxH = shape.getHeight();
            if (w < 200) {   // narrow tile: small icon on the left of the title, hint underneath
                g2.setColor(Theme.alpha(colour, 28));
                g2.fill(round(14, top + 14, 30, 30, 18));
                Icons.paint(g2, icon, 14 + 7, top + 14 + 7, 16, colour);
                g2.setFont(Theme.font(Font.BOLD, 13));
                g2.setColor(Theme.TEXT);
                FontMetrics small = g2.getFontMetrics();
                g2.drawString(fit(small, title, w - 28), 14f, (float) (top + 62));
                g2.setFont(Theme.font(Font.PLAIN, 12));
                g2.setColor(Theme.TEXT_2);
                small = g2.getFontMetrics();
                g2.drawString(fit(small, hint, w - 28), 14f, (float) (top + 78));
                g2.dispose();
                return;
            }
            double circle = 42;
            double cy = top + (boxH - circle) / 2.0;
            g2.setColor(Theme.alpha(colour, 28));
            g2.fill(round(16, cy, circle, circle, 26));
            Icons.paint(g2, icon, 16 + 11, cy + 11, 20, colour);
            double tx = 16 + circle + 14;
            double maxText = w - tx - 10;
            g2.setFont(Theme.font(Font.BOLD, 14));
            g2.setColor(Theme.TEXT);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(fit(fm, title, maxText), (float) tx, (float) (top + boxH / 2.0 - 3));
            g2.setFont(Theme.font(Font.PLAIN, 12));
            g2.setColor(Theme.TEXT_2);
            fm = g2.getFontMetrics();
            g2.drawString(fit(fm, hint, maxText), (float) tx, (float) (top + boxH / 2.0 + 15));
            g2.dispose();
        }
    }

    /** Shortens text with "..." until it fits in maxWidth pixels. */
    static String fit(FontMetrics fm, String text, double maxWidth) {
        if (text == null) {
            return "";
        }
        if (fm.stringWidth(text) <= maxWidth) {
            return text;
        }
        String t = text;
        while (t.length() > 1 && fm.stringWidth(t + "...") > maxWidth) {
            t = t.substring(0, t.length() - 1);
        }
        return t.trim() + "...";
    }

    // =====================================================================
    // Input boxes
    // =====================================================================

    /**
     * A labelled input box: caption on top, rounded box in the middle, and a line
     * underneath for hints or error messages.
     */
    public static final class Field extends JPanel {
        private static final long serialVersionUID = 1L;
        private final JTextField input;
        private final JLabel caption;
        private final JLabel note;
        private final InputBox box;
        private boolean error;

        private Field(String captionText, JTextField input, String prefix, boolean eye) {
            super(new BorderLayout(0, 7));
            setOpaque(false);
            this.input = input;
            caption = label(captionText == null ? "" : captionText, Font.BOLD, 13, Theme.TEXT_2);
            note = label(" ", Font.PLAIN, 12, Theme.MUTED);
            note.setIconTextGap(6);
            box = new InputBox(prefix, eye);
            if (captionText != null) {
                add(caption, BorderLayout.NORTH);
            }
            add(box, BorderLayout.CENTER);
            add(note, BorderLayout.SOUTH);
            input.setFont(Theme.font(Font.PLAIN, 15));
            input.setForeground(Theme.TEXT);
            input.setBorder(new EmptyBorder(0, 0, 0, 0));
            input.setOpaque(false);
            input.addFocusListener(new FocusAdapter() {
                @Override
                public void focusGained(FocusEvent e) {
                    box.repaint();
                }

                @Override
                public void focusLost(FocusEvent e) {
                    box.repaint();
                }
            });
            input.addKeyListener(new java.awt.event.KeyAdapter() {
                @Override
                public void keyPressed(java.awt.event.KeyEvent e) {
                    int k = e.getKeyCode();
                    boolean editing = k != java.awt.event.KeyEvent.VK_ENTER && k != java.awt.event.KeyEvent.VK_TAB
                            && k != java.awt.event.KeyEvent.VK_SHIFT && k != java.awt.event.KeyEvent.VK_CONTROL
                            && k != java.awt.event.KeyEvent.VK_ALT && k != java.awt.event.KeyEvent.VK_META
                            && !e.isActionKey();
                    if (error && editing) {
                        clearMessage();   // the user is fixing it, so the old red message goes away
                    }
                }
            });
        }

        /** A normal text box. */
        public static Field text(String caption, String hint) {
            return new Field(caption, new HintText(hint), null, false);
        }

        /** A box that only takes digits (at most max of them), e.g. a matric number. */
        public static Field digits(String caption, String hint, int max) {
            Field f = new Field(caption, new HintText(hint), null, false);
            filter(f.input, "[0-9]*", max);
            return f;
        }

        /** A hidden PIN box: digits only, shown as dots, with an eye button to show it. */
        public static Field pin(String caption, String hint, int max) {
            Field f = new Field(caption, new HintPassword(hint), null, true);
            filter(f.input, "[0-9]*", max);
            return f;
        }

        /** A hidden password box (any characters) with an eye button. */
        public static Field secret(String caption, String hint) {
            return new Field(caption, new HintPassword(hint), null, true);
        }

        /** A money box with "RM" in front; it accepts at most 4 digits, a dot and 2 decimals. */
        public static Field money(String caption, String hint) {
            Field f = new Field(caption, new HintText(hint), "RM", false);
            filter(f.input, "[0-9]{0,4}([.][0-9]{0,2})?", 7);
            f.input.setFont(Theme.font(Font.BOLD, 16));
            return f;
        }

        /** Only allows text that matches the pattern and is at most max characters long. */
        private static void filter(JTextField field, String pattern, int max) {
            Document doc = field.getDocument();
            if (doc instanceof AbstractDocument) {
                ((AbstractDocument) doc).setDocumentFilter(new PatternFilter(pattern, max));
            }
        }

        /** @return the typed text (for a PIN or password, the hidden text) */
        public String text() {
            if (input instanceof JPasswordField) {
                return new String(((JPasswordField) input).getPassword());
            }
            return input.getText();
        }

        public void setText(String t) {
            input.setText(t);
        }

        public JTextField input() {
            return input;
        }

        /** Shows a red message under the box and a red border. */
        public void showError(String message) {
            error = true;
            note.setText(message);
            note.setForeground(Theme.RED);
            note.setIcon(Icons.get("alert", 14, Theme.RED));
            box.repaint();
        }

        /** Shows a grey help line under the box. */
        public void showHint(String message) {
            error = false;
            note.setText(message == null || message.isEmpty() ? " " : message);
            note.setForeground(Theme.TEXT_2);
            note.setIcon(null);
            box.repaint();
        }

        /** Shows a green "looks good" line under the box. */
        public void showOk(String message) {
            error = false;
            note.setText(message);
            note.setForeground(Theme.GREEN);
            note.setIcon(Icons.get("check-circle", 14, Theme.GREEN));
            box.repaint();
        }

        /** Shows a coloured line with an icon under the box. */
        public void showNote(String message, Color colour, String icon) {
            error = false;
            note.setText(message);
            note.setForeground(colour);
            note.setIcon(icon == null ? null : Icons.get(icon, 14, colour));
            box.repaint();
        }

        /** Removes the message line under the box (for search boxes that never show messages). */
        public Field compact() {
            remove(note);
            return this;
        }

        /** Removes the message under the box. */
        public void clearMessage() {
            showHint(" ");
        }

        /** Empties the box and removes the message. */
        public void clear() {
            input.setText("");
            clearMessage();
        }

        /** Runs the action when Enter is pressed in this box. */
        public void onEnter(Runnable action) {
            input.addActionListener(e -> action.run());
        }

        /** Runs the action every time the text changes. */
        public void onChange(Runnable action) {
            input.getDocument().addDocumentListener(new DocumentListener() {
                @Override
                public void insertUpdate(DocumentEvent e) {
                    action.run();
                }

                @Override
                public void removeUpdate(DocumentEvent e) {
                    action.run();
                }

                @Override
                public void changedUpdate(DocumentEvent e) {
                    action.run();
                }
            });
        }

        public void focus() {
            input.requestFocusInWindow();
        }

        /** The rounded box around the input; it turns indigo when typing and red on an error. */
        private final class InputBox extends JPanel {
            private static final long serialVersionUID = 1L;

            InputBox(String prefix, boolean eye) {
                super(new BorderLayout(8, 0));
                setOpaque(false);
                setBorder(new EmptyBorder(2, 16, 2, eye ? 6 : 16));
                if (prefix != null) {
                    add(label(prefix, Font.BOLD, 15, Theme.TEXT_2), BorderLayout.WEST);
                }
                add(input, BorderLayout.CENTER);
                if (eye) {
                    add(new EyeButton((JPasswordField) input), BorderLayout.EAST);
                }
                setPreferredSize(new Dimension(220, 50));
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                Theme.smooth(g2);
                double w = getWidth();
                double h = getHeight();
                boolean focused = input.isFocusOwner();
                Color border = error ? Theme.RED : focused ? Theme.INDIGO_500 : Theme.BORDER;
                if (focused || error) {
                    g2.setColor(Theme.alpha(border, 38));
                    g2.fill(round(0, 0, w, h, 18));
                }
                g2.setColor(input.isEnabled() ? Color.WHITE : Theme.SOFT);
                g2.fill(round(2.5, 2.5, w - 5, h - 5, 14));
                g2.setColor(border);
                g2.setStroke(new BasicStroke(focused || error ? 1.6f : 1f));
                g2.draw(round(2.5, 2.5, w - 5, h - 5, 14));
                g2.dispose();
            }
        }
    }

    /** A text box that shows a grey hint while it is empty. */
    public static final class HintText extends JTextField {
        private static final long serialVersionUID = 1L;
        private final String hint;

        public HintText(String hint) {
            this.hint = hint;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (getDocument().getLength() == 0 && hint != null) {
                paintHint(this, g, hint);
            }
        }
    }

    /** A hidden text box (dots) that shows a grey hint while it is empty. */
    public static final class HintPassword extends JPasswordField {
        private static final long serialVersionUID = 1L;
        private final String hint;

        public HintPassword(String hint) {
            this.hint = hint;
            setEchoChar('•');
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (getDocument().getLength() == 0 && hint != null) {
                paintHint(this, g, hint);
            }
        }
    }

    private static void paintHint(JTextField field, Graphics g, String hint) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.smooth(g2);
        g2.setColor(Theme.MUTED);
        g2.setFont(Theme.font(Font.PLAIN, 15));
        Insets in = field.getInsets();
        FontMetrics fm = g2.getFontMetrics();
        int y = (field.getHeight() - fm.getHeight()) / 2 + fm.getAscent();
        g2.drawString(hint, in.left, y);
        g2.dispose();
    }

    /** Lets only text that matches a pattern (and is not too long) into a box, even when pasted. */
    private static final class PatternFilter extends DocumentFilter {
        private final String pattern;
        private final int max;

        PatternFilter(String pattern, int max) {
            this.pattern = pattern;
            this.max = max;
        }

        @Override
        public void insertString(FilterBypass fb, int offset, String text, AttributeSet attr)
                throws BadLocationException {
            replace(fb, offset, 0, text, attr);
        }

        @Override
        public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs)
                throws BadLocationException {
            Document doc = fb.getDocument();
            String now = doc.getText(0, doc.getLength());
            String added = text == null ? "" : text;
            String next = now.substring(0, offset) + added + now.substring(offset + length);
            if (next.length() <= max && next.matches(pattern)) {
                super.replace(fb, offset, length, text, attrs);
            }
        }
    }

    /** The eye button inside a PIN box: shows or hides the PIN. */
    private static final class EyeButton extends JButton {
        private static final long serialVersionUID = 1L;
        private final JPasswordField field;
        private boolean showing;

        EyeButton(JPasswordField field) {
            this.field = field;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setFocusable(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText("Show or hide");
            setPreferredSize(new Dimension(36, 36));
            addActionListener(e -> {
                showing = !showing;
                this.field.setEchoChar(showing ? (char) 0 : '•');
                repaint();
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Icons.paint(g2, showing ? "eye-off" : "eye", (getWidth() - 20) / 2.0, (getHeight() - 20) / 2.0, 20,
                    getModel().isRollover() ? Theme.INDIGO_600 : Theme.MUTED);
            g2.dispose();
        }
    }

    // =====================================================================
    // Tabs, chips and banners
    // =====================================================================

    /** Tabs that look like one rounded switch, for example: Log in | Register | Admin. */
    public static final class Segmented extends JPanel {
        private static final long serialVersionUID = 1L;
        private final Part[] parts;
        private int selected;
        private transient IntConsumer listener;

        public Segmented(String... options) {
            super(new GridLayout(1, options.length, 4, 0));
            setOpaque(false);
            setBorder(new EmptyBorder(4, 4, 4, 4));
            parts = new Part[options.length];
            for (int i = 0; i < options.length; i++) {
                parts[i] = new Part(options[i], i);
                add(parts[i]);
            }
        }

        public void onChange(IntConsumer l) {
            listener = l;
        }

        public int selected() {
            return selected;
        }

        /** Selects a tab; the listener is told only when notify is true. */
        public void select(int index, boolean notify) {
            if (index < 0 || index >= parts.length) {
                return;
            }
            selected = index;
            repaint();
            if (notify && listener != null) {
                listener.accept(index);
            }
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension d = super.getPreferredSize();
            return new Dimension(d.width, 48);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.smooth(g2);
            g2.setColor(new Color(0xEEF1F6));
            g2.fill(round(0, 0, getWidth(), getHeight(), 16));
            g2.dispose();
        }

        /** One tab. */
        private final class Part extends JButton {
            private static final long serialVersionUID = 1L;
            private final int index;

            Part(String text, int index) {
                super(text);
                this.index = index;
                setContentAreaFilled(false);
                setBorderPainted(false);
                setFocusPainted(false);
                setOpaque(false);
                setRolloverEnabled(true);
                setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                addActionListener(e -> select(this.index, true));
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                Theme.smooth(g2);
                boolean on = selected == index;
                if (on) {
                    g2.setColor(new Color(15, 23, 42, 14));
                    g2.fill(round(0, 1.5, getWidth(), getHeight() - 1, 13));
                    g2.setColor(Color.WHITE);
                    g2.fill(round(0, 0, getWidth(), getHeight() - 1.5, 12));
                }
                if (isFocusOwner()) {
                    g2.setColor(Theme.alpha(Theme.INDIGO_500, 120));
                    g2.setStroke(new BasicStroke(1.6f));
                    g2.draw(round(1, 1, getWidth() - 2, getHeight() - 3.5, 12));
                }
                g2.setFont(Theme.font(Font.BOLD, 14));
                g2.setColor(on ? Theme.INDIGO_700 : getModel().isRollover() ? Theme.TEXT : Theme.TEXT_2);
                centreText(g2, getText(), 0, 0, getWidth(), getHeight() - 1.5);
                g2.dispose();
            }
        }
    }

    /** A row of pill buttons where one is selected, for filters such as All | Payments | Failed. */
    public static final class ChipGroup extends JPanel {
        private static final long serialVersionUID = 1L;
        private final Chip[] chips;
        private int selected;
        private transient IntConsumer listener;

        public ChipGroup(String... options) {
            setLayout(new BoxLayout(this, BoxLayout.X_AXIS));
            setOpaque(false);
            chips = new Chip[options.length];
            for (int i = 0; i < options.length; i++) {
                if (i > 0) {
                    add(Box.createHorizontalStrut(8));
                }
                chips[i] = new Chip(options[i], i);
                add(chips[i]);
            }
            add(Box.createHorizontalGlue());
        }

        public void onChange(IntConsumer l) {
            listener = l;
        }

        public int selected() {
            return selected;
        }

        /** One pill button. */
        private final class Chip extends JButton {
            private static final long serialVersionUID = 1L;
            private final int index;

            Chip(String text, int index) {
                super(text);
                this.index = index;
                setContentAreaFilled(false);
                setBorderPainted(false);
                setFocusPainted(false);
                setOpaque(false);
                setRolloverEnabled(true);
                setFont(Theme.font(Font.BOLD, 13));
                setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                addActionListener(e -> {
                    selected = this.index;
                    ChipGroup.this.repaint();
                    if (listener != null) {
                        listener.accept(this.index);
                    }
                });
            }

            @Override
            public Dimension getPreferredSize() {
                FontMetrics fm = getFontMetrics(getFont());
                return new Dimension(fm.stringWidth(getText()) + 30, 34);
            }

            @Override
            public Dimension getMaximumSize() {
                return getPreferredSize();
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                Theme.smooth(g2);
                boolean on = selected == index;
                double w = getWidth();
                double h = getHeight();
                if (on) {
                    g2.setColor(Theme.INDIGO_600);
                    g2.fill(round(0.5, 0.5, w - 1, h - 1, h));
                } else {
                    g2.setColor(getModel().isRollover() ? Theme.SOFT : Color.WHITE);
                    g2.fill(round(0.5, 0.5, w - 1, h - 1, h));
                    g2.setColor(getModel().isRollover() ? Theme.INDIGO_300 : Theme.BORDER);
                    g2.draw(round(0.5, 0.5, w - 1, h - 1, h));
                }
                if (isFocusOwner()) {
                    g2.setColor(Theme.alpha(Theme.INDIGO_500, 140));
                    g2.setStroke(new BasicStroke(1.6f));
                    g2.draw(round(1, 1, w - 2, h - 2, h));
                }
                g2.setFont(getFont());
                g2.setColor(on ? Color.WHITE : Theme.TEXT_2);
                centreText(g2, getText(), 0, 0, w, h);
                g2.dispose();
            }
        }
    }

    /** A coloured message box with an icon, a bold title and a sentence. Kinds: INFO, OK, WARN, ERROR. */
    public static final class Banner extends JPanel {
        private static final long serialVersionUID = 1L;
        public static final int INFO = 0;
        public static final int OK = 1;
        public static final int WARN = 2;
        public static final int ERROR = 3;

        private final IconCircle icon;
        private final JLabel title;
        private final JTextArea text;
        private Color fg = Theme.BLUE;
        private Color bg = Theme.BLUE_BG;

        public Banner() {
            super(new BorderLayout(14, 0));
            setOpaque(false);
            setBorder(new EmptyBorder(14, 16, 14, 18));
            icon = new IconCircle("info", Theme.BLUE, Color.WHITE, 36);
            title = label(" ", Font.BOLD, 14, Theme.TEXT);
            text = paragraph(" ", 13, Theme.TEXT_2);
            JPanel iconBox = new JPanel(new BorderLayout());
            iconBox.setOpaque(false);
            iconBox.add(icon, BorderLayout.NORTH);
            add(iconBox, BorderLayout.WEST);
            JPanel words = new JPanel(new java.awt.GridBagLayout());   // keeps one short line in the middle
            words.setOpaque(false);
            java.awt.GridBagConstraints c = new java.awt.GridBagConstraints();
            c.weightx = 1;
            c.fill = java.awt.GridBagConstraints.HORIZONTAL;
            words.add(column(3, title, text), c);
            add(words, BorderLayout.CENTER);
            setVisible(false);
        }

        /** Shows the banner. An empty title hides the title line. */
        public void show(int kind, String titleText, String message) {
            String iconName;
            switch (kind) {
                case OK:
                    fg = Theme.GREEN;
                    bg = new Color(0xECFDF5);
                    iconName = "check-circle";
                    break;
                case WARN:
                    fg = Theme.AMBER;
                    bg = new Color(0xFFFBEB);
                    iconName = "alert";
                    break;
                case ERROR:
                    fg = Theme.RED;
                    bg = new Color(0xFEF2F2);
                    iconName = "x-circle";
                    break;
                default:
                    fg = Theme.BLUE;
                    bg = new Color(0xF0F9FF);
                    iconName = "info";
                    break;
            }
            icon.set(iconName, fg, Color.WHITE);
            title.setText(titleText == null ? "" : titleText);
            title.setVisible(titleText != null && !titleText.isEmpty());
            title.setForeground(Theme.TEXT);
            text.setText(message == null ? "" : message);
            text.setVisible(message != null && !message.isEmpty());
            setVisible(true);
            revalidate();
            repaint();
        }

        /** Hides the banner. */
        public void hideBanner() {
            setVisible(false);
            revalidate();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.smooth(g2);
            g2.setColor(bg);
            g2.fill(round(0.5, 0.5, getWidth() - 1, getHeight() - 1, 16));
            g2.setColor(Theme.alpha(fg, 60));
            g2.draw(round(0.5, 0.5, getWidth() - 1, getHeight() - 1, 16));
            g2.dispose();
        }
    }

    /** A number tile for dashboards: icon, small label, big value and a caption. */
    public static final class Stat extends JComponent {
        private static final long serialVersionUID = 1L;
        private final String label;
        private final String icon;
        private final Color colour;
        private String value = "-";
        private String caption = "";

        public Stat(String label, String icon, Color colour) {
            this.label = label;
            this.icon = icon;
            this.colour = colour;
            setPreferredSize(new Dimension(190, 124));
        }

        public void set(String newValue, String newCaption) {
            value = newValue == null ? "-" : newValue;
            caption = newCaption == null ? "" : newCaption;
            setToolTipText(label + ": " + value + (caption.isEmpty() ? "" : " (" + caption + ")"));
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.smooth(g2);
            double w = getWidth();
            double h = getHeight();
            g2.setColor(new Color(15, 23, 42, 10));
            g2.fill(round(1, 3, w - 2, h - 3, 20));
            RoundRectangle2D shape = round(0.5, 0.5, w - 1, h - 3.5, 18);
            g2.setColor(Color.WHITE);
            g2.fill(shape);
            g2.setColor(Theme.BORDER);
            g2.draw(shape);
            g2.setColor(Theme.alpha(colour, 26));
            g2.fill(round(18, 18, 34, 34, 20));
            Icons.paint(g2, icon, 18 + 8, 18 + 8, 18, colour);
            g2.setFont(Theme.font(Font.BOLD, 12));
            g2.setColor(Theme.TEXT_2);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(fit(fm, label, w - 76), 62f, (float) (18 + (34 - fm.getHeight()) / 2.0 + fm.getAscent()));
            int size = 24;
            g2.setFont(Theme.font(Font.BOLD, size));
            while (size > 14 && g2.getFontMetrics().stringWidth(value) > w - 36) {
                size--;
                g2.setFont(Theme.font(Font.BOLD, size));
            }
            g2.setColor(Theme.TEXT);
            g2.drawString(value, 18f, 88f);
            g2.setFont(Theme.font(Font.PLAIN, 12));
            g2.setColor(Theme.MUTED);
            fm = g2.getFontMetrics();
            g2.drawString(fit(fm, caption, w - 36), 18f, 108f);
            g2.dispose();
        }
    }

    /** One line in an activity list: icon, title and date on the left, amount and a badge on the right. */
    public static final class ActivityRow extends JPanel {
        private static final long serialVersionUID = 1L;

        public ActivityRow(String icon, Color colour, Color background, String title, String subtitle,
                           String amount, Color amountColour, Component extra) {
            super(new BorderLayout(14, 0));
            setOpaque(false);
            setBorder(new EmptyBorder(11, 2, 11, 4));
            add(new IconCircle(icon, colour, background, 40), BorderLayout.WEST);
            JLabel t = label(title, Font.BOLD, 14, Theme.TEXT);
            JLabel s = label(subtitle, Font.PLAIN, 12, Theme.MUTED);
            add(column(3, t, s), BorderLayout.CENTER);
            JLabel a = label(amount, Font.BOLD, 14, amountColour);
            a.setHorizontalAlignment(SwingConstants.RIGHT);
            JPanel right = new JPanel(new BorderLayout(0, 3));
            right.setOpaque(false);
            right.add(a, BorderLayout.NORTH);
            if (extra != null) {
                JPanel holder = new JPanel(new BorderLayout());
                holder.setOpaque(false);
                holder.add(extra, BorderLayout.EAST);
                right.add(holder, BorderLayout.SOUTH);
            }
            add(right, BorderLayout.EAST);
        }

        @Override
        protected void paintComponent(Graphics g) {
            g.setColor(new Color(0xEEF1F6));
            g.fillRect(56, getHeight() - 1, getWidth() - 56, 1);
        }
    }

    /** A section heading inside a card: bold title on the left and an optional small part on the right. */
    public static JPanel heading(String title, String subtitle, Component right) {
        JPanel p = new JPanel(new BorderLayout(12, 0));
        p.setOpaque(false);
        JLabel t = label(title, Font.BOLD, 17, Theme.TEXT);
        if (subtitle != null) {
            p.add(column(3, t, label(subtitle, Font.PLAIN, 13, Theme.TEXT_2)), BorderLayout.CENTER);
        } else {
            p.add(t, BorderLayout.CENTER);
        }
        if (right != null) {
            JPanel holder = new JPanel(new BorderLayout());
            holder.setOpaque(false);
            holder.add(right, BorderLayout.NORTH);
            p.add(holder, BorderLayout.EAST);
        }
        return p;
    }

    /** A grey box of "label ..... value" lines, used for the previews before paying. */
    public static JPanel preview(String[] keys, JLabel[] values) {
        Card box = new Card(2).fill(Theme.SOFT).line(new Color(0xEDF0F5)).flat();
        box.pad(10, 16, 10, 16);
        for (int i = 0; i < keys.length; i++) {
            if (i > 0) {
                box.add(divider());
            }
            JPanel row = new JPanel(new BorderLayout(12, 0));
            row.setOpaque(false);
            row.setBorder(new EmptyBorder(3, 0, 3, 0));
            row.add(label(keys[i], Font.PLAIN, 14, Theme.TEXT_2), BorderLayout.WEST);
            row.add(values[i], BorderLayout.EAST);
            box.add(row);
        }
        return box;
    }

    /** An icon in a circle with a bold line and a grey line next to it (both wrap when long). */
    public static JPanel infoLine(String icon, Color colour, String title, String text) {
        JPanel row = new JPanel(new BorderLayout(14, 0));
        row.setOpaque(false);
        JPanel iconBox = new JPanel(new BorderLayout());
        iconBox.setOpaque(false);
        iconBox.add(new IconCircle(icon, colour, Theme.alpha(colour, 26), 40), BorderLayout.NORTH);
        row.add(iconBox, BorderLayout.WEST);
        JTextArea heading = paragraph(title, 14, Theme.TEXT);
        heading.setFont(Theme.font(Font.BOLD, 14));
        row.add(column(3, heading, paragraph(text, 13, Theme.TEXT_2)), BorderLayout.CENTER);
        return row;
    }

    /** A small coloured dot, for chart legends. */
    public static final class Dot implements javax.swing.Icon {
        private final Color colour;

        public Dot(Color colour) {
            this.colour = colour;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.smooth(g2);
            g2.setColor(colour);
            g2.fill(new Ellipse2D.Double(x, y + 1, 10, 10));
            g2.dispose();
        }

        @Override
        public int getIconWidth() {
            return 10;
        }

        @Override
        public int getIconHeight() {
            return 12;
        }
    }

    /** A thin grey line to separate parts of a card. */
    public static JComponent divider() {
        JComponent line = new JComponent() {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics g) {
                g.setColor(new Color(0xEEF1F6));
                g.fillRect(0, getHeight() / 2, getWidth(), 1);
            }
        };
        line.setPreferredSize(new Dimension(10, 9));
        return line;
    }

    /** A "label .......... value" line, used for summaries and receipts. */
    public static JPanel keyValue(String key, String value, boolean strong) {
        JPanel p = new JPanel(new BorderLayout(12, 0));
        p.setOpaque(false);
        JLabel k = label(key, Font.PLAIN, 14, Theme.TEXT_2);
        JLabel v = label(value, strong ? Font.BOLD : Font.PLAIN, strong ? 15 : 14, Theme.TEXT);
        v.setHorizontalAlignment(SwingConstants.RIGHT);
        p.add(k, BorderLayout.WEST);
        p.add(v, BorderLayout.EAST);
        return p;
    }
}
