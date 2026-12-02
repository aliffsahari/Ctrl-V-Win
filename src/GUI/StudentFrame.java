import javax.swing.JDialog;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.WindowConstants;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * The window a student sees after logging in: balance, top up, pay a merchant,
 * transfer to another student, history, AI spending advice and a statement.
 * A result area at the bottom shows what happened, like the console output did.
 * Every action catches the custom exceptions and shows a clear message.
 *
 * Owner: GUI addition, Group 6.
 */
public class StudentFrame {

    private static final double MAX_TOP_UP = 5000.00;
    private static final double MAX_AMOUNT = 5000.00;
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final WalletGUI app;
    private final StudentAccount user;
    private final AccountManager am;
    private final TransactionManager tm;
    private final SpendingAdvisor advisor;
    private final ReportGenerator reports;

    private JDialog frame;
    private JTextArea result;
    private JLabel balanceLabel;

    StudentFrame(WalletGUI app, StudentAccount user, AccountManager am, TransactionManager tm,
                 SpendingAdvisor advisor, ReportGenerator reports) {
        this.app = app;
        this.user = user;
        this.am = am;
        this.tm = tm;
        this.advisor = advisor;
        this.reports = reports;
    }

    /** Builds and shows the window, and blocks until the student logs out. */
    void show() {
        frame = new JDialog((java.awt.Frame) null,
                "Student Menu (" + user.getAccountId() + ", " + user.getName() + ")");
        frame.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        frame.setLayout(new BorderLayout(10, 10));

        JPanel top = new JPanel(new GridLayout(2, 1));
        balanceLabel = new JLabel();
        refreshBalance();
        top.add(balanceLabel);
        frame.add(top, BorderLayout.NORTH);

        JPanel buttons = new JPanel(new GridLayout(4, 2, 5, 5));
        buttons.add(mk("View balance", e -> viewBalance()));
        buttons.add(mk("Top up", e -> doTopUp()));
        buttons.add(mk("Pay a merchant", e -> doPay()));
        buttons.add(mk("Transfer to a student", e -> doTransfer()));
        buttons.add(mk("Transaction history", e -> viewHistory()));
        buttons.add(mk("Explain my spending (AI)", e -> explainSpending()));
        buttons.add(mk("Export my statement", e -> exportStatement()));
        buttons.add(mk("Log out", e -> frame.dispose()));
        frame.add(buttons, BorderLayout.CENTER);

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

    /** Updates the balance line at the top of the window. */
    private void refreshBalance() {
        balanceLabel.setText(String.format("Balance: RM %.2f   |   Daily limit: RM %.2f (left today: RM %.2f)%s",
                user.getBalance(), user.getDailyLimit(), user.getRemainingLimit(),
                user.isFrozen() ? "   |   FROZEN" : ""));
    }

    /** Shows the balance details in the result area. */
    private void viewBalance() {
        result.setText(String.format("Balance: RM %.2f%nDaily limit: RM %.2f (left today: RM %.2f)%n",
                user.getBalance(), user.getDailyLimit(), user.getRemainingLimit()));
        if (user.isFrozen()) {
            result.append("Status: FROZEN (payments and transfers are blocked)\n");
        }
    }

    /** Adds money to the student's balance. */
    private void doTopUp() {
        String text = JOptionPane.showInputDialog(frame, "Top-up amount (RM, 1.00 to 5000.00):");
        Double amount = parseAmount(text, 1.00, MAX_TOP_UP);
        if (amount == null) {
            return;
        }
        try {
            user.topUp(amount);
            record("TOPUP", user.getAccountId(), amount, 0.0, "SUCCESS");
            refreshBalance();
            result.setText(String.format("Top-up done. New balance: RM %.2f%n", user.getBalance()));
        } catch (IllegalArgumentException e) {
            result.setText("Top-up failed: " + e.getMessage() + "\n");
        }
    }

    /** Pays a merchant after the student confirms. A failed payment is recorded as FAILED. */
    private void doPay() {
        String id = JOptionPane.showInputDialog(frame, "Merchant ID (e.g. M0001):");
        if (id == null || id.trim().isEmpty()) {
            return;
        }
        Account found = am.findById(id.trim().toUpperCase());
        if (!(found instanceof MerchantAccount)) {
            result.setText("No merchant with ID " + id.trim().toUpperCase() + ".\n");
            return;
        }
        MerchantAccount shop = (MerchantAccount) found;
        String text = JOptionPane.showInputDialog(frame, "Amount to pay (RM):");
        Double amount = parseAmount(text, 0.01, MAX_AMOUNT);
        if (amount == null) {
            return;
        }
        int ok = JOptionPane.showConfirmDialog(frame,
                String.format("Pay RM %.2f to %s?", amount, shop.getBusinessName()),
                "Confirm payment", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (ok != JOptionPane.OK_OPTION) {
            result.setText("Payment cancelled.\n");
            return;
        }
        try {
            user.pay(shop, amount);
            // the fee is the merchant's 1.5% receiving fee; the student pays only the amount
            record("PAYMENT", shop.getAccountId(), amount, shop.calculateFee(amount), "SUCCESS");
            refreshBalance();
            result.setText(String.format("Payment done. New balance: RM %.2f%n", user.getBalance()));
        } catch (InsufficientFundsException e) {
            failed("PAYMENT", shop.getAccountId(), amount, "Payment failed. " + e.getMessage());
        } catch (DailyLimitExceededException e) {
            failed("PAYMENT", shop.getAccountId(), amount, "Payment failed. " + e.getMessage());
        } catch (AccountFrozenException e) {
            failed("PAYMENT", shop.getAccountId(), amount, "Payment failed. " + e.getMessage());
        }
    }

    /** Sends money to another student after the student confirms. A failed transfer is recorded as FAILED. */
    private void doTransfer() {
        String id = JOptionPane.showInputDialog(frame, "Receiver's matric number (8 digits):");
        if (id == null || id.trim().isEmpty()) {
            return;
        }
        id = id.trim();
        if (id.equals(user.getAccountId())) {
            result.setText("You cannot transfer to yourself.\n");
            return;
        }
        Account found = am.findById(id);
        if (!(found instanceof StudentAccount)) {
            result.setText("No student with matric number " + id + ".\n");
            return;
        }
        StudentAccount receiver = (StudentAccount) found;
        String text = JOptionPane.showInputDialog(frame, "Amount to transfer (RM):");
        Double amount = parseAmount(text, 0.01, MAX_AMOUNT);
        if (amount == null) {
            return;
        }
        double fee = StudentAccount.TRANSFER_FEE;
        int ok = JOptionPane.showConfirmDialog(frame,
                String.format("Transfer RM %.2f to %s? The fee is RM %.2f, so RM %.2f leaves your balance.",
                        amount, receiver.getName(), fee, amount + fee),
                "Confirm transfer", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (ok != JOptionPane.OK_OPTION) {
            result.setText("Transfer cancelled.\n");
            return;
        }
        try {
            user.transfer(receiver, amount);
            record("TRANSFER", receiver.getAccountId(), amount, fee, "SUCCESS");
            refreshBalance();
            result.setText(String.format("Transfer done. New balance: RM %.2f%n", user.getBalance()));
        } catch (InsufficientFundsException e) {
            failed("TRANSFER", receiver.getAccountId(), amount, "Transfer failed. " + e.getMessage());
        } catch (DailyLimitExceededException e) {
            failed("TRANSFER", receiver.getAccountId(), amount, "Transfer failed. " + e.getMessage());
        } catch (AccountFrozenException e) {
            failed("TRANSFER", receiver.getAccountId(), amount, "Transfer failed. " + e.getMessage());
        }
    }

    /** Lists every transaction where this student sent or received money. */
    private void viewHistory() {
        Transaction[] list = tm.findByAccount(user.getAccountId());
        if (list.length == 0) {
            result.setText("No transactions yet.\n");
            return;
        }
        StringBuilder sb = new StringBuilder("Your transactions:\n");
        for (int i = 0; i < list.length; i++) {
            sb.append(i + 1).append(". ").append(list[i]).append('\n');
        }
        result.setText(sb.toString());
    }

    /** Asks the AI to explain the student's spending; shows a fallback if the AI is unavailable. */
    private void explainSpending() {
        Transaction[] list = tm.findByAccount(user.getAccountId());
        if (list.length == 0) {
            result.setText("You have no transactions yet, so there is nothing to explain.\n");
            return;
        }
        result.setText("Asking the AI, please wait...\n");
        new Thread(() -> {
            String reply;
            try {
                reply = advisor.explainSpending(user, list);
            } catch (AIServiceException e) {
                reply = "The AI is not available right now: " + e.getMessage()
                        + "\nEverything else in the e-wallet still works.";
            } catch (RuntimeException e) {
                reply = "The AI is not available right now: unexpected "
                        + e.getClass().getSimpleName() + "."
                        + "\nEverything else in the e-wallet still works.";
            }
            final String text = reply;
            javax.swing.SwingUtilities.invokeLater(() -> result.setText(text + "\n"));
        }).start();
    }

    /** Saves this student's statement to reports/statement_<id>.txt. */
    private void exportStatement() {
        String path = reports.generateStatement(user, tm);
        if (path != null) {
            result.setText("Statement saved to " + path + "\n");
        } else {
            result.setText("The statement could not be saved.\n");
        }
    }

    /** Records why an action failed in the result area and keeps a FAILED record. */
    private void failed(String type, String to, double amount, String message) {
        result.setText(message + "\n");
        record(type, to, amount, 0.0, "FAILED");
    }

    /** Records one action by this student. For a top-up, "to" is the student. */
    private void record(String type, String to, double amount, double fee, String status) {
        String time = LocalDateTime.now().format(TIME_FORMAT);
        double roundedFee = Math.round(fee * 100) / 100.0;
        Transaction t = new Transaction(tm.generateNewId(), type, user.getAccountId(), to,
                amount, roundedFee, time, status);
        if (!tm.addTransaction(t)) {
            result.append("Warning: the transaction list is full, so this record was not kept.\n");
        }
    }

    /**
     * Parses a money amount typed into a dialog.
     * @return the amount, or null if the input was cancelled or invalid (a message is shown)
     */
    static Double parseAmount(String text, double min, double max) {
        if (text == null) {
            return null;
        }
        try {
            double value = Double.parseDouble(text.trim());
            boolean twoDecimals = Math.round(value * 100) / 100.0 == value;
            if (value >= min && value <= max && twoDecimals) {
                return value + 0.0;
            }
        } catch (NumberFormatException e) {
            // fall through to the message below
        }
        JOptionPane.showMessageDialog(null,
                String.format("Please enter an amount from %.2f to %.2f, with at most 2 decimals.", min, max),
                "Invalid amount", JOptionPane.WARNING_MESSAGE);
        return null;
    }
}
