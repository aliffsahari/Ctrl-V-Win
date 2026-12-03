import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.Locale;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

/**
 * Everything a merchant (campus shop) sees after logging in: overview with the
 * sales summary, the payments received, and refunds. The numbers and rules are
 * the same as the console's MerchantMenu (through WalletService).
 *
 * Owner: Rinn (Interface and Quality Developer), Group 6.
 */
public final class MerchantFrame extends DashboardFrame {
    private static final long serialVersionUID = 1L;

    private final transient MerchantAccount user;

    // overview
    private final Charts.BalanceCard card = new Charts.BalanceCard("Shop balance");
    private final Widgets.Banner frozenBanner = new Widgets.Banner();
    private final Widgets.Stat statCount = new Widgets.Stat("Payments received", "receipt", Theme.INDIGO_600);
    private final Widgets.Stat statSales = new Widgets.Stat("Total sales", "trend", Theme.GREEN);
    private final Widgets.Stat statFees = new Widgets.Stat("Fees (1.5%)", "percent", Theme.AMBER);
    private final Widgets.Stat statRefunds = new Widgets.Stat("Refunds paid", "refund", Theme.RED);
    private final JLabel netIncome = Widgets.label(" ", Font.BOLD, 28, Theme.TEXT);
    private final JLabel netNote = Widgets.label(" ", Font.PLAIN, 13, Theme.TEXT_2);
    private final JPanel recentList = Widgets.column(0);
    private final Charts.BarChart weekChart = new Charts.BarChart();

    // payments received
    private final JLabel paymentsCount = Widgets.label(" ", Font.PLAIN, 13, Theme.TEXT_2);
    private final Tables.TxTable paymentsTable;

    // refunds
    private final Tables.TxTable refundTable;
    private final JLabel chosenTitle = Widgets.label(" ", Font.BOLD, 15, Theme.TEXT);
    private final JLabel chosenLine = Widgets.label(" ", Font.PLAIN, 13, Theme.TEXT_2);
    private final Widgets.Badge chosenState = new Widgets.Badge("", Theme.TEXT_2, Theme.SOFT, null);
    private final Widgets.Btn refundButton = new Widgets.Btn("Refund", Widgets.Btn.PRIMARY).icon("refund");
    private final Widgets.Banner refundBanner = new Widgets.Banner();

    MerchantFrame(WalletGUI app, WalletService service, MerchantAccount user) {
        super(app, service, user.getBusinessName(), "Merchant " + user.getAccountId(), "MERCHANT", "store");
        this.user = user;
        paymentsTable = new Tables.TxTable(Tables.TxTable.MERCHANT, service, "No payments received yet.");
        refundTable = new Tables.TxTable(Tables.TxTable.REFUNDS, service, "No payments to refund yet.");
        addPage("home", "Overview", "home", user.getBusinessName(), "Your shop today.", buildHome());
        addPage("payments", "Payments received", "receipt", "Payments received",
                "Every successful payment students made to your shop.", buildPayments());
        addPage("refunds", "Refunds", "refund", "Refunds", "Give a student their money back.", buildRefunds());
        showPage("home");
    }

    @Override
    protected void refreshPage(String key) {
        if ("home".equals(key)) {
            refreshHome();
        } else if ("payments".equals(key)) {
            reloadPayments();
        } else if ("refunds".equals(key)) {
            reloadRefunds();
        }
    }

    // =====================================================================
    // Overview
    // =====================================================================

    private JPanel buildHome() {
        Widgets.ScrollPage page = new Widgets.ScrollPage(20);
        card.setName("home.balance");
        netIncome.setName("home.net");
        frozenBanner.setName("home.frozen");

        Widgets.Card netCard = new Widgets.Card(10);
        netCard.add(Widgets.heading("Net income", "Sales minus fees and refunds",
                new Widgets.IconCircle("wallet", Theme.GREEN, Theme.GREEN_BG, 38)));
        netCard.add(netIncome);
        netCard.add(netNote);
        netCard.add(Widgets.paragraph("Students pay the full price. A 1.5% fee is taken from each payment "
                + "before it reaches your balance.", 12, Theme.MUTED));

        Widgets.Card recentCard = new Widgets.Card(8);
        Widgets.Btn viewAll = new Widgets.Btn("View all", Widgets.Btn.GHOST).small();
        viewAll.setName("home.viewAll");
        viewAll.addActionListener(e -> showPage("payments"));
        recentCard.add(Widgets.heading("Latest payments", "The newest successful payments", viewAll));
        recentCard.add(recentList);

        Widgets.Card weekCard = new Widgets.Card(10);
        weekCard.add(Widgets.heading("Sales in the last 7 days", "Successful payments per day", null));
        weekCard.add(weekChart);

        page.add(frozenBanner);
        page.add(Widgets.columns(20, new double[] {0.56, 0.44}, card, netCard));
        page.add(Widgets.columns(14, new double[] {1, 1, 1, 1}, statCount, statSales, statFees, statRefunds));
        page.add(Widgets.columns(20, new double[] {0.5, 0.5}, recentCard, weekCard));
        return page;
    }

    private void refreshHome() {
        card.setOwner(user.getBusinessName(), "MERCHANT ID", user.getAccountId(), "MERCHANT");
        card.setFrozen(user.isFrozen());
        card.setBalance(user.getBalance(), true);
        if (user.isFrozen()) {
            frozenBanner.show(Widgets.Banner.WARN, "Your account is frozen",
                    "Refunds are blocked and students cannot pay you. Please contact the admin.");
        } else {
            frozenBanner.hideBanner();
        }
        double[] s = service.salesSummary(user);
        statCount.set(String.valueOf((int) s[0]), s[0] == 1 ? "1 successful payment" : (int) s[0] + " successful payments");
        statSales.set(Theme.money(s[1]), "before fees");
        statFees.set(Theme.money(s[2]), "1.5% of each payment");
        statRefunds.set(Theme.money(s[3]), "money given back");
        netIncome.setText(Theme.money(s[4]));
        netNote.setText(Theme.money(s[1]) + " sales - " + Theme.money(s[2]) + " fees - " + Theme.money(s[3]) + " refunds");

        recentList.removeAll();
        Transaction[] list = WalletService.reverse(service.paymentsTo(user));
        int shown = 0;
        for (int i = 0; i < list.length && shown < 5; i++) {
            Transaction t = list[i];
            if (!"SUCCESS".equals(t.getStatus())) {
                continue;
            }
            recentList.add(new Widgets.ActivityRow("store", Theme.GREEN, Theme.GREEN_BG,
                    "From " + service.displayName(t.getSenderId()),
                    t.getDateTime() + "  ·  " + t.getTransactionId() + "  ·  fee " + Theme.money(t.getFee()),
                    "+" + Theme.money(t.getAmount()), Theme.GREEN, null));
            shown++;
        }
        if (shown == 0) {
            JPanel empty = new JPanel(new BorderLayout());
            empty.setOpaque(false);
            empty.setBorder(new EmptyBorder(14, 2, 14, 2));
            empty.add(Widgets.label("No payments received yet.", Font.PLAIN, 14, Theme.TEXT_2));
            recentList.add(empty);
        }

        String[] days = WalletService.lastDays(7);
        String[] labels = new String[days.length];
        for (int i = 0; i < days.length; i++) {
            labels[i] = i == days.length - 1 ? "Today"
                    : LocalDate.parse(days[i]).getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.US);
        }
        weekChart.setData(labels, service.salesPerDay(user, 7), new Color[] {new Color(0x10B981)}, true);
        revalidate();
        repaint();
    }

    // =====================================================================
    // Payments received
    // =====================================================================

    private JPanel buildPayments() {
        Widgets.ScrollPage page = new Widgets.ScrollPage(20);
        paymentsCount.setName("payments.count");
        Widgets.Card c = new Widgets.Card(12).pad(18, 18, 18, 18);
        c.add(paymentsCount);
        c.add(paymentsTable);
        page.add(c);
        return page;
    }

    private void reloadPayments() {
        Transaction[] all = WalletService.reverse(service.paymentsTo(user));
        int count = 0;
        double total = 0;
        for (int i = 0; i < all.length; i++) {
            if ("SUCCESS".equals(all[i].getStatus())) {
                count++;
                total += all[i].getAmount();
            }
        }
        Transaction[] ok = new Transaction[count];
        int next = 0;
        for (int i = 0; i < all.length; i++) {
            if ("SUCCESS".equals(all[i].getStatus())) {
                ok[next] = all[i];
                next++;
            }
        }
        paymentsCount.setText(count + " payment" + (count == 1 ? "" : "s") + " received, " + Theme.money(total)
                + " in total, newest first");
        paymentsTable.setRows(ok, user.getAccountId(), null);
    }

    // =====================================================================
    // Refunds
    // =====================================================================

    private JPanel buildRefunds() {
        Widgets.ScrollPage page = new Widgets.ScrollPage(20);
        refundButton.setName("refund.submit");
        refundButton.addActionListener(e -> doRefund());
        refundBanner.setName("refund.banner");
        chosenTitle.setName("refund.chosen");
        refundTable.onSelect(this::showSelected);

        // the bar above the table: the chosen payment, its refund state and the Refund button
        Widgets.Card bar = new Widgets.Card(new BorderLayout(14, 0)).fill(Theme.SOFT).line(new Color(0xEDF0F5)).flat();
        bar.pad(12, 14, 12, 14);
        bar.add(new Widgets.IconCircle("refund", Theme.INDIGO_600, Theme.INDIGO_50, 42), BorderLayout.WEST);
        bar.add(Widgets.column(3, chosenTitle, chosenLine), BorderLayout.CENTER);
        JPanel right = new JPanel(new java.awt.GridBagLayout());
        right.setOpaque(false);
        right.add(Widgets.row(12, chosenState, refundButton));
        bar.add(right, BorderLayout.EAST);

        Widgets.Card c = new Widgets.Card(14).pad(18, 18, 18, 18);
        c.add(Widgets.heading("Payments to your shop", "Click a payment, then press Refund. Only successful payments "
                + "can be refunded, each one only once. Refunds have no fee.", null));
        c.add(bar);
        c.add(refundBanner);
        c.add(refundTable);
        page.add(c);
        return page;
    }

    private void reloadRefunds() {
        Transaction[] oldestFirst = service.paymentsTo(user);
        String[] states = service.refundStates(user, oldestFirst);
        Transaction[] rows = WalletService.reverse(oldestFirst);
        String[] newestStates = new String[states.length];
        for (int i = 0; i < states.length; i++) {
            newestStates[i] = states[states.length - 1 - i];
        }
        refundTable.setRows(rows, user.getAccountId(), newestStates);
        showSelected();
    }

    /** Shows the chosen payment and turns the Refund button on only when it can be refunded. */
    private void showSelected() {
        Transaction t = refundTable.selected();
        if (t == null) {
            chosenTitle.setText("No payment chosen yet");
            chosenTitle.setForeground(Theme.MUTED);
            chosenLine.setText("Click a payment in the table below.");
            chosenState.setVisible(false);
            refundButton.setEnabled(false);
            refundButton.setText("Refund");
            return;
        }
        String state = refundTable.selectedExtra();
        chosenTitle.setText(t.getTransactionId() + "  ·  " + Theme.money(t.getAmount()) + "  ·  "
                + service.displayName(t.getSenderId()));
        chosenTitle.setForeground(Theme.TEXT);
        chosenLine.setText("Paid on " + t.getDateTime() + " by " + t.getSenderId());
        if ("REFUNDABLE".equals(state)) {
            chosenState.set("Can refund", Theme.INDIGO_700, Theme.INDIGO_100, "refund");
        } else if ("REFUNDED".equals(state)) {
            chosenState.set("Already refunded", Theme.GREEN, Theme.GREEN_BG, "check");
        } else if ("NO ACCOUNT".equals(state)) {
            chosenState.set("Student deleted", Theme.TEXT_2, Theme.SOFT, null);
        } else {
            chosenState.set("Payment failed", Theme.RED, Theme.RED_BG, null);
        }
        chosenState.setVisible(true);
        refundButton.setEnabled("REFUNDABLE".equals(state));
        refundButton.setText("Refund " + Theme.money(t.getAmount()));
    }

    private void doRefund() {
        refundBanner.hideBanner();
        Transaction t = refundTable.selected();
        if (t == null) {
            refundBanner.show(Widgets.Banner.ERROR, "", "Please click a payment in the table first.");
            return;
        }
        String problem = service.refundProblem(user, t.getTransactionId());
        if (problem != null) {
            refundBanner.show(Widgets.Banner.ERROR, "", problem);
            return;
        }
        Account student = service.findAccount(t.getSenderId());
        double amount = t.getAmount();
        boolean yes = Dialogs.confirm(this, "Confirm refund",
                String.format(Locale.US, "Refund RM %.2f to %s?", amount, student.getName()),
                new String[][] {
                    {"Payment", t.getTransactionId() + " on " + t.getDateTime()},
                    {"Student", student.getName() + " (" + student.getAccountId() + ")"},
                    {"Shop balance now", Theme.money(user.getBalance())},
                    {"Refund", Theme.money(amount)}},
                "Refund " + Theme.money(amount), false);
        if (!yes) {
            refundBanner.show(Widgets.Banner.INFO, "", "Refund cancelled.");
            return;
        }
        String paymentId = t.getTransactionId();
        WalletService.Result r = service.refund(user, paymentId);
        updateSaved();
        reloadRefunds();
        refundTable.selectById(paymentId);
        showSelected();
        if (!r.ok) {
            refundBanner.show(Widgets.Banner.ERROR, "Refund failed", Widgets.withoutStart(r.message, "Refund failed.")
                    + (r.record != null ? " No money moved. This try is saved as FAILED." : ""));
            return;
        }
        Dialogs.receipt(this, "Refund done", r.message, new String[][] {
            {"Refund ID", r.record == null ? "-" : r.record.getTransactionId()},
            {"For payment", paymentId},
            {"Given back to", student.getName() + " (" + student.getAccountId() + ")"},
            {"Amount", Theme.money(amount)},
            {"New shop balance", Theme.money(user.getBalance())}});
    }
}
