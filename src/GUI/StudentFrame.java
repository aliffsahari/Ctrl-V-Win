import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;

/**
 * Everything a student sees after logging in: overview, top up, pay a merchant,
 * transfer, history, AI insights and the statement. Each action uses the same
 * rules and messages as the console's StudentMenu (through WalletService).
 *
 * Owner: Rinn (Interface and Quality Developer), Group 6.
 */
public final class StudentFrame extends DashboardFrame {
    private static final long serialVersionUID = 1L;
    private static final Color GOLD_DARK = new Color(0xD97706);

    private final transient StudentAccount user;

    // overview
    private final Charts.BalanceCard card = new Charts.BalanceCard("Available balance");
    private final Widgets.Banner frozenBanner = new Widgets.Banner();
    private final JLabel limitLeft = Widgets.label(" ", Font.BOLD, 26, Theme.TEXT);
    private final JLabel limitLeftWords = Widgets.label("left to spend today", Font.PLAIN, 13, Theme.TEXT_2);
    private final JLabel limitSpent = Widgets.label(" ", Font.PLAIN, 13, Theme.TEXT_2);
    private final JLabel limitMax = Widgets.label(" ", Font.PLAIN, 13, Theme.TEXT_2);
    private final Widgets.ProgressBar limitBar = new Widgets.ProgressBar();
    private final JPanel recentList = Widgets.column(0);
    private final Charts.Donut donut = new Charts.Donut();
    private final JPanel donutLegend = Widgets.column(10);
    private final Charts.BarChart weekChart = new Charts.BarChart();

    // top up
    private final Widgets.Field topUpAmount = Widgets.Field.money("Amount", "0.00");
    private final JLabel topUpNow = Widgets.label(" ", Font.PLAIN, 14, Theme.TEXT);
    private final JLabel topUpAfter = Widgets.label(" ", Font.BOLD, 15, Theme.TEXT);
    private final Widgets.Banner topUpBanner = new Widgets.Banner();

    // pay
    private final Widgets.Field merchantSearch = Widgets.Field.text(null, "Search by shop name or ID").compact();
    private final JList<MerchantAccount> merchantList = new JList<>();
    private final Widgets.Field payAmount = Widgets.Field.money("Amount", "0.00");
    private final JPanel payTo = new JPanel(new BorderLayout());
    private final JLabel payYouPay = Widgets.label(" ", Font.PLAIN, 14, Theme.TEXT);
    private final JLabel payShopFee = Widgets.label(" ", Font.PLAIN, 14, Theme.TEXT);
    private final JLabel payShopGets = Widgets.label(" ", Font.PLAIN, 14, Theme.TEXT);
    private final JLabel payLeftToday = Widgets.label(" ", Font.BOLD, 15, Theme.TEXT);
    private final Widgets.Banner payBanner = new Widgets.Banner();

    // transfer
    private final Widgets.Field transferTo = Widgets.Field.digits("Receiver's matric number", "8 digits, e.g. 25000002",
            InputValidator.MATRIC_LENGTH);
    private final JPanel recentPeople = Widgets.row(8);
    private final JLabel recentTitle = Widgets.label("Recent", Font.BOLD, 13, Theme.TEXT_2);
    private final Widgets.Field transferAmount = Widgets.Field.money("Amount", "0.00");
    private final JLabel trAmount = Widgets.label(" ", Font.PLAIN, 14, Theme.TEXT);
    private final JLabel trFee = Widgets.label(" ", Font.PLAIN, 14, Theme.TEXT);
    private final JLabel trTotal = Widgets.label(" ", Font.BOLD, 15, Theme.TEXT);
    private final JLabel trLeft = Widgets.label(" ", Font.PLAIN, 14, Theme.TEXT);
    private final Widgets.Banner transferBanner = new Widgets.Banner();

    // history
    private final Widgets.ChipGroup historyFilter =
            new Widgets.ChipGroup("All", "Top-ups", "Payments", "Transfers", "Refunds", "Failed");
    private final Widgets.Field historySearch = Widgets.Field.text(null, "Search ID, name or amount").compact();
    private final JLabel historyCount = Widgets.label(" ", Font.PLAIN, 13, Theme.TEXT_2);
    private final Tables.TxTable historyTable;

    // AI
    private final Widgets.Btn aiButton = new Widgets.Btn("Explain my spending", Widgets.Btn.PRIMARY).icon("sparkle");
    private final Widgets.Spinner aiSpinner = new Widgets.Spinner(30);
    private final JPanel aiResult = new JPanel(new BorderLayout());
    private final JPanel aiEmpty;
    private final JPanel aiLoading;
    private final JPanel aiAnswerBox;
    private final JTextArea aiAnswer = Widgets.paragraph(" ", 15, Theme.TEXT);
    private final JLabel aiTime = Widgets.label(" ", Font.PLAIN, 12, Theme.MUTED);
    private final Widgets.Banner aiBanner = new Widgets.Banner();
    private final JPanel numbers = Widgets.column(2);

    // statement
    private final Widgets.Banner statementBanner = new Widgets.Banner();
    private final JTextArea statementText = new JTextArea();
    private final JPanel statementPreview = new JPanel(new BorderLayout());
    private final Widgets.Btn openFolder = new Widgets.Btn("Open the reports folder", Widgets.Btn.OUTLINE).icon("folder");

    StudentFrame(WalletGUI app, WalletService service, StudentAccount user) {
        super(app, service, user.getName(), "Matric " + user.getAccountId(), "STUDENT", "user");
        this.user = user;
        historyTable = new Tables.TxTable(Tables.TxTable.STUDENT, service, "No transactions to show.");
        aiEmpty = makeAiEmpty();
        aiLoading = Widgets.row(12, aiSpinner, Widgets.label("Asking the AI, please wait...", Font.BOLD, 14, Theme.TEXT_2));
        aiAnswerBox = makeAiAnswerBox();

        String first = user.getName().trim().split("\\s+")[0];
        addPage("home", "Overview", "home", "Hello, " + first, "Here is your wallet today.", buildHome());
        addPage("topup", "Top up", "plus", "Top up", "Add money to your wallet.", buildTopUp());
        addPage("pay", "Pay a merchant", "store", "Pay a merchant", "Pay a campus shop in seconds.", buildPay());
        addPage("transfer", "Transfer", "send", "Transfer", "Send money to another student.", buildTransfer());
        addPage("history", "History", "clock", "Transaction history", "Everything you sent and received.",
                buildHistory());
        addPage("ai", "AI insights", "sparkle", "AI insights", "Let AI explain where your money goes.", buildAi());
        addPage("statement", "Statement", "file", "Statement", "Save your account statement as a text file.",
                buildStatement());
        showPage("home");
    }

    @Override
    protected void refreshPage(String key) {
        switch (key) {
            case "home":
                refreshHome();
                break;
            case "topup":
                refreshTopUp();
                break;
            case "pay":
                reloadMerchants();
                refreshPay();
                break;
            case "transfer":
                reloadRecentPeople();
                checkReceiver();
                refreshTransfer();
                break;
            case "history":
                reloadHistory();
                break;
            case "ai":
                refreshNumbers();
                break;
            default:
                break;
        }
    }

    // =====================================================================
    // Overview
    // =====================================================================

    private JPanel buildHome() {
        Widgets.ScrollPage page = new Widgets.ScrollPage(20);
        card.setName("home.balance");
        frozenBanner.setName("home.frozen");

        Widgets.Card limitCard = new Widgets.Card(12);
        limitLeft.setName("home.limitLeft");
        JPanel spentRow = new JPanel(new BorderLayout());
        spentRow.setOpaque(false);
        spentRow.add(limitSpent, BorderLayout.WEST);
        spentRow.add(limitMax, BorderLayout.EAST);
        limitCard.add(Widgets.heading("Today's spending", "Your daily limit keeps you safe.",
                new Widgets.IconCircle("shield", Theme.GREEN, Theme.GREEN_BG, 38)));
        limitCard.add(Widgets.column(0, limitLeft, limitLeftWords));
        limitCard.add(limitBar);
        limitCard.add(spentRow);
        limitCard.add(Widgets.paragraph("Payments and transfers (with the RM 0.50 fee) count towards it. "
                + "It starts again at midnight.", 12, Theme.MUTED));

        Widgets.Tile t1 = new Widgets.Tile("Top up", "Add money", "plus", Theme.GREEN);
        Widgets.Tile t2 = new Widgets.Tile("Pay a merchant", "Campus shops", "store", Theme.INDIGO_600);
        Widgets.Tile t3 = new Widgets.Tile("Transfer", "To a friend", "send", Theme.VIOLET_600);
        Widgets.Tile t4 = new Widgets.Tile("Ask AI", "Explain my spending", "sparkle", GOLD_DARK);
        t1.setName("quick.topup");
        t2.setName("quick.pay");
        t3.setName("quick.transfer");
        t4.setName("quick.ai");
        t1.addActionListener(e -> showPage("topup"));
        t2.addActionListener(e -> showPage("pay"));
        t3.addActionListener(e -> showPage("transfer"));
        t4.addActionListener(e -> showPage("ai"));

        Widgets.Btn viewAll = new Widgets.Btn("View all", Widgets.Btn.GHOST).small();
        viewAll.setName("home.viewAll");
        viewAll.addActionListener(e -> showPage("history"));
        Widgets.Card recentCard = new Widgets.Card(8);
        recentCard.add(Widgets.heading("Recent activity", "Your latest 5 transactions", viewAll));
        recentCard.add(recentList);

        Widgets.Card spendCard = new Widgets.Card(14);
        spendCard.add(Widgets.heading("Where your money went", "Successful payments and transfers", null));
        JPanel donutRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        donutRow.setOpaque(false);
        donutRow.add(donut);
        spendCard.add(donutRow);
        spendCard.add(donutLegend);

        Widgets.Card weekCard = new Widgets.Card(10);
        weekCard.add(Widgets.heading("Money out in the last 7 days", "Payments and transfers per day", null));
        weekCard.add(weekChart);

        page.add(frozenBanner);
        page.add(Widgets.columns(20, new double[] {0.56, 0.44}, card, limitCard));
        page.add(Widgets.columns(14, new double[] {1, 1, 1, 1}, t1, t2, t3, t4));
        page.add(Widgets.columns(20, new double[] {0.58, 0.42}, recentCard, spendCard));
        page.add(weekCard);
        return page;
    }

    private void refreshHome() {
        card.setOwner(user.getName(), "MATRIC NO.", user.getAccountId(), "STUDENT");
        card.setFrozen(user.isFrozen());
        card.setBalance(user.getBalance(), true);
        if (user.isFrozen()) {
            frozenBanner.show(Widgets.Banner.WARN, "Your account is frozen",
                    "Payments and transfers are blocked. Top-ups still work. Please contact the admin.");
        } else {
            frozenBanner.hideBanner();
        }

        double limit = user.getDailyLimit();
        double spent = user.getSpentToday();
        limitLeft.setText(Theme.money(user.getRemainingLimit()));
        limitSpent.setText("Spent " + Theme.money(spent));
        limitMax.setText("Limit " + Theme.money(limit));
        limitBar.setValue(limit > 0 ? spent / limit : 0);

        recentList.removeAll();
        Transaction[] list = service.historyNewestFirst(user.getAccountId());
        for (int i = 0; i < list.length && i < 5; i++) {
            recentList.add(activityRow(list[i]));
        }
        if (list.length == 0) {
            recentList.add(emptyLine("No transactions yet. Top up to get started!"));
        }

        double[] n = service.studentNumbers(user.getAccountId());
        double[] parts = {n[1], n[2], n[3]};
        Color[] colours = {Theme.INDIGO_600, Theme.VIOLET_600, GOLD_DARK};
        String[] names = {"Paid to merchants", "Sent to students", "Transfer fees"};
        double total = n[1] + n[2] + n[3];
        donut.setData(parts, colours, Theme.money(total), total > 0 ? "spent in total" : "no spending yet");
        donutLegend.removeAll();
        for (int i = 0; i < parts.length; i++) {
            donutLegend.add(legendRow(colours[i], names[i], parts[i], total));
        }

        String[] days = WalletService.lastDays(7);
        String[] labels = new String[days.length];
        for (int i = 0; i < days.length; i++) {
            LocalDate d = LocalDate.parse(days[i]);
            labels[i] = i == days.length - 1 ? "Today" : d.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.US);
        }
        Color[] barColours = {Theme.INDIGO_500};
        weekChart.setData(labels, service.spendingPerDay(user.getAccountId(), 7), barColours, true);

        revalidate();
        repaint();
    }

    /** One line of the recent activity list, from this student's point of view. */
    private Widgets.ActivityRow activityRow(Transaction t) {
        String type = t.getType();
        boolean failed = !"SUCCESS".equals(t.getStatus());
        boolean topUp = "TOPUP".equals(type);
        boolean out = !topUp && user.getAccountId().equalsIgnoreCase(t.getSenderId());
        String title;
        if (topUp) {
            title = "Top-up";
        } else if ("PAYMENT".equals(type)) {
            title = "Paid " + service.displayName(t.getReceiverId());
        } else if ("TRANSFER".equals(type)) {
            title = out ? "Sent to " + service.displayName(t.getReceiverId())
                    : "Received from " + service.displayName(t.getSenderId());
        } else if ("REFUND".equals(type)) {
            title = "Refund from " + service.displayName(t.getSenderId());
        } else {
            title = Theme.typeName(type);
        }
        String amount = failed ? Theme.money(t.getAmount()) : (out ? "-" : "+") + Theme.money(t.getAmount());
        Color colour = failed ? Theme.MUTED : out ? Theme.TEXT : Theme.GREEN;
        Component badge = failed ? Widgets.Badge.status(t.getStatus()) : null;
        return new Widgets.ActivityRow(Theme.typeIcon(type), Theme.typeColour(type), Theme.typeBackground(type),
                title, t.getDateTime() + "  ·  " + t.getTransactionId(), amount, colour, badge);
    }

    private static JPanel legendRow(Color colour, String name, double value, double total) {
        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.setOpaque(false);
        JLabel dot = new JLabel(new Widgets.Dot(colour));
        JLabel label = Widgets.label(name, Font.PLAIN, 13, Theme.TEXT_2);
        String share = total > 0 ? String.format(Locale.US, "  (%.0f%%)", value * 100 / total) : "";
        JLabel amount = Widgets.label(Theme.money(value) + share, Font.BOLD, 13, Theme.TEXT);
        row.add(dot, BorderLayout.WEST);
        row.add(label, BorderLayout.CENTER);
        row.add(amount, BorderLayout.EAST);
        return row;
    }

    private static JPanel emptyLine(String text) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(14, 2, 14, 2));
        p.add(Widgets.label(text, Font.PLAIN, 14, Theme.TEXT_2), BorderLayout.CENTER);
        return p;
    }

    // =====================================================================
    // Top up
    // =====================================================================

    private JPanel buildTopUp() {
        Widgets.ScrollPage page = new Widgets.ScrollPage(20);
        topUpAmount.input().setName("topup.amount");
        topUpBanner.setName("topup.banner");
        topUpAmount.onChange(this::refreshTopUp);
        Widgets.Btn submit = new Widgets.Btn("Top up now", Widgets.Btn.PRIMARY).icon("plus").wide();
        submit.setName("topup.submit");
        submit.addActionListener(e -> doTopUp());
        topUpAmount.onEnter(this::doTopUp);

        String[] quick = {"10", "20", "50", "100", "200"};
        Component[] chips = new Component[quick.length];
        for (int i = 0; i < quick.length; i++) {
            final String value = quick[i];
            Widgets.Btn chip = new Widgets.Btn("RM " + value, Widgets.Btn.SOFT).small();
            chip.setName("topup.quick" + value);
            chip.addActionListener(e -> {
                topUpAmount.setText(value + ".00");
                topUpAmount.clearMessage();
                topUpAmount.focus();
            });
            chips[i] = chip;
        }

        Widgets.Card form = new Widgets.Card(16);
        form.add(Widgets.heading("Top up your wallet", "Pick an amount or type your own.", null));
        form.add(Widgets.row(8, chips));
        form.add(topUpAmount);
        form.add(Widgets.preview(new String[] {"Balance now", "After the top-up"}, new JLabel[] {topUpNow, topUpAfter}));
        form.add(submit);
        form.add(topUpBanner);

        Widgets.Card info = new Widgets.Card(16);
        info.add(Widgets.heading("Good to know", null, null));
        info.add(Widgets.infoLine("check-circle", Theme.GREEN, "Top-ups are free", "There is no fee to add money."));
        info.add(Widgets.infoLine("card", Theme.INDIGO_600, "From RM 1.00 to RM 5,000.00", "The limit for one top-up."));
        info.add(Widgets.infoLine("shield", Theme.VIOLET_600, "Saved straight away",
                "Your new balance is written to the data file at once."));
        info.add(Widgets.infoLine("snow", Theme.BLUE, "Works on frozen accounts", "Money can come in; it cannot go out."));

        page.add(Widgets.columns(20, new double[] {0.58, 0.42}, form, info));
        return page;
    }

    private void refreshTopUp() {
        topUpNow.setText(Theme.money(user.getBalance()));
        Double amount = WalletService.parseAmount(topUpAmount.text(), WalletService.MIN_TOP_UP, WalletService.MAX_TOP_UP);
        topUpAfter.setText(amount == null ? "-" : Theme.money(user.getBalance() + amount));
    }

    private void doTopUp() {
        topUpBanner.hideBanner();
        Double amount = WalletService.parseAmount(topUpAmount.text(), WalletService.MIN_TOP_UP, WalletService.MAX_TOP_UP);
        if (amount == null) {
            topUpAmount.showError(WalletService.amountRule(WalletService.MIN_TOP_UP, WalletService.MAX_TOP_UP));
            topUpAmount.focus();
            return;
        }
        WalletService.Result r = service.topUp(user, amount);
        updateSaved();
        if (!r.ok) {
            topUpBanner.show(Widgets.Banner.ERROR, "Top-up failed", Widgets.withoutStart(r.message, "Top-up failed:"));
            return;
        }
        topUpAmount.clear();
        refreshTopUp();
        Dialogs.receipt(this, "Top-up successful", r.message, new String[][] {
            {"Transaction ID", r.record == null ? "-" : r.record.getTransactionId()},
            {"Date and time", r.record == null ? "-" : r.record.getDateTime()},
            {"Amount added", Theme.money(amount)},
            {"New balance", Theme.money(user.getBalance())}});
    }

    // =====================================================================
    // Pay a merchant
    // =====================================================================

    private JPanel buildPay() {
        Widgets.ScrollPage page = new Widgets.ScrollPage(20);
        merchantSearch.input().setName("pay.search");
        merchantSearch.onChange(this::reloadMerchants);
        merchantList.setName("pay.list");
        merchantList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        merchantList.setCellRenderer(new MerchantCell());
        merchantList.setFixedCellHeight(64);
        merchantList.setBackground(Color.WHITE);
        merchantList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                refreshPay();
            }
        });
        JScrollPane listScroll = new JScrollPane(merchantList);
        listScroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        listScroll.setPreferredSize(new Dimension(300, 330));
        listScroll.getVerticalScrollBar().setUnitIncrement(16);
        Widgets.slim(listScroll);

        Widgets.Card choose = new Widgets.Card(14);
        choose.add(Widgets.heading("1.  Choose a merchant", "Click a shop in the list.", null));
        choose.add(merchantSearch);
        choose.add(listScroll);

        payAmount.input().setName("pay.amount");
        payBanner.setName("pay.banner");
        payAmount.onChange(this::refreshPay);
        payAmount.onEnter(this::doPay);
        Widgets.Btn submit = new Widgets.Btn("Pay now", Widgets.Btn.PRIMARY).icon("store").wide();
        submit.setName("pay.submit");
        submit.addActionListener(e -> doPay());
        payTo.setOpaque(false);

        Widgets.Card amountCard = new Widgets.Card(14);
        amountCard.add(Widgets.heading("2.  Enter the amount", "The shop pays the 1.5% fee, not you.", null));
        amountCard.add(payTo);
        amountCard.add(payAmount);
        amountCard.add(Widgets.preview(new String[] {"You pay", "Shop's fee (1.5%)", "Shop receives", "Left today after this"},
                new JLabel[] {payYouPay, payShopFee, payShopGets, payLeftToday}));
        amountCard.add(submit);
        amountCard.add(payBanner);

        page.add(Widgets.columns(20, new double[] {0.5, 0.5}, choose, amountCard));
        return page;
    }

    /** Fills the merchant list, keeping only shops that match the search box. */
    private void reloadMerchants() {
        MerchantAccount keep = merchantList.getSelectedValue();
        MerchantAccount[] all = service.merchants();
        String q = merchantSearch.text().trim().toLowerCase(Locale.ROOT);
        int count = 0;
        for (int i = 0; i < all.length; i++) {
            if (matches(all[i], q)) {
                count++;
            }
        }
        MerchantAccount[] shown = new MerchantAccount[count];
        int next = 0;
        for (int i = 0; i < all.length; i++) {
            if (matches(all[i], q)) {
                shown[next] = all[i];
                next++;
            }
        }
        merchantList.setListData(shown);
        if (keep != null) {
            for (int i = 0; i < shown.length; i++) {
                if (shown[i] == keep) {
                    merchantList.setSelectedIndex(i);
                }
            }
        }
        refreshPay();
    }

    private static boolean matches(MerchantAccount m, String q) {
        return q.isEmpty() || m.getBusinessName().toLowerCase(Locale.ROOT).contains(q)
                || m.getAccountId().toLowerCase(Locale.ROOT).contains(q)
                || m.getName().toLowerCase(Locale.ROOT).contains(q);
    }

    private void refreshPay() {
        MerchantAccount shop = merchantList.getSelectedValue();
        payTo.removeAll();
        if (shop == null) {
            JLabel none = Widgets.label("No shop chosen yet", Font.PLAIN, 14, Theme.MUTED);
            none.setIcon(Icons.get("store", 18, Theme.MUTED));
            none.setIconTextGap(10);
            payTo.add(none, BorderLayout.CENTER);
        } else {
            payTo.add(personLine(shop.getBusinessName(), shop.getAccountId(), shop.isFrozen()), BorderLayout.CENTER);
        }
        Double amount = WalletService.parseAmount(payAmount.text(), WalletService.MIN_AMOUNT, WalletService.MAX_AMOUNT);
        if (amount == null) {
            payYouPay.setText("-");
            payShopFee.setText("-");
            payShopGets.setText("-");
            payLeftToday.setText(Theme.money(user.getRemainingLimit()));
        } else {
            double fee = Math.round(amount * MerchantAccount.RECEIVE_FEE_RATE * 100) / 100.0;
            payYouPay.setText(Theme.money(amount));
            payShopFee.setText(Theme.money(fee));
            payShopGets.setText(Theme.money(amount - fee));
            payLeftToday.setText(amount > user.getRemainingLimit() ? "Over the limit"
                    : Theme.money(user.getRemainingLimit() - amount));
        }
        warnBeforeSending(payAmount, amount, 0);
        payTo.revalidate();
        payTo.repaint();
    }

    /**
     * Warns under the amount box before the user presses the button, when the money
     * (amount + fee) is more than the balance or more than what is left of today's limit.
     * The real check still happens in StudentAccount when the money is sent.
     */
    private void warnBeforeSending(Widgets.Field box, Double amount, double fee) {
        if (amount == null) {
            box.clearMessage();
            return;
        }
        double total = amount + fee;
        if (total > user.getBalance() + 1e-9) {
            box.showNote("More than your balance (" + Theme.money(user.getBalance()) + ")", Theme.AMBER, "alert");
        } else if (total > user.getRemainingLimit() + 1e-9) {
            box.showNote("More than you can spend today (" + Theme.money(user.getRemainingLimit()) + " left)",
                    Theme.AMBER, "alert");
        } else {
            box.clearMessage();
        }
    }


    private void doPay() {
        payBanner.hideBanner();
        MerchantAccount shop = merchantList.getSelectedValue();
        if (shop == null) {
            payBanner.show(Widgets.Banner.ERROR, "Choose a merchant", "Please click a shop in the list first.");
            return;
        }
        Double amount = WalletService.parseAmount(payAmount.text(), WalletService.MIN_AMOUNT, WalletService.MAX_AMOUNT);
        if (amount == null) {
            payAmount.showError(WalletService.amountRule(WalletService.MIN_AMOUNT, WalletService.MAX_AMOUNT));
            payAmount.focus();
            return;
        }
        boolean yes = Dialogs.confirm(this, "Confirm payment",
                String.format(Locale.US, "Pay RM %.2f to %s?", amount, shop.getBusinessName()),
                new String[][] {
                    {"Shop", shop.getBusinessName() + " (" + shop.getAccountId() + ")"},
                    {"Your balance now", Theme.money(user.getBalance())},
                    {"You pay", Theme.money(amount)}},
                "Pay " + Theme.money(amount), false);
        if (!yes) {
            payBanner.show(Widgets.Banner.INFO, "", "Payment cancelled.");
            return;
        }
        WalletService.Result r = service.pay(user, shop, amount);
        updateSaved();
        refreshPay();
        if (!r.ok) {
            payBanner.show(Widgets.Banner.ERROR, "Payment failed", Widgets.withoutStart(r.message, "Payment failed.")
                    + (r.record != null ? " No money moved. This try is saved in your history as FAILED." : ""));
            return;
        }
        payAmount.clear();
        refreshPay();
        Dialogs.receipt(this, "Payment successful", r.message, new String[][] {
            {"Transaction ID", r.record == null ? "-" : r.record.getTransactionId()},
            {"Paid to", shop.getBusinessName() + " (" + shop.getAccountId() + ")"},
            {"Date and time", r.record == null ? "-" : r.record.getDateTime()},
            {"Amount", Theme.money(amount)},
            {"New balance", Theme.money(user.getBalance())}});
    }

    /** How a shop looks in the merchant list: letters, name, ID and a FROZEN tag. */
    private static final class MerchantCell extends DefaultListCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected,
                                                      boolean focused) {
            MerchantAccount m = (MerchantAccount) value;
            JPanel row = personLine(m.getBusinessName(), m.getAccountId(), m.isFrozen());
            row.setOpaque(true);
            row.setBackground(selected ? Theme.INDIGO_50 : Color.WHITE);
            row.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, selected ? 4 : 0, 1, 0,
                            selected ? Theme.INDIGO_600 : new Color(0xEEF1F6)),
                    new EmptyBorder(10, selected ? 10 : 14, 10, 14)));
            return row;
        }
    }

    /** Letters circle, a name and an ID, with a FROZEN tag when needed. */
    private static JPanel personLine(String name, String id, boolean frozen) {
        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setOpaque(false);
        row.add(new Widgets.Avatar(name, 40), BorderLayout.WEST);
        row.add(Widgets.column(2, Widgets.label(name, Font.BOLD, 14, Theme.TEXT),
                Widgets.label(id, Font.PLAIN, 12, Theme.TEXT_2)), BorderLayout.CENTER);
        if (frozen) {
            JPanel holder = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 8));
            holder.setOpaque(false);
            holder.add(Widgets.Badge.account(true));
            row.add(holder, BorderLayout.EAST);
        }
        return row;
    }

    // =====================================================================
    // Transfer
    // =====================================================================

    private JPanel buildTransfer() {
        Widgets.ScrollPage page = new Widgets.ScrollPage(20);
        transferTo.input().setName("transfer.to");
        transferAmount.input().setName("transfer.amount");
        transferBanner.setName("transfer.banner");
        transferTo.onChange(this::checkReceiver);
        transferTo.onEnter(transferAmount::focus);
        transferAmount.onChange(this::refreshTransfer);
        transferAmount.onEnter(this::doTransfer);
        Widgets.Btn submit = new Widgets.Btn("Send money", Widgets.Btn.PRIMARY).icon("send").wide();
        submit.setName("transfer.submit");
        submit.addActionListener(e -> doTransfer());

        Widgets.Card who = new Widgets.Card(14);
        who.add(Widgets.heading("1.  Who are you sending to?", "Type your friend's matric number.", null));
        who.add(transferTo);
        who.add(recentTitle);
        who.add(recentPeople);
        who.add(Widgets.paragraph("Tip: the name appears under the box when the matric number is right, "
                + "so you can check before you send.", 12, Theme.MUTED));

        Widgets.Card how = new Widgets.Card(14);
        how.add(Widgets.heading("2.  How much?", "A RM 0.50 fee is added to every transfer.", null));
        how.add(transferAmount);
        how.add(Widgets.preview(new String[] {"Amount", "Transfer fee", "Total from your balance", "Left today after this"},
                new JLabel[] {trAmount, trFee, trTotal, trLeft}));
        how.add(submit);
        how.add(transferBanner);

        page.add(Widgets.columns(20, new double[] {0.5, 0.5}, who, how));
        return page;
    }

    /** Checks the matric number while it is typed and shows the receiver's name. */
    private void checkReceiver() {
        String m = transferTo.text().trim();
        if (m.length() < InputValidator.MATRIC_LENGTH) {
            transferTo.showHint("8 digits, e.g. 25000002");
            return;
        }
        String problem = service.transferProblem(user, m);
        if (problem != null) {
            transferTo.showError(problem);
            return;
        }
        StudentAccount r = service.findStudent(m);
        if (r.isFrozen()) {
            transferTo.showNote("Sending to " + r.getName() + ". This account is frozen, so the transfer will fail.",
                    Theme.AMBER, "alert");
        } else {
            transferTo.showOk("Sending to " + r.getName());
        }
    }

    private void reloadRecentPeople() {
        recentPeople.removeAll();
        String[] ids = service.recentReceivers(user.getAccountId(), 4);
        for (int i = 0; i < ids.length; i++) {
            final String id = ids[i];
            Widgets.Btn chip = new Widgets.Btn(Widgets.shorten(service.displayName(id), 18), Widgets.Btn.SOFT)
                    .icon("user").small();
            chip.setName("transfer.recent" + i);
            chip.setToolTipText(id);
            chip.addActionListener(e -> {
                transferTo.setText(id);
                transferAmount.focus();
            });
            if (i > 0) {
                recentPeople.add(javax.swing.Box.createHorizontalStrut(8));
            }
            recentPeople.add(chip);
        }
        recentPeople.add(javax.swing.Box.createHorizontalGlue());
        recentTitle.setVisible(ids.length > 0);
        recentPeople.setVisible(ids.length > 0);
        recentPeople.revalidate();
        recentPeople.repaint();
    }

    private void refreshTransfer() {
        double fee = StudentAccount.TRANSFER_FEE;
        trFee.setText(Theme.money(fee));
        Double amount = WalletService.parseAmount(transferAmount.text(), WalletService.MIN_AMOUNT, WalletService.MAX_AMOUNT);
        if (amount == null) {
            trAmount.setText("-");
            trTotal.setText("-");
            trLeft.setText(Theme.money(user.getRemainingLimit()));
        } else {
            trAmount.setText(Theme.money(amount));
            trTotal.setText(Theme.money(amount + fee));
            trLeft.setText(amount + fee > user.getRemainingLimit() ? "Over the limit"
                    : Theme.money(user.getRemainingLimit() - amount - fee));
        }
        warnBeforeSending(transferAmount, amount, fee);
    }

    private void doTransfer() {
        transferBanner.hideBanner();
        String problem = service.transferProblem(user, transferTo.text());
        if (problem != null) {
            transferTo.showError(problem);
            transferTo.focus();
            return;
        }
        StudentAccount receiver = service.findStudent(transferTo.text());
        Double amount = WalletService.parseAmount(transferAmount.text(), WalletService.MIN_AMOUNT, WalletService.MAX_AMOUNT);
        if (amount == null) {
            transferAmount.showError(WalletService.amountRule(WalletService.MIN_AMOUNT, WalletService.MAX_AMOUNT));
            transferAmount.focus();
            return;
        }
        double fee = StudentAccount.TRANSFER_FEE;
        boolean yes = Dialogs.confirm(this, "Confirm transfer",
                String.format(Locale.US, "Transfer RM %.2f to %s? The fee is RM %.2f, so RM %.2f leaves your balance.",
                        amount, receiver.getName(), fee, amount + fee),
                new String[][] {
                    {"To", receiver.getName() + " (" + receiver.getAccountId() + ")"},
                    {"Amount", Theme.money(amount)},
                    {"Transfer fee", Theme.money(fee)},
                    {"Total from your balance", Theme.money(amount + fee)}},
                "Send " + Theme.money(amount), false);
        if (!yes) {
            transferBanner.show(Widgets.Banner.INFO, "", "Transfer cancelled.");
            return;
        }
        WalletService.Result r = service.transfer(user, receiver, amount);
        updateSaved();
        refreshTransfer();
        if (!r.ok) {
            transferBanner.show(Widgets.Banner.ERROR, "Transfer failed", Widgets.withoutStart(r.message, "Transfer failed.")
                    + (r.record != null ? " No money moved. This try is saved in your history as FAILED." : ""));
            return;
        }
        transferAmount.clear();
        refreshTransfer();
        reloadRecentPeople();
        Dialogs.receipt(this, "Transfer successful", r.message, new String[][] {
            {"Transaction ID", r.record == null ? "-" : r.record.getTransactionId()},
            {"Sent to", receiver.getName() + " (" + receiver.getAccountId() + ")"},
            {"Date and time", r.record == null ? "-" : r.record.getDateTime()},
            {"Amount + fee", Theme.money(amount) + " + " + Theme.money(fee)},
            {"New balance", Theme.money(user.getBalance())}});
    }

    // =====================================================================
    // History
    // =====================================================================

    private JPanel buildHistory() {
        Widgets.ScrollPage page = new Widgets.ScrollPage(20);
        historySearch.input().setName("history.search");
        historySearch.onChange(this::reloadHistory);
        historyFilter.setName("history.filter");
        historyFilter.onChange(i -> reloadHistory());
        historyCount.setName("history.count");
        historySearch.setPreferredSize(new Dimension(280, 52));

        JPanel top = new JPanel(new BorderLayout(16, 0));
        top.setOpaque(false);
        top.add(historyFilter, BorderLayout.CENTER);
        top.add(historySearch, BorderLayout.EAST);

        Widgets.Card tableCard = new Widgets.Card(12).pad(18, 18, 18, 18);
        tableCard.add(historyCount);
        tableCard.add(historyTable);

        page.add(top);
        page.add(tableCard);
        return page;
    }

    private void reloadHistory() {
        Transaction[] all = service.historyNewestFirst(user.getAccountId());
        int filter = historyFilter.selected();
        String q = historySearch.text().trim().toLowerCase(Locale.ROOT);
        int count = 0;
        for (int i = 0; i < all.length; i++) {
            if (keep(all[i], filter, q)) {
                count++;
            }
        }
        Transaction[] shown = new Transaction[count];
        int next = 0;
        for (int i = 0; i < all.length; i++) {
            if (keep(all[i], filter, q)) {
                shown[next] = all[i];
                next++;
            }
        }
        historyCount.setText("Showing " + shown.length + " of " + all.length + " transaction"
                + (all.length == 1 ? "" : "s") + ", newest first");
        historyTable.setRows(shown, user.getAccountId(), null);
    }

    /** True when a transaction passes the chosen filter and the search text. */
    private boolean keep(Transaction t, int filter, String q) {
        String[] types = {null, "TOPUP", "PAYMENT", "TRANSFER", "REFUND"};
        if (filter >= 1 && filter <= 4 && !types[filter].equals(t.getType())) {
            return false;
        }
        if (filter == 5 && "SUCCESS".equals(t.getStatus())) {
            return false;
        }
        if (q.isEmpty()) {
            return true;
        }
        String text = (t.getTransactionId() + " " + t.getSenderId() + " " + t.getReceiverId() + " "
                + service.displayName(t.getSenderId()) + " " + service.displayName(t.getReceiverId()) + " "
                + Theme.number(t.getAmount()) + " " + String.format(Locale.US, "%.2f", t.getAmount()) + " "
                + t.getStatus() + " " + Theme.typeName(t.getType()) + " " + t.getDateTime()).toLowerCase(Locale.ROOT);
        return text.contains(q);
    }

    // =====================================================================
    // AI insights
    // =====================================================================

    private JPanel buildAi() {
        Widgets.ScrollPage page = new Widgets.ScrollPage(20);
        aiButton.setName("ai.ask");
        aiButton.addActionListener(e -> askAi());
        aiAnswer.setName("ai.answer");
        aiBanner.setName("ai.banner");
        aiResult.setOpaque(false);
        aiResult.add(aiEmpty, BorderLayout.CENTER);

        Widgets.Card aiCard = new Widgets.Card(16);
        JPanel title = new JPanel(new BorderLayout(14, 0));
        title.setOpaque(false);
        title.add(new Widgets.IconCircle("sparkle", Theme.VIOLET_600, Theme.VIOLET_100, 50), BorderLayout.WEST);
        title.add(Widgets.column(4, Widgets.label("Explain my spending", Font.BOLD, 18, Theme.TEXT),
                Widgets.paragraph("The AI reads your transaction history and gives a short summary, "
                        + "your biggest spending habit and one money-saving tip.", 13, Theme.TEXT_2)),
                BorderLayout.CENTER);
        aiCard.add(title);
        aiCard.add(Widgets.row(0, aiButton));
        aiCard.add(aiResult);
        aiCard.add(aiBanner);
        JLabel note = Widgets.label("Every AI answer is also saved in ai_log.txt.",
                Font.PLAIN, 12, Theme.MUTED);
        note.setIcon(Icons.get("info", 14, Theme.MUTED));
        note.setIconTextGap(6);
        aiCard.add(note);

        Widgets.Card numbersCard = new Widgets.Card(12);
        numbersCard.add(Widgets.heading("Your numbers", "Worked out by the app, not by AI", null));
        numbersCard.add(numbers);

        page.add(Widgets.columns(20, new double[] {0.6, 0.4}, aiCard, numbersCard));
        return page;
    }

    private JPanel makeAiEmpty() {
        JPanel box = new JPanel(new BorderLayout(12, 0)) {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(java.awt.Graphics g) {
                java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
                Theme.smooth(g2);
                g2.setColor(Theme.SOFT);
                g2.fill(Widgets.round(0, 0, getWidth(), getHeight(), 16));
                g2.setColor(Theme.BORDER);
                g2.setStroke(new java.awt.BasicStroke(1.2f, java.awt.BasicStroke.CAP_ROUND,
                        java.awt.BasicStroke.JOIN_ROUND, 10f, new float[] {5f, 5f}, 0f));
                g2.draw(Widgets.round(0.6, 0.6, getWidth() - 1.2, getHeight() - 1.2, 16));
                g2.dispose();
            }
        };
        box.setOpaque(false);
        box.setBorder(new EmptyBorder(22, 20, 22, 20));
        box.add(new Widgets.IconCircle("sparkle", Theme.MUTED, Color.WHITE, 40), BorderLayout.WEST);
        box.add(Widgets.column(3, Widgets.label("Your summary will appear here", Font.BOLD, 14, Theme.TEXT_2),
                Widgets.label("Press the button above. It takes a few seconds.", Font.PLAIN, 13, Theme.MUTED)),
                BorderLayout.CENTER);
        return box;
    }

    private JPanel makeAiAnswerBox() {
        Widgets.Card box = new Widgets.Card(10).fill(new Color(0xFAF8FF)).line(new Color(0xE4DCFB)).flat();
        box.pad(18, 20, 18, 20);
        JLabel label = Widgets.label("AI summary", Font.BOLD, 13, Theme.VIOLET_600);
        label.setIcon(Icons.get("sparkle", 16, Theme.VIOLET_600));
        label.setIconTextGap(8);
        box.add(label);
        box.add(aiAnswer);
        box.add(aiTime);
        return box;
    }

    private void showAiPart(JPanel part) {
        aiResult.removeAll();
        aiResult.add(part, BorderLayout.CENTER);
        aiResult.revalidate();
        aiResult.repaint();
    }

    /** Asks the AI on a background thread, so the window does not freeze while waiting. */
    private void askAi() {
        aiBanner.hideBanner();
        Transaction[] list = service.historyOldestFirst(user.getAccountId());
        if (list.length == 0) {
            showAiPart(aiEmpty);
            aiBanner.show(Widgets.Banner.INFO, "", "You have no transactions yet, so there is nothing to explain.");
            return;
        }
        aiButton.setEnabled(false);
        showAiPart(aiLoading);
        aiSpinner.start();
        SwingWorker<String[], Void> worker = new SwingWorker<String[], Void>() {
            @Override
            protected String[] doInBackground() {
                try {
                    return new String[] {"OK", service.explainSpending(user, list)};
                } catch (AIServiceException e) {
                    return new String[] {"FAIL", e.getMessage()};
                } catch (RuntimeException e) {
                    // for example a wrong API_URL in config.txt: the e-wallet must keep running
                    return new String[] {"FAIL", "unexpected " + e.getClass().getSimpleName() + "."};
                }
            }

            @Override
            protected void done() {
                aiSpinner.stop();
                aiButton.setEnabled(true);
                String[] answer;
                try {
                    answer = get();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    answer = new String[] {"FAIL", "the request was stopped."};
                } catch (ExecutionException e) {
                    Throwable cause = e.getCause() == null ? e : e.getCause();
                    answer = new String[] {"FAIL", "unexpected " + cause.getClass().getSimpleName() + "."};
                }
                if ("OK".equals(answer[0])) {
                    aiAnswer.setText(answer[1]);
                    aiTime.setText("Answered at " + LocalTime.now().format(DateTimeFormatter.ofPattern("h:mm a", Locale.US)));
                    showAiPart(aiAnswerBox);
                } else {
                    showAiPart(aiEmpty);
                    String reason = answer[1] == null ? "unknown problem." : answer[1];
                    boolean settings = reason.contains("config.txt") || reason.contains("API");
                    aiBanner.show(Widgets.Banner.WARN, "The AI is not available right now",
                            "Reason: " + reason
                            + "\nEverything else in the e-wallet still works."
                            + (settings ? "\nTo turn the AI on, copy config.txt.example to config.txt and fill in "
                                    + "API_KEY, API_URL and MODEL." : ""));
                }
            }
        };
        worker.execute();
    }

    private void refreshNumbers() {
        double[] n = service.studentNumbers(user.getAccountId());
        String[] fav = service.favouriteMerchant(user.getAccountId());
        numbers.removeAll();
        String[][] rows = {
            {"Topped up", Theme.money(n[0])},
            {"Paid to merchants", Theme.money(n[1])},
            {"Sent to students", Theme.money(n[2])},
            {"Transfer fees paid", Theme.money(n[3])},
            {"Received", Theme.money(n[4])},
            {"Biggest payment", n[5] > 0 ? Theme.money(n[5]) : "-"},
            {"Favourite shop", fav == null ? "-" : service.displayName(fav[0]) + " (" + fav[1] + "x)"},
            {"Failed tries", String.valueOf((int) n[6])}};
        for (int i = 0; i < rows.length; i++) {
            if (i > 0) {
                numbers.add(Widgets.divider());
            }
            numbers.add(Widgets.keyValue(rows[i][0], rows[i][1], false));
        }
        numbers.revalidate();
        numbers.repaint();
    }

    // =====================================================================
    // Statement
    // =====================================================================

    private JPanel buildStatement() {
        Widgets.ScrollPage page = new Widgets.ScrollPage(20);
        Widgets.Btn export = new Widgets.Btn("Export my statement", Widgets.Btn.PRIMARY).icon("file");
        export.setName("statement.export");
        export.addActionListener(e -> exportStatement());
        openFolder.setName("statement.open");
        openFolder.setEnabled(false);
        openFolder.addActionListener(e -> openReportsFolder());
        statementBanner.setName("statement.banner");
        statementText.setName("statement.text");
        statementText.setEditable(false);
        statementText.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        statementText.setForeground(Theme.TEXT);
        statementText.setBackground(new Color(0xFBFCFE));
        statementText.setBorder(new EmptyBorder(14, 16, 14, 16));
        JScrollPane scroll = new JScrollPane(statementText);
        scroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        scroll.setPreferredSize(new Dimension(400, 380));
        Widgets.slim(scroll);
        statementPreview.setOpaque(false);
        statementPreview.add(scroll, BorderLayout.CENTER);
        statementPreview.setVisible(false);

        Widgets.Card c = new Widgets.Card(16);
        c.add(Widgets.heading("Your statement", "A text file with all your transactions and your totals.",
                new Widgets.IconCircle("receipt", Theme.INDIGO_600, Theme.INDIGO_50, 40)));
        c.add(Widgets.row(10, export, openFolder));
        c.add(statementBanner);
        c.add(statementPreview);
        page.add(c);
        return page;
    }

    private void exportStatement() {
        String path = service.exportStatement(user);
        if (path == null) {
            statementBanner.show(Widgets.Banner.ERROR, "The statement could not be saved.",
                    "Check that the program can write to the reports folder.");
            statementPreview.setVisible(false);
            return;
        }
        statementBanner.show(Widgets.Banner.OK, "Statement saved", "Find it in the project folder: " + path);
        String text = WalletService.readText(path);
        statementText.setText(text == null ? "(The file was saved but could not be read back.)" : text);
        statementText.setCaretPosition(0);
        statementPreview.setVisible(true);
        openFolder.setEnabled(canOpenFolders());
        statementPreview.revalidate();
    }
}
