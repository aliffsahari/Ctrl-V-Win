import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Rectangle;
import java.awt.geom.Ellipse2D;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JViewport;
import javax.swing.Scrollable;
import javax.swing.border.EmptyBorder;

/**
 * The first screen: log in, register a new account, or log in as admin.
 * It follows the console's Main menu: 3 wrong PINs send you back to the start,
 * students use their matric number as the ID, merchants get the next M number.
 *
 * Owner: Rinn (Interface and Quality Developer), Group 6.
 */
public final class LoginFrame extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final int FORM_WIDTH = 420;

    private final transient WalletGUI app;
    private final transient WalletService service;

    private final Widgets.Segmented tabs = new Widgets.Segmented("Log in", "Register", "Admin");
    private final JLabel heading = Widgets.label(" ", Font.BOLD, 28, Theme.TEXT);
    private final JLabel subheading = Widgets.label(" ", Font.PLAIN, 14, Theme.TEXT_2);
    private final JPanel formHolder = new JPanel(new BorderLayout());
    private final JPanel loginForm;
    private final JPanel registerForm;
    private final JPanel adminForm;

    // log in
    private final Widgets.Field loginId = Widgets.Field.text("Account ID", "Matric number or merchant ID");
    private final Widgets.Field loginPin = Widgets.Field.pin("PIN", "4-digit PIN", InputValidator.PIN_LENGTH);
    private final Widgets.Banner loginBanner = new Widgets.Banner();
    private int tries;
    private String triesFor = "";

    // register
    private final Widgets.Segmented regType = new Widgets.Segmented("Student", "Merchant");
    private final Widgets.Field regMatric = Widgets.Field.digits("Matric number", "8 digits, e.g. 25000009",
            InputValidator.MATRIC_LENGTH);
    private final Widgets.Field regName = Widgets.Field.text("Full name", "Your full name");
    private final Widgets.Field regBusiness = Widgets.Field.text("Business name", "e.g. Kopi Corner");
    private final Widgets.Field regPin = Widgets.Field.pin("Choose a PIN", "4 digits", InputValidator.PIN_LENGTH);
    private final Widgets.Field regPin2 = Widgets.Field.pin("Type the PIN again", "4 digits", InputValidator.PIN_LENGTH);
    private final Widgets.Banner regBanner = new Widgets.Banner();

    // admin
    private final Widgets.Field adminId = Widgets.Field.text("Admin ID", "Admin ID");
    private final Widgets.Field adminPassword = Widgets.Field.secret("Password", "Password");
    private final Widgets.Banner adminBanner = new Widgets.Banner();

    LoginFrame(WalletGUI app, WalletService service) {
        super(new BorderLayout());
        this.app = app;
        this.service = service;
        setBackground(Color.WHITE);

        // ---- log in form ----
        Widgets.Btn loginButton = new Widgets.Btn("Log in", Widgets.Btn.PRIMARY).icon("lock").wide();
        loginButton.setName("login.submit");
        loginButton.addActionListener(e -> doLogin());
        loginId.input().setName("login.id");
        loginPin.input().setName("login.pin");
        loginId.onEnter(loginPin::focus);
        loginPin.onEnter(this::doLogin);
        loginBanner.setName("login.banner");
        JLabel safety = Widgets.label("Your PIN stays hidden. 3 wrong PINs send you back to the start.",
                Font.PLAIN, 12, Theme.MUTED);
        safety.setIcon(Icons.get("shield", 14, Theme.MUTED));
        safety.setIconTextGap(6);
        loginForm = Widgets.column(14, loginId, loginPin, loginButton, safety, loginBanner);

        // ---- register form ----
        Widgets.Btn registerButton = new Widgets.Btn("Create my account", Widgets.Btn.PRIMARY).icon("user-plus").wide();
        registerButton.setName("register.submit");
        registerButton.addActionListener(e -> doRegister());
        regType.setName("register.type");
        regType.onChange(i -> showRegisterType());
        regMatric.input().setName("register.matric");
        regName.input().setName("register.name");
        regBusiness.input().setName("register.business");
        regPin.input().setName("register.pin");
        regPin2.input().setName("register.pin2");
        regBanner.setName("register.banner");
        regMatric.onEnter(regName::focus);
        regName.onEnter(() -> {
            if (regBusiness.isVisible()) {
                regBusiness.focus();
            } else {
                regPin.focus();
            }
        });
        regBusiness.onEnter(regPin::focus);
        regPin.onEnter(regPin2::focus);
        regPin2.onEnter(this::doRegister);
        JPanel pins = Widgets.columns(12, new double[] {1, 1}, regPin, regPin2);
        registerForm = Widgets.column(12, regType, regMatric, regName, regBusiness, pins, registerButton, regBanner);

        // ---- admin form ----
        Widgets.Btn adminButton = new Widgets.Btn("Log in as admin", Widgets.Btn.PRIMARY).icon("shield").wide();
        adminButton.setName("admin.submit");
        adminButton.addActionListener(e -> doAdminLogin());
        adminId.input().setName("admin.id");
        adminPassword.input().setName("admin.password");
        adminBanner.setName("admin.banner");
        adminId.onEnter(adminPassword::focus);
        adminPassword.onEnter(this::doAdminLogin);
        adminForm = Widgets.column(14, adminId, adminPassword, adminButton, adminBanner);

        // ---- the right side: headings, tabs and the current form, centred ----
        tabs.setName("login.tabs");
        tabs.onChange(i -> showTab(i));
        heading.setName("login.heading");
        formHolder.setOpaque(false);
        JPanel column = Widgets.column(18, Widgets.column(6, heading, subheading), tabs, formHolder);
        column.setBorder(new EmptyBorder(10, 0, 10, 0));
        CentrePage right = new CentrePage(column);
        JScrollPane scroller = new JScrollPane(right, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroller.setBorder(null);
        scroller.getViewport().setBackground(Color.WHITE);
        scroller.getVerticalScrollBar().setUnitIncrement(18);
        Widgets.slim(scroller);

        add(new BrandPanel(), BorderLayout.WEST);
        add(scroller, BorderLayout.CENTER);

        showTab(0);
        showRegisterType();
        if (service.accountCount() == 0) {
            loginBanner.show(Widgets.Banner.INFO, "No saved accounts found",
                    "data/accounts.txt is empty or missing. If you expected the sample accounts, start the "
                    + "program from the project folder (the one that has the data folder inside).");
        }
    }

    /** Puts the cursor in the first box of the open form. */
    void focusFirst() {
        if (tabs.selected() == 0) {
            loginId.focus();
        } else if (tabs.selected() == 1) {
            if (regMatric.isVisible()) {
                regMatric.focus();
            } else {
                regName.focus();
            }
        } else {
            adminId.focus();
        }
    }

    /** Clears every box and message and opens the Log in tab (used after logging out). */
    void reset() {
        Widgets.Field[] all = {loginId, loginPin, regMatric, regName, regBusiness, regPin, regPin2, adminId, adminPassword};
        for (int i = 0; i < all.length; i++) {
            all[i].clear();
        }
        loginBanner.hideBanner();
        regBanner.hideBanner();
        adminBanner.hideBanner();
        tries = 0;
        triesFor = "";
        regType.select(0, false);
        showRegisterType();
        tabs.select(0, false);
        showTab(0);
    }

    /** Shows the form of tab 0 (Log in), 1 (Register) or 2 (Admin). */
    private void showTab(int index) {
        JPanel form;
        if (index == 1) {
            form = registerForm;
            heading.setText("Create an account");
            subheading.setText("Students use their matric number as the account ID.");
        } else if (index == 2) {
            form = adminForm;
            heading.setText("Admin access");
            subheading.setText("Manage accounts and create the admin report.");
        } else {
            form = loginForm;
            heading.setText("Welcome back");
            subheading.setText("Log in with your matric number or merchant ID.");
        }
        formHolder.removeAll();
        formHolder.add(form, BorderLayout.CENTER);
        formHolder.revalidate();
        formHolder.repaint();
        focusFirst();
    }

    /** Shows the matric box for students and the business box for merchants. */
    private void showRegisterType() {
        boolean student = regType.selected() == 0;
        regMatric.setVisible(student);
        regBusiness.setVisible(!student);
        regMatric.clearMessage();
        regBusiness.clearMessage();
        registerForm.revalidate();
        registerForm.repaint();
    }

    // =====================================================================
    // Actions
    // =====================================================================

    /** Checks the ID and PIN; 3 wrong PINs for the same ID send the user back to the start. */
    private void doLogin() {
        loginId.clearMessage();
        loginPin.clearMessage();
        loginBanner.hideBanner();
        String id = loginId.text().trim().toUpperCase();
        if (id.isEmpty()) {
            loginId.showError("This cannot be empty.");
            loginId.focus();
            return;
        }
        Account a = service.findAccount(id);
        if (a == null) {
            loginId.showError("No account with ID " + id + ".");
            loginId.focus();
            return;
        }
        String pin = loginPin.text();
        if (!WalletService.isDigits(pin, InputValidator.PIN_LENGTH)) {
            loginPin.showError(WalletService.pinRule());
            loginPin.focus();
            return;
        }
        if (!id.equals(triesFor)) {
            triesFor = id;
            tries = 0;
        }
        if (a.checkPin(pin)) {
            tries = 0;
            triesFor = "";
            app.openAccount(a);
            return;
        }
        tries++;
        int left = WalletService.MAX_PIN_TRIES - tries;
        loginPin.setText("");
        if (left > 0) {
            loginPin.showError("Wrong PIN. Tries left: " + left);
            loginPin.focus();
        } else {
            tries = 0;
            triesFor = "";
            loginId.setText("");
            loginBanner.show(Widgets.Banner.ERROR, "Wrong PIN " + WalletService.MAX_PIN_TRIES + " times",
                    "Back to the start. Please type your account ID again.");
            loginId.focus();
        }
    }

    /** Creates the account with the same checks as the console, then opens the Log in tab. */
    private void doRegister() {
        Widgets.Field[] all = {regMatric, regName, regBusiness, regPin, regPin2};
        for (int i = 0; i < all.length; i++) {
            all[i].clearMessage();
        }
        regBanner.hideBanner();
        boolean student = regType.selected() == 0;
        WalletService.Result r = service.register(student, regMatric.text(), regName.text(), regPin.text(),
                regPin2.text(), regBusiness.text());
        if (!r.ok) {
            if ("pin2".equals(r.field) || "pin".equals(r.field)) {
                regPin.setText("");
                regPin2.setText("");
            }
            Widgets.Field f = fieldFor(r.field);
            if (f != null) {
                f.showError(r.message);
                f.focus();
            } else {
                regBanner.show(Widgets.Banner.ERROR, "Could not create the account", r.message);
            }
            return;
        }
        String newId = r.account.getAccountId();
        for (int i = 0; i < all.length; i++) {
            all[i].clear();
        }
        tabs.select(0, false);
        showTab(0);
        loginId.setText(newId);
        loginPin.setText("");
        loginBanner.show(Widgets.Banner.OK, "Account created", Widgets.withoutStart(r.message, "Account created."));
        loginPin.focus();
    }

    private Widgets.Field fieldFor(String field) {
        if (field == null) {
            return null;
        }
        switch (field) {
            case "matric":
                return regMatric;
            case "name":
                return regName;
            case "business":
                return regBusiness;
            case "pin":
                return regPin;
            case "pin2":
                return regPin2;
            default:
                return null;
        }
    }

    /** Checks the admin ID and password like the console (spaces at the ends are ignored). */
    private void doAdminLogin() {
        adminId.clearMessage();
        adminPassword.clearMessage();
        adminBanner.hideBanner();
        if (adminId.text().trim().isEmpty()) {
            adminId.showError("This cannot be empty.");
            adminId.focus();
            return;
        }
        if (adminPassword.text().trim().isEmpty()) {
            adminPassword.showError("This cannot be empty.");
            adminPassword.focus();
            return;
        }
        if (service.checkAdmin(adminId.text(), adminPassword.text())) {
            app.openAdmin();
            return;
        }
        adminPassword.setText("");
        adminBanner.show(Widgets.Banner.ERROR, "Wrong admin ID or password.", "");
        adminPassword.focus();
    }

    // =====================================================================
    // Layout helpers
    // =====================================================================

    /** Keeps the form in the middle of the white area, and lets it scroll on small screens. */
    private static final class CentrePage extends JPanel implements Scrollable {
        private static final long serialVersionUID = 1L;

        CentrePage(JPanel column) {
            super(new GridBagLayout());
            setBackground(Color.WHITE);
            setBorder(new EmptyBorder(30, 30, 30, 30));
            JPanel fixed = new JPanel(new BorderLayout()) {
                private static final long serialVersionUID = 1L;

                @Override
                public Dimension getPreferredSize() {
                    Dimension d = super.getPreferredSize();
                    return new Dimension(FORM_WIDTH, d.height);
                }
            };
            fixed.setOpaque(false);
            fixed.add(column, BorderLayout.CENTER);
            GridBagConstraints c = new GridBagConstraints();
            c.anchor = GridBagConstraints.CENTER;
            add(fixed, c);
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

    /** The colourful left side: logo, a short promise, three features and the SDG goals. */
    private static final class BrandPanel extends JPanel {
        private static final long serialVersionUID = 1L;

        BrandPanel() {
            super(new BorderLayout(0, 24));
            setOpaque(true);
            setPreferredSize(new Dimension(470, 600));
            setBorder(new EmptyBorder(44, 48, 36, 44));
            Color soft = new Color(255, 255, 255, 200);

            JPanel logo = Widgets.row(14, new DashboardFrame.LogoMark(50),
                    Widgets.column(2, Widgets.label("Student E-Wallet", Font.BOLD, 22, Color.WHITE),
                            Widgets.label("by Ctrl+V+Win  ·  Group 6", Font.PLAIN, 13, soft)));

            JLabel line1 = Widgets.label("Your campus money,", Font.BOLD, 34, Color.WHITE);
            JLabel line2 = Widgets.label("simple and safe.", Font.BOLD, 34, new Color(0xFDE68A));
            JPanel text = Widgets.column(6, line1, line2, javax.swing.Box.createVerticalStrut(6),
                    Widgets.paragraph("Pay campus shops, send money to friends and let AI explain "
                            + "where your money goes.", 15, soft));
            JPanel features = Widgets.column(14,
                    feature("store", "Pay campus merchants in seconds"),
                    feature("send", "Send money to friends (RM 0.50 fee)"),
                    feature("sparkle", "AI explains your spending"),
                    feature("shield", "Daily limit and frozen-account protection"));
            JPanel middle = new JPanel(new GridBagLayout());   // keeps the text in the middle of the free space
            middle.setOpaque(false);
            GridBagConstraints c = new GridBagConstraints();
            c.weightx = 1;
            c.fill = GridBagConstraints.HORIZONTAL;
            middle.add(Widgets.column(30, text, features), c);

            Widgets.Badge sdg4 = new Widgets.Badge("SDG 4  Quality Education", Color.WHITE,
                    new Color(255, 255, 255, 36), null);
            Widgets.Badge sdg8 = new Widgets.Badge("SDG 8  Decent Work and Economic Growth", Color.WHITE,
                    new Color(255, 255, 255, 36), null);
            JPanel bottom = Widgets.column(10, Widgets.row(0, sdg4), Widgets.row(0, sdg8),
                    Widgets.label("FOP Hackathon 2026  ·  WIX1002  ·  Universiti Malaya", Font.PLAIN, 12,
                            new Color(255, 255, 255, 150)));

            add(logo, BorderLayout.NORTH);
            add(middle, BorderLayout.CENTER);
            add(bottom, BorderLayout.SOUTH);
        }

        private static JPanel feature(String icon, String text) {
            return Widgets.row(12, new Widgets.IconCircle(icon, Color.WHITE, new Color(255, 255, 255, 38), 34),
                    Widgets.label(text, Font.PLAIN, 15, Color.WHITE));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.smooth(g2);
            int w = getWidth();
            int h = getHeight();
            g2.setPaint(new GradientPaint(0, 0, Theme.INDIGO_900, w, h, Theme.VIOLET_700));
            g2.fillRect(0, 0, w, h);
            g2.setColor(new Color(255, 255, 255, 14));
            g2.fill(new Ellipse2D.Double(w * 0.45, -h * 0.18, w * 0.95, w * 0.95));
            g2.setColor(new Color(255, 255, 255, 9));
            g2.fill(new Ellipse2D.Double(-w * 0.35, h * 0.62, w * 0.9, w * 0.9));
            g2.setColor(new Color(253, 230, 138, 22));
            g2.fill(new Ellipse2D.Double(w * 0.72, h * 0.70, w * 0.34, w * 0.34));
            g2.dispose();
        }
    }
}
