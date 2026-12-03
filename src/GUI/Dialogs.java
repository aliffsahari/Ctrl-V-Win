import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.JPanel;
import javax.swing.JRootPane;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;

/**
 * Pop-up windows: "Are you sure?" questions, receipts after money moves,
 * messages, and small notices (toasts) that disappear by themselves.
 *
 * Owner: Rinn (Interface and Quality Developer), Group 6.
 */
public final class Dialogs {

    /** Kinds of toast. */
    public static final int OK = 0;
    public static final int ERROR = 1;
    public static final int INFO = 2;

    /** Width of every dialog in pixels. */
    private static final int DIALOG_WIDTH = 460;

    /** The toast on screen right now (only one at a time). */
    private static Toast current;

    /** No objects are made from this class: it only holds static helpers. */
    private Dialogs() {
    }

    /**
     * Asks the user to confirm an action, showing the details as "label: value" rows.
     * @param parent any part of the window
     * @param title the question, e.g. "Confirm payment"
     * @param message one sentence, e.g. "Pay RM 12.50 to Embun Cafe?"
     * @param rows details, each {label, value}
     * @param okText text of the confirm button
     * @param danger true for actions that cannot be undone (red button, Cancel is the default)
     * @return true if the user confirmed
     */
    public static boolean confirm(Component parent, String title, String message, String[][] rows,
                                  String okText, boolean danger) {
        final boolean[] answer = {false};
        JDialog d = newDialog(parent);
        Widgets.IconCircle icon = danger
                ? new Widgets.IconCircle("alert", Theme.RED, Theme.RED_BG, 54)
                : new Widgets.IconCircle("shield", Theme.INDIGO_600, Theme.INDIGO_50, 54);
        Widgets.Btn cancel = new Widgets.Btn("Cancel", Widgets.Btn.OUTLINE);
        Widgets.Btn ok = new Widgets.Btn(okText, danger ? Widgets.Btn.DANGER : Widgets.Btn.PRIMARY);
        cancel.setName("dialog.cancel");
        ok.setName("dialog.ok");
        cancel.addActionListener(e -> d.dispose());
        ok.addActionListener(e -> {
            answer[0] = true;
            d.dispose();
        });
        d.setContentPane(body(icon, title, message, rows, Widgets.row(10, cancel, ok)));
        d.getRootPane().setDefaultButton(danger ? cancel : ok);
        show(d, parent);
        return answer[0];
    }

    /**
     * Shows a receipt with a green tick after money has moved.
     * @param rows details, each {label, value}
     */
    public static void receipt(Component parent, String title, String message, String[][] rows) {
        JDialog d = newDialog(parent);
        Tick tick = new Tick();
        Widgets.Btn done = new Widgets.Btn("Done", Widgets.Btn.PRIMARY).icon("check");
        done.setName("dialog.ok");
        done.addActionListener(e -> d.dispose());
        d.setContentPane(body(tick, title, message, rows, Widgets.row(10, done)));
        d.getRootPane().setDefaultButton(done);
        tick.start();
        show(d, parent);
    }

    /** Makes an empty modal dialog that closes with the Esc key. */
    private static JDialog newDialog(Component parent) {
        Window owner = parent == null ? null : SwingUtilities.getWindowAncestor(parent);
        if (owner == null && parent instanceof Window) {
            owner = (Window) parent;
        }
        // the window's own title bar shows the app name; the question itself is the big heading inside
        JDialog d = new JDialog(owner, "Student E-Wallet", Dialog.ModalityType.APPLICATION_MODAL);
        d.setName("dialog");
        d.setResizable(false);
        d.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        JRootPane root = d.getRootPane();
        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "close");
        root.getActionMap().put("close", new AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                d.dispose();
            }
        });
        return d;
    }

    /** The inside of every dialog: icon, title, message, detail rows and the buttons. */
    private static JPanel body(JComponent icon, String title, String message, String[][] rows, JPanel buttons) {
        JPanel content = new JPanel(new BorderLayout(0, 18));
        content.setBackground(Color.WHITE);
        content.setBorder(new EmptyBorder(26, 28, 22, 28));

        JPanel iconRow = new JPanel(new BorderLayout());
        iconRow.setOpaque(false);
        iconRow.add(icon, BorderLayout.WEST);
        JLabel heading = Widgets.label(title, Font.BOLD, 20, Theme.TEXT);
        heading.setName("dialog.heading");
        JTextArea words = Widgets.paragraph(message == null ? "" : message, 14, Theme.TEXT_2);
        words.setName("dialog.message");
        JPanel top = Widgets.column(10, iconRow, heading, words);

        JPanel middle = null;
        if (rows != null && rows.length > 0) {
            Widgets.Card details = new Widgets.Card(4).fill(Theme.SOFT).line(new Color(0xEDF0F5)).flat();
            details.pad(10, 16, 10, 16);
            for (int i = 0; i < rows.length; i++) {
                if (i > 0) {
                    details.add(Widgets.divider());
                }
                boolean strong = i == rows.length - 1;
                details.add(Widgets.keyValue(rows[i][0], rows[i][1], strong));
            }
            middle = details;
        }

        JPanel buttonRow = new JPanel(new BorderLayout());
        buttonRow.setOpaque(false);
        buttonRow.add(buttons, BorderLayout.EAST);
        buttons.remove(buttons.getComponentCount() - 1);   // drop the glue so the buttons sit on the right

        content.add(top, BorderLayout.NORTH);
        if (middle != null) {
            content.add(middle, BorderLayout.CENTER);
        }
        content.add(buttonRow, BorderLayout.SOUTH);
        return content;
    }

    /** Sizes the dialog to fit its text, centres it on the window and shows it (waits until closed). */
    private static void show(JDialog d, Component parent) {
        JPanel content = (JPanel) d.getContentPane();
        content.setPreferredSize(new Dimension(DIALOG_WIDTH, 220));
        d.pack();   // first pass: gives every part its width, so wrapped text knows how tall it is
        for (int pass = 0; pass < 2; pass++) {
            content.setPreferredSize(null);
            Dimension pref = content.getPreferredSize();
            content.setPreferredSize(new Dimension(DIALOG_WIDTH, pref.height));
            d.pack();
        }
        d.setLocationRelativeTo(parent == null ? null : SwingUtilities.getWindowAncestor(parent));
        d.setVisible(true);
    }

    // =====================================================================
    // Toasts: small notices in the top-right corner that fade away
    // =====================================================================

    /**
     * Shows a small notice in the top-right corner of the window for about 3 seconds.
     * @param kind OK (green tick), ERROR (red cross) or INFO (blue i)
     */
    public static void toast(JFrame frame, String text, int kind) {
        if (frame == null) {
            return;
        }
        JLayeredPane layers = frame.getLayeredPane();
        if (current != null) {
            current.close();
        }
        Toast t = new Toast(text, kind);
        Dimension d = t.getPreferredSize();
        t.setBounds(Math.max(10, layers.getWidth() - d.width - 26), Math.max(10, layers.getHeight() - d.height - 26),
                d.width, d.height);
        layers.add(t, JLayeredPane.POPUP_LAYER);
        current = t;
        t.start();
    }

    /** The notice itself. It fades in, waits, fades out and removes itself. */
    private static final class Toast extends JPanel {
        private static final long serialVersionUID = 1L;
        private static final int SHOW_MS = 3200;
        private final Timer timer;
        private final long born = System.currentTimeMillis();
        private float opacity;
        private final Color accent;

        Toast(String text, int kind) {
            super(new BorderLayout(12, 0));
            setOpaque(false);
            setName("toast");
            setBorder(new EmptyBorder(14, 16, 14, 18));
            // Dialogs.ERROR must be written in full here: inside a Swing class, ERROR alone means
            // ImageObserver.ERROR (64), a different constant that every component inherits
            String icon = kind == Dialogs.OK ? "check-circle" : kind == Dialogs.ERROR ? "x-circle" : "info";
            accent = kind == Dialogs.OK ? new Color(0x34D399)
                    : kind == Dialogs.ERROR ? new Color(0xF87171) : new Color(0x7DD3FC);
            JLabel iconLabel = new JLabel(Icons.get(icon, 22, accent));
            JTextArea words = Widgets.paragraph(text, 14, Color.WHITE);
            words.setName("toast.text");
            words.setSize(300, 10);
            add(iconLabel, BorderLayout.WEST);
            add(words, BorderLayout.CENTER);
            Dimension wordsSize = words.getPreferredSize();
            setPreferredSize(new Dimension(Math.min(390, Math.max(220, wordsSize.width + 70)), wordsSize.height + 30));
            timer = new Timer(16, e -> tick());
        }

        void start() {
            timer.start();
        }

        private void tick() {
            long age = System.currentTimeMillis() - born;
            if (age < 180) {
                opacity = age / 180f;
            } else if (age < SHOW_MS) {
                opacity = 1f;
            } else if (age < SHOW_MS + 350) {
                opacity = 1f - (age - SHOW_MS) / 350f;
            } else {
                close();
                return;
            }
            repaint();
        }

        void close() {
            timer.stop();
            Container parent = getParent();
            if (parent != null) {
                parent.remove(this);
                parent.repaint(getX(), getY(), getWidth(), getHeight());
            }
            if (current == this) {
                current = null;
            }
        }

        @Override
        public void paint(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0f, Math.min(1f, opacity))));
            super.paint(g2);
            g2.dispose();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.smooth(g2);
            g2.setColor(new Color(15, 23, 42, 40));
            g2.fill(new RoundRectangle2D.Double(2, 4, getWidth() - 4, getHeight() - 4, 18, 18));
            g2.setColor(Theme.INDIGO_950);
            g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight() - 3, 18, 18));
            g2.setColor(accent);
            g2.fill(new RoundRectangle2D.Double(0, 0, 5, getHeight() - 3, 5, 5));
            g2.dispose();
        }
    }

    /** A green circle whose tick draws itself, for receipts. */
    private static final class Tick extends JComponent {
        private static final long serialVersionUID = 1L;
        private final Timer timer;
        private long started;
        private double progress;

        Tick() {
            setPreferredSize(new Dimension(58, 58));
            timer = new Timer(16, e -> {
                progress = Math.min(1.0, (System.currentTimeMillis() - started) / 550.0);
                repaint();
                if (progress >= 1.0) {
                    ((Timer) e.getSource()).stop();
                }
            });
        }

        void start() {
            started = System.currentTimeMillis();
            timer.start();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.smooth(g2);
            double grow = Math.min(1.0, progress * 2.2);
            double size = 58 * (0.6 + 0.4 * grow);
            double off = (58 - size) / 2.0;
            g2.setColor(Theme.GREEN_BG);
            g2.fill(new Ellipse2D.Double(off, off, size, size));
            g2.setColor(new Color(0x10B981));
            g2.fill(new Ellipse2D.Double(off + size * 0.14, off + size * 0.14, size * 0.72, size * 0.72));
            double t = Math.max(0, (progress - 0.3) / 0.7);
            if (t > 0) {
                double[][] p = {{17.5, 30}, {25.5, 37.5}, {40.5, 22}};
                double first = Math.hypot(p[1][0] - p[0][0], p[1][1] - p[0][1]);
                double second = Math.hypot(p[2][0] - p[1][0], p[2][1] - p[1][1]);
                double drawn = t * (first + second);
                Path2D path = new Path2D.Double();
                path.moveTo(p[0][0], p[0][1]);
                if (drawn <= first) {
                    double k = drawn / first;
                    path.lineTo(p[0][0] + (p[1][0] - p[0][0]) * k, p[0][1] + (p[1][1] - p[0][1]) * k);
                } else {
                    double k = (drawn - first) / second;
                    path.lineTo(p[1][0], p[1][1]);
                    path.lineTo(p[1][0] + (p[2][0] - p[1][0]) * k, p[1][1] + (p[2][1] - p[1][1]) * k);
                }
                g2.setColor(Color.WHITE);
                g2.setStroke(new BasicStroke(3.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.draw(path);
            }
            g2.dispose();
        }
    }
}
