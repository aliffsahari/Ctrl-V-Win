import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JComponent;
import javax.swing.Timer;

/**
 * Pictures made from numbers: the bank-card style balance card, a ring
 * (donut) chart and a bar chart. All are drawn with Java 2D, no libraries.
 *
 * Owner: Rinn (Interface and Quality Developer), Group 6.
 */
public final class Charts {

    /** No objects are made from this class: it only holds the chart classes. */
    private Charts() {
    }

    /**
     * The balance shown like a bank card. When the balance changes, the
     * number counts up or down to the new value.
     */
    public static final class BalanceCard extends JComponent {
        private static final long serialVersionUID = 1L;
        private static final int ANIMATION_MS = 700;

        private final String caption;
        private String owner = "";
        private String idLabel = "ID";
        private String idText = "";
        private String tag = "";
        private boolean frozen;
        private double shown;
        private double from;
        private double target;
        private long startNanos;
        private final Timer timer;

        /** @param caption the small text above the amount, e.g. "Available balance" */
        public BalanceCard(String caption) {
            this.caption = caption;
            setPreferredSize(new Dimension(420, 232));
            timer = new Timer(15, e -> step());
        }

        /** Sets the name, the ID line (e.g. MATRIC 25000001) and a small tag in the corner. */
        public void setOwner(String ownerName, String idWord, String id, String cornerTag) {
            owner = ownerName == null ? "" : ownerName;
            idLabel = idWord == null ? "" : idWord;
            idText = id == null ? "" : id;
            tag = cornerTag == null ? "" : cornerTag;
            repaint();
        }

        public void setFrozen(boolean isFrozen) {
            frozen = isFrozen;
            repaint();
        }

        /**
         * Shows a balance.
         * @param value the new balance
         * @param animate true to count from the old number to the new one
         */
        public void setBalance(double value, boolean animate) {
            target = value;
            if (!animate || Math.abs(target - shown) < 0.005) {
                timer.stop();
                shown = value;
                repaint();
                return;
            }
            from = shown;
            startNanos = System.nanoTime();
            timer.restart();
        }

        private void step() {
            double t = (System.nanoTime() - startNanos) / 1_000_000.0 / ANIMATION_MS;
            if (t >= 1) {
                shown = target;
                timer.stop();
            } else {
                double eased = 1 - Math.pow(1 - t, 3);
                shown = from + (target - from) * eased;
            }
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.smooth(g2);
            double w = getWidth();
            double h = getHeight() - 8;

            // glow under the card
            g2.setColor(Theme.alpha(Theme.INDIGO_600, 40));
            g2.fill(new RoundRectangle2D.Double(10, 12, w - 20, h - 4, 30, 30));

            RoundRectangle2D card = new RoundRectangle2D.Double(0, 0, w, h, 28, 28);
            Color a = frozen ? new Color(0x1E3A5F) : Theme.INDIGO_700;
            Color b = frozen ? new Color(0x3B6E99) : Theme.VIOLET_600;
            g2.setPaint(new GradientPaint(0, 0, a, (float) w, (float) h, b));
            g2.fill(card);

            g2.setClip(card);
            g2.setColor(new Color(255, 255, 255, 22));
            g2.fill(new Ellipse2D.Double(w * 0.58, -h * 0.55, h * 1.25, h * 1.25));
            g2.setColor(new Color(255, 255, 255, 12));
            g2.fill(new Ellipse2D.Double(w * 0.30, h * 0.48, h * 1.05, h * 1.05));
            g2.setClip(null);

            // top line: caption on the left, brand on the right
            Icons.paint(g2, "wallet", 26, 24, 18, new Color(255, 255, 255, 210));
            g2.setFont(Theme.font(Font.PLAIN, 13));
            g2.setColor(new Color(255, 255, 255, 215));
            g2.drawString(caption, 52f, 38f);
            g2.setFont(Theme.font(Font.BOLD, 15));
            FontMetrics fm = g2.getFontMetrics();
            String brand = "Ctrl+V+Win";
            g2.setColor(Color.WHITE);
            g2.drawString(brand, (float) (w - 26 - fm.stringWidth(brand)), 38f);
            if (!tag.isEmpty() || frozen) {
                String t = frozen ? "FROZEN" : tag;
                g2.setFont(Theme.font(Font.BOLD, 10));
                FontMetrics tf = g2.getFontMetrics();
                double tw = tf.stringWidth(t) + (frozen ? 30 : 16);
                double tx = w - 26 - tw;
                g2.setColor(new Color(255, 255, 255, frozen ? 60 : 38));
                g2.fill(new RoundRectangle2D.Double(tx, 48, tw, 20, 20, 20));
                g2.setColor(Color.WHITE);
                if (frozen) {
                    Icons.paint(g2, "snow", tx + 7, 51, 14, Color.WHITE);
                    g2.drawString(t, (float) (tx + 24), (float) (48 + (20 - tf.getHeight()) / 2.0 + tf.getAscent()));
                } else {
                    g2.drawString(t, (float) (tx + 8), (float) (48 + (20 - tf.getHeight()) / 2.0 + tf.getAscent()));
                }
            }

            // the amount: "RM" small, the number big; shrink the number if the card is narrow
            String number = Theme.number(shown);
            g2.setFont(Theme.font(Font.BOLD, 20));
            FontMetrics rmMetrics = g2.getFontMetrics();
            float rmWidth = rmMetrics.stringWidth("RM") + 8;
            int size = 40;
            g2.setFont(Theme.font(Font.BOLD, size));
            while (size > 22 && g2.getFontMetrics().stringWidth(number) > w - 52 - rmWidth) {
                size -= 2;
                g2.setFont(Theme.font(Font.BOLD, size));
            }
            float baseline = (float) (h * 0.47 + 8);
            g2.setColor(Color.WHITE);
            g2.drawString(number, 26f + rmWidth, baseline);
            g2.setFont(Theme.font(Font.BOLD, 20));
            g2.setColor(new Color(255, 255, 255, 220));
            g2.drawString("RM", 26f, baseline);

            // chip and contactless sign
            double chipY = h * 0.47 + 22;
            g2.setPaint(new GradientPaint(26, (float) chipY, new Color(0xFBE7A1), 70, (float) chipY + 32, Theme.GOLD));
            g2.fill(new RoundRectangle2D.Double(26, chipY, 44, 32, 9, 9));
            g2.setColor(new Color(0xB88A1E));
            g2.setStroke(new BasicStroke(1f));
            g2.draw(new Line2D.Double(26, chipY + 11, 70, chipY + 11));
            g2.draw(new Line2D.Double(26, chipY + 21, 70, chipY + 21));
            g2.draw(new Line2D.Double(41, chipY, 41, chipY + 32));
            g2.draw(new Line2D.Double(55, chipY, 55, chipY + 32));
            Icons.paint(g2, "contactless", 80, chipY + 4, 24, new Color(255, 255, 255, 200));

            // bottom line: name on the left, ID on the right
            float bottom = (float) (h - 24);
            g2.setFont(Theme.font(Font.BOLD, 12));
            fm = g2.getFontMetrics();
            String idLine = idText;
            float idX = (float) (w - 26 - fm.stringWidth(idLine));
            g2.setColor(Color.WHITE);
            g2.drawString(idLine, idX, bottom);
            g2.setFont(Theme.font(Font.PLAIN, 10));
            FontMetrics small = g2.getFontMetrics();
            g2.setColor(new Color(255, 255, 255, 185));
            g2.drawString(idLabel, (float) (w - 26 - small.stringWidth(idLabel)), bottom - 16);
            g2.drawString("CARD HOLDER", 26f, bottom - 16);
            g2.setFont(Theme.font(Font.BOLD, 14));
            g2.setColor(Color.WHITE);
            fm = g2.getFontMetrics();
            g2.drawString(Widgets.fit(fm, owner.toUpperCase(), Math.max(60, idX - 26 - 18)), 26f, bottom);
            g2.dispose();
        }
    }

    /** A ring chart: each part of the ring shows a share of the total. */
    public static final class Donut extends JComponent {
        private static final long serialVersionUID = 1L;
        private double[] values = new double[0];
        private Color[] colours = new Color[0];
        private String top = "";
        private String bottom = "";

        public Donut() {
            setPreferredSize(new Dimension(180, 180));
        }

        /**
         * @param newValues one number per part (0 or more)
         * @param newColours one colour per part
         * @param centreTop big text in the middle
         * @param centreBottom small text under it
         */
        public void setData(double[] newValues, Color[] newColours, String centreTop, String centreBottom) {
            values = newValues;
            colours = newColours;
            top = centreTop;
            bottom = centreBottom;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.smooth(g2);
            double d = Math.min(getWidth(), getHeight()) - 6;
            double x0 = (getWidth() - d) / 2.0;
            double y0 = (getHeight() - d) / 2.0;
            double stroke = Math.max(12, d * 0.15);
            double inset = stroke / 2.0;
            g2.setStroke(new BasicStroke((float) stroke, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
            g2.setColor(new Color(0xEEF1F6));
            g2.draw(new Ellipse2D.Double(x0 + inset, y0 + inset, d - stroke, d - stroke));
            double total = 0;
            int parts = 0;
            for (int i = 0; i < values.length; i++) {
                if (values[i] > 0) {
                    total += values[i];
                    parts++;
                }
            }
            if (total > 0) {
                double start = 90;
                double gap = parts > 1 ? 2.0 : 0.0;
                for (int i = 0; i < values.length; i++) {
                    if (values[i] <= 0) {
                        continue;
                    }
                    double extent = 360.0 * values[i] / total;
                    double drawn = Math.max(0.8, extent - gap);
                    g2.setColor(colours[i]);
                    g2.draw(new Arc2D.Double(x0 + inset, y0 + inset, d - stroke, d - stroke,
                            start - gap / 2.0, -drawn, Arc2D.OPEN));
                    start -= extent;
                }
            }
            g2.setColor(Theme.TEXT);
            int size = 18;
            g2.setFont(Theme.font(Font.BOLD, size));
            while (size > 11 && g2.getFontMetrics().stringWidth(top) > d - stroke * 2 - 8) {
                size--;
                g2.setFont(Theme.font(Font.BOLD, size));
            }
            FontMetrics fm = g2.getFontMetrics();
            double cy = getHeight() / 2.0;
            g2.drawString(top, (float) ((getWidth() - fm.stringWidth(top)) / 2.0), (float) (cy + 2));
            g2.setFont(Theme.font(Font.PLAIN, 12));
            g2.setColor(Theme.MUTED);
            fm = g2.getFontMetrics();
            g2.drawString(bottom, (float) ((getWidth() - fm.stringWidth(bottom)) / 2.0), (float) (cy + 20));
            g2.dispose();
        }
    }

    /** A simple bar chart with the value above each bar and the label below it. */
    public static final class BarChart extends JComponent {
        private static final long serialVersionUID = 1L;
        private String[] labels = new String[0];
        private double[] values = new double[0];
        private Color[] colours = new Color[0];
        private boolean money;

        public BarChart() {
            setPreferredSize(new Dimension(320, 230));
        }

        /**
         * @param newLabels the text under each bar
         * @param newValues the height of each bar
         * @param newColours the colour of each bar
         * @param isMoney true to write the values as money (2 decimals)
         */
        public void setData(String[] newLabels, double[] newValues, Color[] newColours, boolean isMoney) {
            labels = newLabels;
            values = newValues;
            colours = newColours;
            money = isMoney;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.smooth(g2);
            double w = getWidth();
            double h = getHeight();
            double top = 28;
            double bottomSpace = 34;
            double chartH = h - top - bottomSpace;
            int n = values.length;
            double max = 0;
            for (int i = 0; i < n; i++) {
                max = Math.max(max, values[i]);
            }
            // light guide lines
            g2.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[] {4f, 4f}, 0f));
            g2.setColor(new Color(0xE5E9F0));
            for (int k = 0; k <= 3; k++) {
                double y = top + chartH * k / 3.0;
                g2.draw(new Line2D.Double(0, y, w, y));
            }
            g2.setStroke(new BasicStroke(1f));
            if (n == 0 || max <= 0) {
                g2.setFont(Theme.font(Font.PLAIN, 13));
                g2.setColor(Theme.MUTED);
                Widgets.centreText(g2, "No data yet", 0, top, w, chartH);
                g2.dispose();
                return;
            }
            double slot = w / n;
            double barW = Math.min(46, slot * 0.52);
            for (int i = 0; i < n; i++) {
                double v = Math.max(0, values[i]);
                double bh = Math.max(v > 0 ? 6 : 0, chartH * v / max);
                double x = i * slot + (slot - barW) / 2.0;
                double y = top + chartH - bh;
                Color c = colours[i % colours.length];
                if (bh > 0) {
                    g2.setPaint(new GradientPaint((float) x, (float) y, Theme.mix(c, Color.WHITE, 0.28),
                            (float) x, (float) (y + bh), c));
                    g2.fill(new RoundRectangle2D.Double(x, y, barW, bh, 12, 12));
                    if (bh > 12) {
                        g2.fillRect((int) Math.round(x), (int) Math.round(y + bh - 6), (int) Math.round(barW), 6);
                    }
                }
                FontMetrics fm;
                if (v > 0) {   // no "0.00" over empty days, so the chart stays clean
                    String valueText = money ? Theme.number(v) : String.valueOf(Math.round(v));
                    g2.setFont(Theme.font(Font.BOLD, 12));
                    g2.setColor(Theme.TEXT);
                    fm = g2.getFontMetrics();
                    String vt = Widgets.fit(fm, valueText, slot - 4);
                    g2.drawString(vt, (float) (i * slot + (slot - fm.stringWidth(vt)) / 2.0), (float) (y - 7));
                }
                g2.setFont(Theme.font(Font.PLAIN, 12));
                g2.setColor(Theme.TEXT_2);
                fm = g2.getFontMetrics();
                String lt = Widgets.fit(fm, labels[i], slot - 4);
                g2.drawString(lt, (float) (i * slot + (slot - fm.stringWidth(lt)) / 2.0), (float) (h - 12));
            }
            g2.dispose();
        }
    }
}
