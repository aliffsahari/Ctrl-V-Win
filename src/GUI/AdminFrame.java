import javax.swing.JDialog;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.WindowConstants;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;

/**
 * The admin window: list, create, freeze, unfreeze and delete accounts,
 * and save the admin report. A result area shows what happened, like the
 * console output did.
 *
 * Owner: GUI addition, Group 6.
 */
public class AdminFrame {

    private static final double MAX_OPENING_BALANCE = 5000.00;

    private final WalletGUI app;
    private final AccountManager am;
    private final TransactionManager tm;
    private final ReportGenerator reports;

    private JDialog frame;
    private JTextArea result;

    AdminFrame(WalletGUI app, AccountManager am, TransactionManager tm, ReportGenerator reports) {
        this.app = app;
        this.am = am;
        this.tm = tm;
        this.reports = reports;
    }

    /** Builds and shows the window, and blocks until the admin logs out. */
    void show() {
        frame = new JDialog((java.awt.Frame) null, "Admin Menu");
        frame.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        frame.setLayout(new BorderLayout(10, 10));

        JPanel buttons = new JPanel(new GridLayout(4, 2, 5, 5));
        buttons.add(mk("List all accounts", e -> listAccounts()));
        buttons.add(mk("Create an account", e -> createAccount()));
        buttons.add(mk("Freeze an account", e -> freezeAccount(true)));
        buttons.add(mk("Unfreeze an account", e -> freezeAccount(false)));
        buttons.add(mk("Delete an account", e -> deleteAccount()));
        buttons.add(mk("Generate admin report", e -> generateAdminReport()));

        JButton logout = mk("Log out", e -> frame.dispose());
        JPanel southButtons = new JPanel(new BorderLayout());
        southButtons.add(buttons, BorderLayout.CENTER);
        southButtons.add(logout, BorderLayout.SOUTH);
        frame.add(southButtons, BorderLayout.CENTER);

        result = new JTextArea();
        result.setEditable(false);
        result.setFont(new java.awt.Font("Monospaced", java.awt.Font.PLAIN, 13));
        JScrollPane scroll = new JScrollPane(result);
        scroll.setPreferredSize(new Dimension(640, 220));
        frame.add(scroll, BorderLayout.SOUTH);

        frame.pack();
        frame.setSize(680, 480);
        frame.setLocationRelativeTo(null);
        frame.setModal(true);   // the login window waits until this closes
        frame.setVisible(true);
    }

    /** Small helper that makes a button with an action listener. */
    private JButton mk(String text, java.awt.event.ActionListener action) {
        JButton b = new JButton(text);
        b.addActionListener(action);
        return b;
    }

    /** Lists every account in the result area. */
    private void listAccounts() {
        if (am.getCount() == 0) {
            result.setText("No accounts yet.\n");
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < am.getCount(); i++) {
            sb.append(i + 1).append(". ").append(am.getAt(i)).append('\n');
        }
        result.setText(sb.toString());
    }

    /** Creates a student (ID = matric number) or merchant (ID = next M number) with an opening balance. */
    private void createAccount() {
        if (am.isFull()) {
            result.setText("No new accounts can be added (the account list is full).\n");
            return;
        }
        Object[] options = {"Student", "Merchant"};
        int type = JOptionPane.showOptionDialog(frame, "Account type:", "Create an account",
                JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, options, options[0]);
        if (type != 0 && type != 1) {
            return;
        }

        String matric = null;
        if (type == 0) {
            matric = JOptionPane.showInputDialog(frame,
                    "Matric number (" + InputValidator.MATRIC_LENGTH + " digits):");
            if (matric == null) {
                return;
            }
            matric = matric.trim();
            if (!validDigits(matric, InputValidator.MATRIC_LENGTH, "matric number")) {
                return;
            }
            if (am.idExists(matric)) {
                result.setText("An account with matric number " + matric + " already exists.\n");
                return;
            }
        }
        String name = JOptionPane.showInputDialog(frame, "Full name:");
        if (name == null || name.trim().isEmpty() || name.indexOf('|') >= 0) {
            result.setText("Please enter a name without the | character.\n");
            return;
        }
        String pin = JOptionPane.showInputDialog(frame, "Choose a 4-digit PIN:");
        if (pin == null || !validDigits(pin.trim(), InputValidator.PIN_LENGTH, "PIN")) {
            return;
        }
        Double balance = StudentFrame.parseAmount(
                JOptionPane.showInputDialog(frame, "Opening balance (RM):"), 0.00, MAX_OPENING_BALANCE);
        if (balance == null) {
            return;
        }

        Account a;
        if (type == 0) {
            Double limit = StudentFrame.parseAmount(JOptionPane.showInputDialog(frame,
                    String.format("Daily limit (RM, normally %.2f):", StudentAccount.DEFAULT_DAILY_LIMIT)),
                    10.00, 5000.00);
            if (limit == null) {
                return;
            }
            a = new StudentAccount(matric, name.trim(), pin.trim(), balance, false, limit);
        } else {
            String business = JOptionPane.showInputDialog(frame, "Business name:");
            if (business == null || business.trim().isEmpty() || business.indexOf('|') >= 0) {
                result.setText("Please enter a business name without the | character.\n");
                return;
            }
            a = new MerchantAccount(am.generateNewId("M"), name.trim(), pin.trim(), balance, false, business.trim());
        }

        if (am.addAccount(a)) {
            result.setText("Created: " + a + "\n");
        } else {
            result.setText("The account could not be created.\n");
        }
    }

    /** Freezes (freeze = true) or unfreezes (freeze = false) an account. */
    private void freezeAccount(boolean freeze) {
        Account a = askForAccount();
        if (a == null) {
            return;
        }
        if (freeze) {
            if (a.isFrozen()) {
                result.setText(a.getAccountId() + " is already frozen.\n");
            } else {
                a.freeze();
                result.setText(a.getAccountId() + " is now frozen.\n");
            }
        } else {
            if (!a.isFrozen()) {
                result.setText(a.getAccountId() + " is not frozen.\n");
            } else {
                a.unfreeze();
                result.setText(a.getAccountId() + " is active again.\n");
            }
        }
    }

    /** Deletes an account after the admin confirms. */
    private void deleteAccount() {
        Account a = askForAccount();
        if (a == null) {
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append(a).append('\n');
        if (a.getBalance() > 0) {
            sb.append(String.format("Warning: this account still has RM %.2f.%n", a.getBalance()));
        }
        int ok = JOptionPane.showConfirmDialog(frame,
                sb + "Delete this account for good?",
                "Confirm delete", JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);
        if (ok != JOptionPane.OK_OPTION) {
            result.setText("Nothing was deleted.\n");
            return;
        }
        if (am.deleteAccount(a.getAccountId())) {
            result.setText(a.getAccountId() + " was deleted.\n");
        } else {
            result.setText("The account could not be deleted.\n");
        }
    }

    /** Saves the admin report to reports/admin_report.txt. */
    private void generateAdminReport() {
        String path = reports.generateAdminReport(am, tm);
        if (path != null) {
            result.setText("Report saved to " + path + "\n");
        } else {
            result.setText("The report could not be saved.\n");
        }
    }

    /** Asks for an account ID and returns that account, or null if it does not exist. */
    private Account askForAccount() {
        String id = JOptionPane.showInputDialog(frame, "Account ID:");
        if (id == null || id.trim().isEmpty()) {
            return null;
        }
        Account a = am.findById(id.trim().toUpperCase());
        if (a == null) {
            result.setText("No account with ID " + id.trim().toUpperCase() + ".\n");
        }
        return a;
    }

    /** Checks that text is exactly length digits. */
    private boolean validDigits(String text, int length, String what) {
        if (text.length() != length) {
            result.setText("A " + what + " has exactly " + length + " digits.\n");
            return false;
        }
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c < '0' || c > '9') {
                result.setText("A " + what + " contains only digits 0 to 9.\n");
                return false;
            }
        }
        return true;
    }
}
