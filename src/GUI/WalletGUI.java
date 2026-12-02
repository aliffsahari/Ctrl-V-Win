import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;
import java.awt.FlowLayout;
import java.awt.GridLayout;

/**
 * GUI entry point of the student e-wallet. Loads the saved data, shows the
 * login window, opens the right window for each user, and saves on exit.
 * The logic (models, managers, storage, AI) is the same as the console app;
 * only the interface is different.
 *
 * Owner: GUI addition, Group 6.
 */
public class WalletGUI {

    /** Demo admin login, same as the console version. */
    private static final String ADMIN_ID = "admin";
    private static final String ADMIN_PASSWORD = "admin123";

    private AccountManager am;
    private TransactionManager tm;
    private FileManager fm;
    private SpendingAdvisor advisor;
    private ReportGenerator reports;
    private Admin admin;

    private JFrame frame;

    /** Sets up the data and builds the login window. */
    private void start() {
        am = new AccountManager();
        tm = new TransactionManager();
        fm = new FileManager();
        fm.loadAll(am, tm);

        advisor = new SpendingAdvisor(new AIHelper());
        reports = new ReportGenerator();
        admin = new Admin(ADMIN_ID, ADMIN_PASSWORD);

        frame = new JFrame("Student E-Wallet - Login");
        frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        frame.setLayout(new GridLayout(4, 1, 10, 10));

        JLabel title = new JLabel("===== STUDENT E-WALLET =====", JLabel.CENTER);
        JButton loginBtn = new JButton("Log in");
        JButton registerBtn = new JButton("Register a new account");
        JButton adminBtn = new JButton("Admin log in");

        loginBtn.addActionListener(e -> doLogin());
        registerBtn.addActionListener(e -> doRegister());
        adminBtn.addActionListener(e -> doAdminLogin());

        frame.add(title);
        frame.add(loginBtn);
        frame.add(registerBtn);
        frame.add(adminBtn);

        frame.setSize(360, 260);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    /** Shows a small window with a text field; returns the typed text or null on cancel. */
    private String ask(String message, boolean password) {
        JPasswordField field = new JPasswordField();
        field.setEchoChar(password ? '\u2022' : '\0');
        Object[] parts = {message, field};
        int ok = JOptionPane.showConfirmDialog(frame, parts, "Student E-Wallet",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (ok != JOptionPane.OK_OPTION) {
            return null;
        }
        return new String(field.getPassword()).trim();
    }

    /** Shows a message dialog. */
    private void say(String message) {
        JOptionPane.showMessageDialog(frame, message, "Student E-Wallet", JOptionPane.INFORMATION_MESSAGE);
    }

    /** Validates a matric number / PIN typed into a dialog. */
    private boolean validDigits(String text, int length, String what) {
        if (text == null) {
            return false;
        }
        if (text.length() != length) {
            say("A " + what + " has exactly " + length + " digits.");
            return false;
        }
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c < '0' || c > '9') {
                say("A " + what + " contains only digits 0 to 9.");
                return false;
            }
        }
        return true;
    }

    /** Logs an account in and opens its window; saves after the window closes. */
    private void doLogin() {
        String id = ask("Account ID (student: matric number, merchant: e.g. M0001):", false);
        if (id == null || id.isEmpty()) {
            return;
        }
        Account user = am.findById(id.toUpperCase());
        if (user == null) {
            say("No account with ID " + id.toUpperCase() + ".");
            return;
        }
        for (int tries = 1; tries <= 3; tries++) {
            String pin = ask("PIN (" + (4 - tries) + " tries left after this):", true);
            if (pin == null) {
                return;
            }
            if (user.checkPin(pin)) {
                openUserWindow(user);
                fm.saveAll(am, tm);   // save after every session
                return;
            }
            say("Wrong PIN.");
        }
        say("Wrong PIN 3 times. Back to the main window.");
    }

    /** Opens the student or merchant window for the logged-in account. */
    private void openUserWindow(Account user) {
        frame.setVisible(false);
        if (user instanceof StudentAccount) {
            new StudentFrame(this, (StudentAccount) user, am, tm, advisor, reports).show();
        } else {
            new MerchantFrame(this, (MerchantAccount) user, am, tm).show();
        }
        if (user.isFrozen()) {
            say("Note: this account is frozen, so it cannot send money.");
        }
        frame.setVisible(true);
    }

    /** Creates a new student or merchant account with a zero balance. */
    private void doRegister() {
        if (am.isFull()) {
            say("Sorry, no new accounts can be added (the account list is full).");
            return;
        }
        Object[] options = {"Student", "Merchant"};
        int type = JOptionPane.showOptionDialog(frame, "Account type:", "Register",
                JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, options, options[0]);
        if (type != 0 && type != 1) {
            return;
        }

        String matric = null;
        if (type == 0) {
            matric = ask("Matric number (8 digits):", false);
            if (matric == null) {
                return;
            }
            if (!validDigits(matric, InputValidator.MATRIC_LENGTH, "matric number")) {
                return;
            }
            if (am.idExists(matric)) {
                say("An account with matric number " + matric + " already exists. Please log in.");
                return;
            }
        }
        String name = ask("Full name:", false);
        if (name == null || name.isEmpty() || name.indexOf('|') >= 0) {
            say("Please enter a name without the | character.");
            return;
        }
        String pin = ask("Choose a 4-digit PIN:", true);
        if (pin == null || !validDigits(pin, InputValidator.PIN_LENGTH, "PIN")) {
            return;
        }
        String again = ask("Type the PIN again:", true);
        if (again == null || !pin.equals(again)) {
            say("The two PINs are different. Registration cancelled.");
            return;
        }

        Account a;
        if (type == 0) {
            a = new StudentAccount(matric, name, pin, 0.0, false, StudentAccount.DEFAULT_DAILY_LIMIT);
        } else {
            String business = ask("Business name:", false);
            if (business == null || business.isEmpty() || business.indexOf('|') >= 0) {
                say("Please enter a business name without the | character.");
                return;
            }
            a = new MerchantAccount(am.generateNewId("M"), name, pin, 0.0, false, business);
        }

        if (am.addAccount(a)) {
            fm.saveAll(am, tm);
            say("Account created. Your account ID is " + a.getAccountId() + ". Use it to log in.");
        } else {
            say("Sorry, the account could not be created.");
        }
    }

    /** Checks the admin ID and password, then opens the admin window. */
    private void doAdminLogin() {
        String id = ask("Admin ID:", false);
        if (id == null) {
            return;
        }
        String password = ask("Password:", true);
        if (password == null) {
            return;
        }
        if (!id.equals(admin.getAdminId()) || !admin.checkPassword(password)) {
            say("Wrong admin ID or password.");
            return;
        }
        frame.setVisible(false);
        new AdminFrame(this, am, tm, reports).show();
        fm.saveAll(am, tm);
        frame.setVisible(true);
    }

    /** Called by the user windows when they close, so the login window shows again. */
    void backToLogin(JFrame closed) {
        closed.dispose();
        SwingUtilities.invokeLater(() -> frame.setVisible(true));
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new WalletGUI().start());
    }
}
