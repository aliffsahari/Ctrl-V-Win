import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import javax.swing.Icon;

/**
 * Small line icons drawn with Java 2D shapes, so the app needs no image files.
 * Every icon is drawn on a 24 x 24 grid and then scaled to the size asked for.
 *
 * Owner: Rinn (Interface and Quality Developer), Group 6.
 */
public final class Icons {

    /** No objects are made from this class: it only holds static helpers. */
    private Icons() {
    }

    /**
     * Makes a Swing Icon that can be put on a label or button.
     * @param name the icon name, for example "home" or "wallet"
     * @param size the width and height in pixels
     * @param colour the line colour
     * @return the icon
     */
    public static Icon get(String name, int size, Color colour) {
        return new LineIcon(name, size, colour);
    }

    /**
     * Draws an icon at a position.
     * @param g where to draw
     * @param name the icon name
     * @param x left edge
     * @param y top edge
     * @param size width and height in pixels
     * @param colour the line colour
     */
    public static void paint(Graphics2D g, String name, double x, double y, double size, Color colour) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.smooth(g2);
        g2.translate(x, y);
        g2.scale(size / 24.0, size / 24.0);
        g2.setColor(colour);
        g2.setStroke(new BasicStroke(1.9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        draw(g2, name == null ? "" : name);
        g2.dispose();
    }

    /** The app logo (white wallet on an indigo-violet square) as a picture, used for the window icon. */
    public static BufferedImage logo(int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        Theme.smooth(g);
        g.setPaint(new java.awt.GradientPaint(0, 0, Theme.INDIGO_600, size, size, Theme.VIOLET_600));
        g.fill(new RoundRectangle2D.Double(0, 0, size, size, size * 0.42, size * 0.42));
        paint(g, "wallet", size * 0.2, size * 0.2, size * 0.6, Color.WHITE);
        g.dispose();
        return img;
    }

    /** Draws one icon on the 24 x 24 grid. Unknown names draw nothing. */
    private static void draw(Graphics2D g, String name) {
        switch (name) {
            case "home":
                g.draw(path(3.5, 11, 12, 3.8, 20.5, 11));
                g.draw(path(5.5, 9.5, 5.5, 20, 18.5, 20, 18.5, 9.5));
                g.draw(path(10, 20, 10, 14.5, 14, 14.5, 14, 20));
                break;
            case "wallet":
                g.draw(new RoundRectangle2D.Double(3, 6.5, 18, 13.5, 5, 5));
                g.draw(path(5.5, 6.5, 15.5, 3.5, 17, 6.5));
                g.draw(new RoundRectangle2D.Double(14.5, 11, 6.5, 4.5, 3, 3));
                g.fill(new Ellipse2D.Double(16.6, 12.5, 1.6, 1.6));
                break;
            case "plus":
                g.draw(new Ellipse2D.Double(3, 3, 18, 18));
                g.draw(new Line2D.Double(12, 8, 12, 16));
                g.draw(new Line2D.Double(8, 12, 16, 12));
                break;
            case "store":
                Path2D roof = path(3.5, 9.5, 5, 4.5, 19, 4.5, 20.5, 9.5);
                roof.closePath();
                g.draw(roof);
                g.draw(path(5, 9.5, 5, 20, 19, 20, 19, 9.5));
                g.draw(path(10, 20, 10, 15, 14, 15, 14, 20));
                g.draw(new Arc2D.Double(3.5, 7.4, 5.67, 4.2, 180, 180, Arc2D.OPEN));
                g.draw(new Arc2D.Double(9.17, 7.4, 5.67, 4.2, 180, 180, Arc2D.OPEN));
                g.draw(new Arc2D.Double(14.83, 7.4, 5.67, 4.2, 180, 180, Arc2D.OPEN));
                break;
            case "send":
                Path2D plane = path(21, 3, 14.5, 21, 11, 13, 3, 9.5);
                plane.closePath();
                g.draw(plane);
                g.draw(new Line2D.Double(21, 3, 11, 13));
                break;
            case "clock":
                g.draw(new Ellipse2D.Double(3, 3, 18, 18));
                g.draw(path(12, 7.5, 12, 12, 15.5, 14));
                break;
            case "sparkle":
                g.fill(star(10.5, 12.5, 8));
                g.fill(star(18.5, 5.5, 3.2));
                break;
            case "file":
                Path2D page = path(6, 3, 14, 3, 19, 8, 19, 21, 6, 21);
                page.closePath();
                g.draw(page);
                g.draw(path(14, 3, 14, 8, 19, 8));
                g.draw(new Line2D.Double(9, 13, 16, 13));
                g.draw(new Line2D.Double(9, 16.8, 14, 16.8));
                break;
            case "logout":
                g.draw(path(10, 4, 5.5, 4, 5.5, 20, 10, 20));
                g.draw(new Line2D.Double(10.5, 12, 20.5, 12));
                g.draw(path(16.5, 8, 20.5, 12, 16.5, 16));
                break;
            case "user":
                g.draw(new Ellipse2D.Double(8.5, 3.5, 7, 7));
                g.draw(curve(4.5, 20.5, 4.5, 15.5, 8, 13.5, 12, 13.5, 16, 13.5, 19.5, 15.5, 19.5, 20.5));
                break;
            case "users":
                g.draw(new Ellipse2D.Double(5.5, 4, 7, 7));
                g.draw(curve(2.5, 20, 2.5, 15.8, 5.5, 13.8, 9, 13.8, 12.5, 13.8, 15.5, 15.8, 15.5, 20));
                g.draw(new Arc2D.Double(12.6, 4.1, 6.8, 6.8, -120, 230, Arc2D.OPEN));
                Path2D shoulder = new Path2D.Double();
                shoulder.moveTo(17.2, 13.9);
                shoulder.curveTo(19.7, 14.5, 21.5, 16.5, 21.5, 20);
                g.draw(shoulder);
                break;
            case "user-plus":
                g.draw(new Ellipse2D.Double(5, 3.5, 7, 7));
                g.draw(curve(1.5, 20.5, 1.5, 15.5, 5, 13.5, 8.5, 13.5, 12, 13.5, 15.5, 15.5, 15.5, 20.5));
                g.draw(new Line2D.Double(19, 8, 19, 14));
                g.draw(new Line2D.Double(16, 11, 22, 11));
                break;
            case "chart":
                g.draw(new Line2D.Double(3.5, 20.5, 20.5, 20.5));
                g.draw(new RoundRectangle2D.Double(5.5, 12, 3.2, 8.5, 1.6, 1.6));
                g.draw(new RoundRectangle2D.Double(10.4, 5.5, 3.2, 15, 1.6, 1.6));
                g.draw(new RoundRectangle2D.Double(15.3, 9.5, 3.2, 11, 1.6, 1.6));
                break;
            case "lock":
                g.draw(new RoundRectangle2D.Double(5, 10.5, 14, 10.5, 4, 4));
                g.draw(new Arc2D.Double(8, 3.5, 8, 8, 0, 180, Arc2D.OPEN));
                g.draw(new Line2D.Double(8, 7.5, 8, 10.5));
                g.draw(new Line2D.Double(16, 7.5, 16, 10.5));
                g.fill(new Ellipse2D.Double(10.7, 14.4, 2.6, 2.6));
                break;
            case "eye":
                g.draw(curve(2.5, 12, 5.5, 6.5, 18.5, 6.5, 21.5, 12, 18.5, 17.5, 5.5, 17.5, 2.5, 12));
                g.draw(new Ellipse2D.Double(9, 9, 6, 6));
                break;
            case "eye-off":
                g.draw(curve(2.5, 12, 5.5, 6.5, 18.5, 6.5, 21.5, 12, 18.5, 17.5, 5.5, 17.5, 2.5, 12));
                g.draw(new Ellipse2D.Double(9, 9, 6, 6));
                g.draw(new Line2D.Double(4, 4, 20, 20));
                break;
            case "snow":
                for (int i = 0; i < 3; i++) {
                    Graphics2D r = (Graphics2D) g.create();
                    r.rotate(Math.toRadians(i * 60), 12, 12);
                    r.draw(new Line2D.Double(12, 3, 12, 21));
                    r.draw(path(9.6, 4.8, 12, 7, 14.4, 4.8));
                    r.draw(path(9.6, 19.2, 12, 17, 14.4, 19.2));
                    r.dispose();
                }
                break;
            case "sun":
                g.draw(new Ellipse2D.Double(8, 8, 8, 8));
                for (int i = 0; i < 8; i++) {
                    double a = Math.toRadians(i * 45);
                    g.draw(new Line2D.Double(12 + Math.cos(a) * 6.8, 12 + Math.sin(a) * 6.8,
                            12 + Math.cos(a) * 9.3, 12 + Math.sin(a) * 9.3));
                }
                break;
            case "check":
                g.draw(path(5, 12.5, 9.8, 17.2, 19, 7.2));
                break;
            case "check-circle":
                g.draw(new Ellipse2D.Double(3, 3, 18, 18));
                g.draw(path(8, 12.3, 11, 15.2, 16.3, 9.4));
                break;
            case "alert":
                Path2D tri = path(12, 3.5, 21.5, 20, 2.5, 20);
                tri.closePath();
                g.draw(tri);
                g.draw(new Line2D.Double(12, 9.5, 12, 14));
                g.fill(new Ellipse2D.Double(10.9, 16, 2.2, 2.2));
                break;
            case "x-circle":
                g.draw(new Ellipse2D.Double(3, 3, 18, 18));
                g.draw(new Line2D.Double(9, 9, 15, 15));
                g.draw(new Line2D.Double(15, 9, 9, 15));
                break;
            case "info":
                g.draw(new Ellipse2D.Double(3, 3, 18, 18));
                g.draw(new Line2D.Double(12, 11, 12, 16.5));
                g.fill(new Ellipse2D.Double(10.9, 6.9, 2.2, 2.2));
                break;
            case "refund":
                g.draw(path(9, 14, 4, 9, 9, 4));
                Path2D back = new Path2D.Double();
                back.moveTo(4, 9);
                back.lineTo(14.5, 9);
                back.curveTo(18, 9, 20.5, 11.5, 20.5, 14.75);
                back.curveTo(20.5, 18, 18, 20.5, 14.5, 20.5);
                back.lineTo(11, 20.5);
                g.draw(back);
                break;
            case "calendar":
                g.draw(new RoundRectangle2D.Double(3.5, 5, 17, 15.5, 4, 4));
                g.draw(new Line2D.Double(3.5, 10, 20.5, 10));
                g.draw(new Line2D.Double(8, 3, 8, 7));
                g.draw(new Line2D.Double(16, 3, 16, 7));
                break;
            case "trash":
                g.draw(new Line2D.Double(4, 6.5, 20, 6.5));
                g.draw(path(9, 6.5, 9.5, 3.5, 14.5, 3.5, 15, 6.5));
                g.draw(path(6, 6.5, 7, 20.5, 17, 20.5, 18, 6.5));
                g.draw(new Line2D.Double(10, 10.5, 10, 16.5));
                g.draw(new Line2D.Double(14, 10.5, 14, 16.5));
                break;
            case "trend":
                g.draw(path(3, 17, 9, 11, 13, 15, 21, 7));
                g.draw(path(15.5, 7, 21, 7, 21, 12.5));
                break;
            case "percent":
                g.draw(new Line2D.Double(19, 5, 5, 19));
                g.draw(new Ellipse2D.Double(4, 4, 5, 5));
                g.draw(new Ellipse2D.Double(15, 15, 5, 5));
                break;
            case "receipt":
                Path2D slip = path(5.5, 3, 18.5, 3, 18.5, 21, 16.3, 19.5, 14.1, 21, 12, 19.5, 9.9, 21, 7.7, 19.5, 5.5, 21);
                slip.closePath();
                g.draw(slip);
                g.draw(new Line2D.Double(8.5, 8, 15.5, 8));
                g.draw(new Line2D.Double(8.5, 11.5, 15.5, 11.5));
                g.draw(new Line2D.Double(8.5, 15, 12.5, 15));
                break;
            case "shield":
                Path2D shield = new Path2D.Double();
                shield.moveTo(12, 3);
                shield.lineTo(19.5, 6);
                shield.lineTo(19.5, 11.5);
                shield.curveTo(19.5, 16, 16.5, 19.5, 12, 21);
                shield.curveTo(7.5, 19.5, 4.5, 16, 4.5, 11.5);
                shield.lineTo(4.5, 6);
                shield.closePath();
                g.draw(shield);
                g.draw(path(8.8, 12, 11.2, 14.4, 15.4, 10));
                break;
            case "card":
                g.draw(new RoundRectangle2D.Double(2.5, 5, 19, 14, 4, 4));
                g.draw(new Line2D.Double(2.5, 9.5, 21.5, 9.5));
                g.draw(new Line2D.Double(6, 15, 10, 15));
                break;
            case "grid":
                g.draw(new RoundRectangle2D.Double(3.5, 3.5, 7, 7, 2.5, 2.5));
                g.draw(new RoundRectangle2D.Double(13.5, 3.5, 7, 7, 2.5, 2.5));
                g.draw(new RoundRectangle2D.Double(3.5, 13.5, 7, 7, 2.5, 2.5));
                g.draw(new RoundRectangle2D.Double(13.5, 13.5, 7, 7, 2.5, 2.5));
                break;
            case "folder":
                Path2D folder = path(3, 6.5, 3, 18.5, 21, 18.5, 21, 8.5, 11.5, 8.5, 9.5, 5.5, 4, 5.5);
                folder.closePath();
                g.draw(folder);
                break;
            case "contactless":
                g.draw(new Arc2D.Double(4, 7, 10, 10, -50, 100, Arc2D.OPEN));
                g.draw(new Arc2D.Double(1.5, 4.5, 15, 15, -50, 100, Arc2D.OPEN));
                g.draw(new Arc2D.Double(-1, 2, 20, 20, -50, 100, Arc2D.OPEN));
                break;
            default:
                break;
        }
    }

    /** A line through the given points: x1, y1, x2, y2, ... */
    private static Path2D path(double... xy) {
        Path2D p = new Path2D.Double();
        p.moveTo(xy[0], xy[1]);
        for (int i = 2; i + 1 < xy.length; i += 2) {
            p.lineTo(xy[i], xy[i + 1]);
        }
        return p;
    }

    /** A start point followed by groups of 3 points for cubic curves. */
    private static Path2D curve(double... xy) {
        Path2D p = new Path2D.Double();
        p.moveTo(xy[0], xy[1]);
        for (int i = 2; i + 5 < xy.length; i += 6) {
            p.curveTo(xy[i], xy[i + 1], xy[i + 2], xy[i + 3], xy[i + 4], xy[i + 5]);
        }
        return p;
    }

    /** A four-pointed "sparkle" star with curved sides. */
    private static Path2D star(double cx, double cy, double r) {
        double k = r * 0.16;
        Path2D p = new Path2D.Double();
        p.moveTo(cx, cy - r);
        p.quadTo(cx + k, cy - k, cx + r, cy);
        p.quadTo(cx + k, cy + k, cx, cy + r);
        p.quadTo(cx - k, cy + k, cx - r, cy);
        p.quadTo(cx - k, cy - k, cx, cy - r);
        p.closePath();
        return p;
    }

    /** A Swing Icon that draws one of the line icons above. */
    private static final class LineIcon implements Icon {
        private final String name;
        private final int size;
        private final Color colour;

        LineIcon(String name, int size, Color colour) {
            this.name = name;
            this.size = size;
            this.colour = colour;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            paint((Graphics2D) g, name, x, y, size, colour);
        }

        @Override
        public int getIconWidth() {
            return size;
        }

        @Override
        public int getIconHeight() {
            return size;
        }
    }
}
