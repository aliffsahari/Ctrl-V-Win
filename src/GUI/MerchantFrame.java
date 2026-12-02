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
 * The window a merchant sees after logging in: balance, payments received,
 * a sales summary and refunds. A result area shows what happened, like the
 * console output did.
 *
 * Owner: GUI addition, Group 6.
 */
public class MerchantFrame {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final WalletGUI app;
    private final MerchantAccount user;
    private final AccountManager am;
    private final TransactionManager tm;

    private JDialog frame;
    private JTextArea result;
    private JLabel balanceLabel;

    MerchantFrame(WalletGUI app, MerchantAccount user, AccountManager am, TransactionManager tm) {
        this.app = app;
        this.user = user;
        this.am = am;
        this.tm = tm;
    }

    /** Builds and shows the window, and blocks until the merchant logs out. */
    void show() {
        frame = new JDialog((java.awt.Frame) null,
                "Merchant Menu (" + user.getAccountId() + ", " + user.getBusinessName() + ")");
        frame.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        frame.setLayout(new BorderLayout(10, 10));

        balanceLabel = new JLabel();
        refreshBalance();
        frame.add(balanceLabel, BorderLayout.NORTH);

        JPanel buttons = new JPanel(new GridLayout(2, 2, 5, 5));
        buttons.add(mk("View balance", e -> viewBalance()));
        buttons.add(mk("Payments received", e -> viewReceivedPayments()));
        buttons.add(mk("Sales summary", e -> viewSalesSummary()));
        buttons.add(mk("Refund a payment", e -> doRefund()));
        frame.add(buttons, BorderLayout.CENTER);

        JButton logout = mk("Log out", e -> frame.dispose());
        frame.add(logout, BorderLayout.EAST);

        result = new JTextArea();
        result.setEditable(false);
        result.setFont(new java.awt.Font("Monospaced", java.awt.Font.PLAIN, 13));
        JScrollPane scroll = new JScrollPane(result);
        scroll.setPreferredSize(new Dimension(640, 220));
        frame.add(scroll, BorderLayout.SOUTH);

        frame.pack();
        frame.setSize(680, 420);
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
        balanceLabel.setText(String.format("Business: %s   |   Balance: RM %.2f%s",
                user.getBusinessName(), user.getBalance(), user.isFrozen() ? "   |   FROZEN" : ""));
    }

    /** Shows the business name, balance and a frozen warning. */
    private void viewBalance() {
        result.setText("Business: " + user.getBusinessName()
                + String.format("%nBalance: RM %.2f%n", user.getBalance()));
        if (user.isFrozen()) {
            result.append("Status: FROZEN (refunds are blocked)\n");
        }
    }

    /** Lists the successful payments that students made to this merchant. */
    private void viewReceivedPayments() {
        Transaction[] list = tm.findByAccount(user.getAccountId());
        StringBuilder sb = new StringBuilder();
        int shown = 0;
        for (int i = 0; i < list.length; i++) {
            if (isPaymentToMe(list[i]) && isSuccess(list[i])) {
                shown++;
                sb.append(shown).append(". ").append(list[i]).append('\n');
            }
        }
        if (shown == 0) {
            sb.append("No payments received yet.\n");
        }
        result.setText(sb.toString());
    }

    /** Totals the successful sales, the 1.5% fees and the refunds paid. */
    private void viewSalesSummary() {
        Transaction[] list = tm.findByAccount(user.getAccountId());
        int count = 0;
        double sales = 0, fees = 0, refunds = 0;
        for (int i = 0; i < list.length; i++) {
            Transaction t = list[i];
            if (!isSuccess(t)) {
                continue;
            }
            if (isPaymentToMe(t)) {
                count++;
                sales += t.getAmount();
                fees += t.getFee();
            } else if (t.getType().equals("REFUND") && t.getSenderId().equals(user.getAccountId())) {
                refunds += t.getAmount();
            }
        }
        result.setText(String.format(
                "Payments received: %d%nTotal sales:  RM %.2f%nTotal fees:   RM %.2f%nRefunds paid: RM %.2f%nNet income:   RM %.2f%n",
                count, sales, fees, refunds, sales - fees - refunds));
    }

    /** Gives back the money of one payment, after the merchant confirms. A failed refund is recorded as FAILED. */
    private void doRefund() {
        String id = JOptionPane.showInputDialog(frame, "Transaction ID to refund (e.g. T00002):");
        if (id == null || id.trim().isEmpty()) {
            return;
        }
        id = id.trim().toUpperCase();
        Transaction t = findTransaction(id);
        if (t == null || !isPaymentToMe(t)) {
            result.setText("No payment to you with ID " + id + ".\n");
            return;
        }
        if (!isSuccess(t)) {
            result.setText("This payment cannot be refunded (status: " + t.getStatus() + ").\n");
            return;
        }
        if (alreadyRefunded(t)) {
            result.setText("This payment has already been refunded.\n");
            return;
        }
        Account student = am.findById(t.getSenderId());
        if (student == null) {
            result.setText("The student account " + t.getSenderId() + " no longer exists.\n");
            return;
        }
        double amount = t.getAmount();
        int ok = JOptionPane.showConfirmDialog(frame,
                String.format("Refund RM %.2f to %s?", amount, student.getName()),
                "Confirm refund", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (ok != JOptionPane.OK_OPTION) {
            result.setText("Refund cancelled.\n");
            return;
        }
        try {
            user.pay(student, amount);
            record("REFUND", student.getAccountId(), amount, "SUCCESS");
            refreshBalance();
            result.setText(String.format("Refund done. New balance: RM %.2f%n", user.getBalance()));
        } catch (InsufficientFundsException e) {
            failed(student.getAccountId(), amount, "Refund failed. " + e.getMessage());
        } catch (DailyLimitExceededException e) {
            failed(student.getAccountId(), amount, "Refund failed. " + e.getMessage());
        } catch (AccountFrozenException e) {
            failed(student.getAccountId(), amount, "Refund failed. " + e.getMessage());
        }
    }

    /** True when t is a payment that a student made to this merchant (any status). */
    private boolean isPaymentToMe(Transaction t) {
        return t.getType().equals("PAYMENT") && user.getAccountId().equalsIgnoreCase(t.getReceiverId());
    }

    /** True when the transaction went through. */
    private boolean isSuccess(Transaction t) {
        return "SUCCESS".equals(t.getStatus());
    }

    /**
     * Stops the same money from being refunded twice, the same way the console
     * MerchantMenu does: it counts the successful payments and refunds of the
     * same amount between this merchant and this student.
     */
    private boolean alreadyRefunded(Transaction payment) {
        String me = user.getAccountId();
        String student = payment.getSenderId();
        int payments = 0;
        int refunds = 0;
        for (int i = 0; i < tm.getCount(); i++) {
            Transaction t = tm.getAt(i);
            if (!isSuccess(t) || Math.abs(t.getAmount() - payment.getAmount()) >= 0.005) {
                continue;   // failed, or a different amount
            }
            if (t.getType().equals("PAYMENT") && student.equalsIgnoreCase(t.getSenderId())
                    && me.equalsIgnoreCase(t.getReceiverId())) {
                payments++;
            } else if (t.getType().equals("REFUND") && me.equalsIgnoreCase(t.getSenderId())
                    && student.equalsIgnoreCase(t.getReceiverId())) {
                refunds++;
            }
        }
        return refunds >= payments;
    }

    /** Finds a transaction by its ID with a loop, or returns null. */
    private Transaction findTransaction(String id) {
        for (int i = 0; i < tm.getCount(); i++) {
            Transaction t = tm.getAt(i);
            if (t.getTransactionId().equalsIgnoreCase(id)) {
                return t;
            }
        }
        return null;
    }

    /** Records why a refund failed and keeps a FAILED record of it. */
    private void failed(String to, double amount, String message) {
        result.setText(message + "\n");
        record("REFUND", to, amount, "FAILED");
    }

    /** Records one refund by this merchant (refunds have no fee). */
    private void record(String type, String to, double amount, String status) {
        String time = LocalDateTime.now().format(TIME_FORMAT);
        Transaction t = new Transaction(tm.generateNewId(), type, user.getAccountId(), to, amount, 0.0, time, status);
        if (!tm.addTransaction(t)) {
            result.append("Warning: the transaction list is full, so this record was not kept.\n");
        }
    }
}
