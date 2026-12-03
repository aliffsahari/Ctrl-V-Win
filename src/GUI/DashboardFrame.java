import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

/**
 * The frame shared by the student, merchant and admin screens: the dark menu
 * on the left (sidebar), the title bar at the top and the pages in the middle.
 * StudentFrame, MerchantFrame and AdminFrame extend this class (inheritance),
 * and each one fills the pages in its own way (polymorphism: refreshPage).
 *
 * Owner: Rinn (Interface and Quality Developer), Group 6.
 */
public abstract class DashboardFrame extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final int MAX_PAGES = 12;

    /** The app (to change screens and log out). */
    protected final transient WalletGUI app;
    /** Does every action with the console's rules and saves the data. */
    protected final transient WalletService service;

    private final Sidebar sidebar;
    private final TopBar topBar;
    private final CardLayout cards = new CardLayout();
    private final JPanel pageHost = new JPanel(cards);
    private final String[] keys = new String[MAX_PAGES];
    private final String[] titles = new String[MAX_PAGES];
    private final String[] subtitles = new String[MAX_PAGES];
    private int pageCount;
    private String current = "";

    /**
     * Builds the sidebar and the title bar.
     * @param personName shown in the sidebar
     * @param idLine the second line under the name, e.g. "Matric 25000001"
     * @param role STUDENT, MERCHANT or ADMIN
     * @param roleIcon the icon next to the role
     */
    @SuppressWarnings("this-escape")   // the screens that extend this class do not override JPanel's methods
    protected DashboardFrame(WalletGUI app, WalletService service, String personName, String idLine,
                             String role, String roleIcon) {
        super(new BorderLayout());
        this.app = app;
        this.service = service;
        setBackground(Theme.BG);
        sidebar = new Sidebar(personName, idLine, role, roleIcon);
        sidebar.logout.addActionListener(e -> app.logout());
        topBar = new TopBar();
        pageHost.setBackground(Theme.BG);
        JPanel main = new JPanel(new BorderLayout());
        main.setBackground(Theme.BG);
        main.add(topBar, BorderLayout.NORTH);
        main.add(pageHost, BorderLayout.CENTER);
        add(sidebar, BorderLayout.WEST);
        add(main, BorderLayout.CENTER);
        updateSaved();
    }

    /**
     * Adds a page and its button in the sidebar.
     * @param key a short name for the page, e.g. "home"
     * @param navText the sidebar button text
     * @param icon the sidebar button icon
     * @param title the big title in the title bar
     * @param subtitle the line under the title
     * @param page the page itself (it is put in a scroll pane)
     */
    protected final void addPage(String key, String navText, String icon, String title, String subtitle,
                                 JComponent page) {
        keys[pageCount] = key;
        titles[pageCount] = title;
        subtitles[pageCount] = subtitle;
        pageCount++;
        pageHost.add(Widgets.scroll(page), key);
        sidebar.addItem(key, navText, icon, () -> showPage(key));
    }

    /** Opens a page: highlights its sidebar button, sets the title and reloads its numbers. */
    public final void showPage(String key) {
        int index = -1;
        for (int i = 0; i < pageCount; i++) {
            if (keys[i].equals(key)) {
                index = i;
            }
        }
        if (index == -1) {
            return;
        }
        current = key;
        cards.show(pageHost, key);
        sidebar.setActive(key);
        topBar.setTitle(titles[index], subtitles[index]);
        refreshPage(key);
        updateSaved();
    }

    /** @return the key of the page on screen */
    public final String currentPage() {
        return current;
    }

    /** Reloads the numbers and lists of one page from the data. Each screen does this its own way. */
    protected abstract void refreshPage(String key);

    /** Updates the "Saved" chip in the title bar. */
    protected final void updateSaved() {
        topBar.setSaved(service.lastSaveOk(), service.lastSaveTime());
    }

    /** Shows a small notice in the top-right corner. */
    protected final void toast(String text, int kind) {
        Dialogs.toast(window(), text, kind);
    }

    /** @return the main window */
    protected final JFrame window() {
        return app.frame();
    }

    /** Opens the reports folder in the computer's file browser (Explorer, Finder...). */
    protected final void openReportsFolder() {
        try {
            java.awt.Desktop.getDesktop().open(new java.io.File("reports"));
        } catch (java.io.IOException | RuntimeException e) {
            toast("Could not open the folder. It is the reports folder inside the project.", Dialogs.ERROR);
        }
    }

    /** True when this computer can open a folder for the user. */
    protected static boolean canOpenFolders() {
        return java.awt.Desktop.isDesktopSupported()
                && java.awt.Desktop.getDesktop().isSupported(java.awt.Desktop.Action.OPEN);
    }

    // =====================================================================
    // Sidebar
    // =====================================================================

    /** The dark menu on the left: logo, the person, the page buttons and Log out. */
    private static final class Sidebar extends JPanel {
        private static final long serialVersionUID = 1L;
        private final JPanel nav = Widgets.column(4);
        private final NavButton[] items = new NavButton[MAX_PAGES];
        private int count;
        final NavButton logout;

        Sidebar(String personName, String idLine, String role, String roleIcon) {
            super(new BorderLayout(0, 16));
            setOpaque(true);
            setPreferredSize(new Dimension(250, 600));
            setBorder(new EmptyBorder(22, 16, 18, 16));

            JPanel brand = Widgets.row(12, new LogoMark(42),
                    Widgets.column(1, Widgets.label("Student E-Wallet", Font.BOLD, 16, Color.WHITE),
                            Widgets.label("by Ctrl+V+Win", Font.PLAIN, 12, new Color(255, 255, 255, 160))));

            JPanel profile = new ProfileBox(personName, idLine, role, roleIcon);
            JLabel menu = Widgets.label("MENU", Font.BOLD, 11, new Color(255, 255, 255, 120));
            menu.setBorder(new EmptyBorder(4, 10, 0, 0));
            add(Widgets.column(16, brand, profile, menu, nav), BorderLayout.NORTH);

            logout = new NavButton("logout", "Log out", "logout");
            logout.setName("nav.logout");
            JLabel safe = Widgets.label("Data is saved after every change", Font.PLAIN, 11,
                    new Color(255, 255, 255, 120));
            safe.setIcon(Icons.get("shield", 14, new Color(255, 255, 255, 120)));
            safe.setIconTextGap(6);
            safe.setBorder(new EmptyBorder(0, 10, 0, 0));
            add(Widgets.column(8, safe, logout), BorderLayout.SOUTH);
        }

        void addItem(String key, String text, String icon, Runnable action) {
            NavButton b = new NavButton(key, text, icon);
            b.setName("nav." + key);
            b.addActionListener(e -> action.run());
            items[count] = b;
            count++;
            nav.add(b);
        }

        void setActive(String key) {
            for (int i = 0; i < count; i++) {
                items[i].setActive(items[i].key.equals(key));
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.smooth(g2);
            int w = getWidth();
            int h = getHeight();
            g2.setPaint(new GradientPaint(0, 0, Theme.INDIGO_950, 0, h, Theme.INDIGO_800));
            g2.fillRect(0, 0, w, h);
            g2.setColor(new Color(255, 255, 255, 10));
            g2.fill(new Ellipse2D.Double(-w * 0.5, h - w * 0.9, w * 1.4, w * 1.4));
            g2.setColor(new Color(124, 58, 237, 45));
            g2.fill(new Ellipse2D.Double(w * 0.35, -w * 0.45, w * 1.1, w * 1.1));
            g2.dispose();
        }
    }

    /** The app logo: a white wallet on an indigo-violet rounded square. */
    static final class LogoMark extends JComponent {
        private static final long serialVersionUID = 1L;
        private final int size;

        LogoMark(int size) {
            this.size = size;
            setPreferredSize(new Dimension(size, size));
            setMaximumSize(new Dimension(size, size));
            setMinimumSize(new Dimension(size, size));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.smooth(g2);
            g2.setPaint(new GradientPaint(0, 0, Theme.INDIGO_500, size, size, Theme.VIOLET_600));
            g2.fill(Widgets.round(0, 0, size, size, size * 0.42));
            g2.setColor(new Color(255, 255, 255, 40));
            g2.draw(Widgets.round(0.5, 0.5, size - 1, size - 1, size * 0.42));
            Icons.paint(g2, "wallet", size * 0.22, size * 0.22, size * 0.56, Color.WHITE);
            g2.dispose();
        }
    }

    /** The box with the person's letters, name, ID and role. */
    private static final class ProfileBox extends JPanel {
        private static final long serialVersionUID = 1L;

        ProfileBox(String personName, String idLine, String role, String roleIcon) {
            super(new BorderLayout(12, 0));
            setOpaque(false);
            setBorder(new EmptyBorder(14, 14, 14, 14));
            Widgets.Avatar avatar = new Widgets.Avatar(personName, 46);
            JPanel avatarBox = new JPanel(new BorderLayout());
            avatarBox.setOpaque(false);
            avatarBox.add(avatar, BorderLayout.NORTH);
            JLabel name = Widgets.label(personName, Font.BOLD, 15, Color.WHITE);
            name.setName("sidebar.name");
            JLabel id = Widgets.label(idLine, Font.PLAIN, 12, new Color(255, 255, 255, 170));
            Widgets.Badge badge = new Widgets.Badge(role, Color.WHITE, new Color(255, 255, 255, 40), roleIcon);
            add(avatarBox, BorderLayout.WEST);
            add(Widgets.column(4, name, id, Widgets.row(0, badge)), BorderLayout.CENTER);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.smooth(g2);
            g2.setColor(new Color(255, 255, 255, 18));
            g2.fill(Widgets.round(0, 0, getWidth(), getHeight(), 18));
            g2.setColor(new Color(255, 255, 255, 28));
            g2.draw(Widgets.round(0.5, 0.5, getWidth() - 1, getHeight() - 1, 18));
            g2.dispose();
        }
    }

    /** One button in the sidebar. The open page's button is highlighted with a gold bar. */
    private static final class NavButton extends JButton {
        private static final long serialVersionUID = 1L;
        final String key;
        private final String icon;
        private boolean active;
        private boolean hover;

        NavButton(String key, String text, String icon) {
            super(text);
            this.key = key;
            this.icon = icon;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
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

        void setActive(boolean on) {
            active = on;
            repaint();
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(200, 44);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.smooth(g2);
            double w = getWidth();
            double h = getHeight();
            if (active) {
                g2.setColor(new Color(255, 255, 255, 34));
                g2.fill(Widgets.round(0, 0, w, h, 14));
                g2.setColor(Theme.GOLD);
                g2.fill(Widgets.round(0, 11, 4, h - 22, 4));
            } else if (hover) {
                g2.setColor(new Color(255, 255, 255, 16));
                g2.fill(Widgets.round(0, 0, w, h, 14));
            }
            if (isFocusOwner()) {
                g2.setColor(new Color(255, 255, 255, 120));
                g2.draw(Widgets.round(0.5, 0.5, w - 1, h - 1, 14));
            }
            Color c = active ? Color.WHITE : new Color(255, 255, 255, 190);
            Icons.paint(g2, icon, 16, (h - 20) / 2.0, 20, c);
            g2.setFont(Theme.font(active ? Font.BOLD : Font.PLAIN, 14));
            g2.setColor(c);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(Widgets.fit(fm, getText(), w - 60), 48f, (float) ((h - fm.getHeight()) / 2.0 + fm.getAscent()));
            g2.dispose();
        }
    }

    // =====================================================================
    // Title bar
    // =====================================================================

    /** The white bar at the top: page title on the left, today's date and the "Saved" chip on the right. */
    private static final class TopBar extends JPanel {
        private static final long serialVersionUID = 1L;
        private final JLabel title = Widgets.label(" ", Font.BOLD, 24, Theme.TEXT);
        private final JLabel subtitle = Widgets.label(" ", Font.PLAIN, 13, Theme.TEXT_2);
        private final Pill saved = new Pill();

        TopBar() {
            super(new BorderLayout(16, 0));
            setBackground(Color.WHITE);
            setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                    new EmptyBorder(18, 30, 16, 30)));
            title.setName("page.title");
            add(Widgets.column(4, title, subtitle), BorderLayout.CENTER);
            Pill date = new Pill();
            date.set("calendar", LocalDate.now().format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.US)),
                    Theme.TEXT_2, Theme.SOFT);
            saved.setName("saved.chip");
            JPanel right = new JPanel(new java.awt.GridBagLayout());   // keeps the chips in the vertical middle
            right.setOpaque(false);
            right.add(Widgets.row(10, date, saved));
            add(right, BorderLayout.EAST);
        }

        void setTitle(String t, String s) {
            title.setText(t);
            subtitle.setText(s);
        }

        void setSaved(boolean ok, String time) {
            if (time == null || time.isEmpty()) {
                saved.set("check-circle", "Data loaded", Theme.GREEN, Theme.GREEN_BG);
            } else if (ok) {
                saved.set("check-circle", "Saved " + time, Theme.GREEN, Theme.GREEN_BG);
            } else {
                saved.set("alert", "Not saved!", Theme.RED, Theme.RED_BG);
            }
        }
    }

    /** A small rounded chip with an icon and text. */
    private static final class Pill extends JComponent {
        private static final long serialVersionUID = 1L;
        private String icon = "info";
        private String text = "";
        private Color fg = Theme.TEXT_2;
        private Color bg = Theme.SOFT;

        void set(String newIcon, String newText, Color newFg, Color newBg) {
            icon = newIcon;
            text = newText;
            fg = newFg;
            bg = newBg;
            setToolTipText(newText);
            revalidate();
            repaint();
        }

        @Override
        public Dimension getPreferredSize() {
            FontMetrics fm = getFontMetrics(Theme.font(Font.BOLD, 12));
            return new Dimension(fm.stringWidth(text) + 46, 34);
        }

        @Override
        public Dimension getMaximumSize() {
            return getPreferredSize();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.smooth(g2);
            double h = 34;
            double y = (getHeight() - h) / 2.0;
            g2.setColor(bg);
            g2.fill(Widgets.round(0, y, getWidth(), h, h));
            Icons.paint(g2, icon, 12, y + 9, 16, fg);
            g2.setFont(Theme.font(Font.BOLD, 12));
            g2.setColor(fg);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(text, 34f, (float) (y + (h - fm.getHeight()) / 2.0 + fm.getAscent()));
            g2.dispose();
        }
    }
}
