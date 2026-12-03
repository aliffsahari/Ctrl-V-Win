import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.border.EmptyBorder;

/**
 * The admin screen: overview numbers, the list of accounts (freeze, unfreeze,
 * delete), creating accounts and the admin report. Same rules and messages as
 * the console's AdminMenu (through WalletService).
 *
 * Owner: Rinn (Interface and Quality Developer), Group 6.
 */
public final class AdminFrame extends DashboardFrame {
    private static final long serialVersionUID = 1L;

    // overview
    private final Widgets.Stat statAccounts = new Widgets.Stat("Accounts", "users", Theme.INDIGO_600);
    private final Widgets.Stat statMoney = new Widgets.Stat("Money in all wallets", "wallet", Theme.GREEN);
    private final Widgets.Stat statTransactions = new Widgets.Stat("Transactions", "receipt", Theme.VIOLET_600);
    private final Widgets.Stat statFrozen = new Widgets.Stat("Frozen accounts", "snow", Theme.BLUE);
    private final Widgets.Stat statFees = new Widgets.Stat("Fees collected", "percent", Theme.AMBER);
    private final Widgets.Stat statTop = new Widgets.Stat("Top spender", "trend", Theme.RED);
    private final Charts.BarChart typeChart = new Charts.BarChart();
    private final Tables.TxTable latestTable;

    // accounts
    private final Widgets.ChipGroup accountFilter = new Widgets.ChipGroup("All", "Students", "Merchants", "Frozen");
    private final Widgets.Field accountSearch = Widgets.Field.text(null, "Search ID or name").compact();
    private final JLabel accountCount = Widgets.label(" ", Font.PLAIN, 13, Theme.TEXT_2);
    private final Tables.AccountTable accountTable = new Tables.AccountTable("No accounts match.");
    private final JLabel selectedLine = Widgets.label(" ", Font.BOLD, 14, Theme.TEXT);
    private final Widgets.Btn freezeButton = new Widgets.Btn("Freeze", Widgets.Btn.OUTLINE).icon("snow");
    private final Widgets.Btn unfreezeButton = new Widgets.Btn("Unfreeze", Widgets.Btn.OUTLINE).icon("sun");
    private final Widgets.Btn deleteButton = new Widgets.Btn("Delete", Widgets.Btn.DANGER_SOFT).icon("trash");
    private final Widgets.Banner accountBanner = new Widgets.Banner();

    // create
    private final Widgets.Segmented createType = new Widgets.Segmented("Student", "Merchant");
    private final Widgets.Field newMatric = Widgets.Field.digits("Matric number", "8 digits", InputValidator.MATRIC_LENGTH);
    private final Widgets.Field newName = Widgets.Field.text("Full name", "Full name");
    private final Widgets.Field newBusiness = Widgets.Field.text("Business name", "e.g. Kopi Corner");
    private final Widgets.Field newPin = Widgets.Field.pin("PIN", "4 digits", InputValidator.PIN_LENGTH);
    private final Widgets.Field newPin2 = Widgets.Field.pin("Type the PIN again", "4 digits", InputValidator.PIN_LENGTH);
    private final Widgets.Field newBalance = Widgets.Field.money("Opening balance", "0.00");
    private final Widgets.Field newLimit = Widgets.Field.money("Daily limit", "500.00");
    private final Widgets.Banner createBanner = new Widgets.Banner();

    // report
    private final Widgets.Banner reportBanner = new Widgets.Banner();
    private final JTextArea reportText = new JTextArea();
    private final JPanel reportPreview = new JPanel(new BorderLayout());
    private final Widgets.Btn openFolder = new Widgets.Btn("Open the reports folder", Widgets.Btn.OUTLINE).icon("folder");

    AdminFrame(WalletGUI app, WalletService service) {
        super(app, service, "Administrator", "Admin ID admin", "ADMIN", "shield");
        latestTable = new Tables.TxTable(Tables.TxTable.ADMIN, service, "No transactions yet.");
        addPage("home", "Overview", "grid", "Admin overview", "The whole e-wallet at a glance.", buildHome());
        addPage("accounts", "Accounts", "users", "Accounts", "Find, freeze, unfreeze or delete accounts.",
                buildAccounts());
        addPage("create", "New account", "user-plus", "Create an account",
                "A new student or merchant account.", buildCreate());
        addPage("report", "Admin report", "chart", "Admin report", "Save the report for the whole system.",
                buildReport());
        showPage("home");
    }

    @Override
    protected void refreshPage(String key) {
        if ("home".equals(key)) {
            refreshHome();
        } else if ("accounts".equals(key)) {
            reloadAccounts();
        }
    }

    // =====================================================================
    // Overview
    // =====================================================================

    private JPanel buildHome() {
        Widgets.ScrollPage page = new Widgets.ScrollPage(20);
        statAccounts.setName("admin.statAccounts");
        statMoney.setName("admin.statMoney");
        Widgets.Card chartCard = new Widgets.Card(10);
        chartCard.add(Widgets.heading("Successful transactions by type", "How people use the e-wallet", null));
        chartCard.add(typeChart);
        Widgets.Card latestCard = new Widgets.Card(12).pad(18, 18, 18, 18);
        latestCard.add(Widgets.heading("Latest transactions", "The 8 newest in the whole system", null));
        latestCard.add(latestTable);

        page.add(Widgets.columns(14, new double[] {1, 1, 1}, statAccounts, statMoney, statTransactions));
        page.add(Widgets.columns(14, new double[] {1, 1, 1}, statFrozen, statFees, statTop));
        page.add(chartCard);
        page.add(latestCard);
        return page;
    }

    private void refreshHome() {
        double[] n = service.adminNumbers();
        statAccounts.set(String.valueOf((int) n[0]), (int) n[1] + " students, " + (int) n[2] + " merchants");
        statMoney.set(Theme.money(n[4]), "all balances added together");
        statTransactions.set(String.valueOf((int) n[5]), (int) n[6] + " failed or other");
        statFrozen.set(String.valueOf((int) n[3]), n[3] == 1 ? "1 account cannot send money" : "accounts that cannot send money");
        statFees.set(Theme.money(n[7]), "from successful transactions");
        String[] top = service.topSpender();
        statTop.set(top == null ? "-" : top[1], top == null ? "nobody has spent yet" : service.displayName(top[0]) + " (" + top[0] + ")");
        typeChart.setData(new String[] {"Top-ups", "Payments", "Transfers", "Refunds"}, service.typeCounts(),
                new Color[] {new Color(0x10B981), Theme.INDIGO_500, Theme.VIOLET_600, new Color(0xF59E0B)}, false);
        latestTable.setRows(service.latest(8), "", null);
        revalidate();
        repaint();
    }

    // =====================================================================
    // Accounts
    // =====================================================================

    private JPanel buildAccounts() {
        Widgets.ScrollPage page = new Widgets.ScrollPage(20);
        accountSearch.input().setName("accounts.search");
        accountSearch.onChange(this::reloadAccounts);
        accountSearch.setPreferredSize(new Dimension(260, 52));
        accountFilter.setName("accounts.filter");
        accountFilter.onChange(i -> reloadAccounts());
        accountTable.onSelect(this::showSelected);
        freezeButton.setName("accounts.freeze");
        unfreezeButton.setName("accounts.unfreeze");
        deleteButton.setName("accounts.delete");
        accountBanner.setName("accounts.banner");
        freezeButton.addActionListener(e -> doFreeze(true));
        unfreezeButton.addActionListener(e -> doFreeze(false));
        deleteButton.addActionListener(e -> doDelete());

        JPanel top = new JPanel(new BorderLayout(16, 0));
        top.setOpaque(false);
        top.add(accountFilter, BorderLayout.CENTER);
        top.add(accountSearch, BorderLayout.EAST);

        JPanel actions = new JPanel(new BorderLayout(12, 0));
        actions.setOpaque(false);
        actions.add(selectedLine, BorderLayout.CENTER);
        actions.add(Widgets.row(8, freezeButton, unfreezeButton, deleteButton), BorderLayout.EAST);

        Widgets.Card c = new Widgets.Card(12).pad(18, 18, 18, 18);
        c.add(actions);
        c.add(accountBanner);
        c.add(accountCount);
        c.add(accountTable);

        page.add(top);
        page.add(c);
        return page;
    }

    private void reloadAccounts() {
        Account keep = accountTable.selected();
        Account[] all = service.accounts();
        int filter = accountFilter.selected();
        String q = accountSearch.text().trim().toLowerCase(Locale.ROOT);
        int count = 0;
        for (int i = 0; i < all.length; i++) {
            if (keep(all[i], filter, q)) {
                count++;
            }
        }
        Account[] shown = new Account[count];
        int next = 0;
        for (int i = 0; i < all.length; i++) {
            if (keep(all[i], filter, q)) {
                shown[next] = all[i];
                next++;
            }
        }
        accountCount.setText("Showing " + shown.length + " of " + all.length + " account" + (all.length == 1 ? "" : "s"));
        accountTable.setRows(shown);
        if (keep != null) {
            accountTable.select(keep.getAccountId());
        }
        showSelected();
    }

    private static boolean keep(Account a, int filter, String q) {
        if (filter == 1 && !(a instanceof StudentAccount)) {
            return false;
        }
        if (filter == 2 && !(a instanceof MerchantAccount)) {
            return false;
        }
        if (filter == 3 && !a.isFrozen()) {
            return false;
        }
        if (q.isEmpty()) {
            return true;
        }
        String business = a instanceof MerchantAccount ? ((MerchantAccount) a).getBusinessName() : "";
        String text = (a.getAccountId() + " " + a.getName() + " " + business).toLowerCase(Locale.ROOT);
        return text.contains(q);
    }

    /** Shows the chosen account and turns on only the buttons that make sense for it. */
    private void showSelected() {
        Account a = accountTable.selected();
        if (a == null) {
            selectedLine.setText("Click an account in the table");
            selectedLine.setForeground(Theme.MUTED);
            freezeButton.setEnabled(false);
            unfreezeButton.setEnabled(false);
            deleteButton.setEnabled(false);
            return;
        }
        selectedLine.setText(a.getName() + "  (" + a.getAccountId() + ")");
        selectedLine.setForeground(Theme.TEXT);
        freezeButton.setEnabled(!a.isFrozen());
        unfreezeButton.setEnabled(a.isFrozen());
        deleteButton.setEnabled(true);
    }

    private void doFreeze(boolean freeze) {
        accountBanner.hideBanner();
        Account a = accountTable.selected();
        if (a == null) {
            accountBanner.show(Widgets.Banner.ERROR, "", "Please click an account in the table first.");
            return;
        }
        WalletService.Result r = service.setFrozen(a.getAccountId(), freeze);
        updateSaved();
        reloadAccounts();
        accountBanner.show(r.ok ? Widgets.Banner.OK : Widgets.Banner.ERROR, "", r.message);
    }

    private void doDelete() {
        accountBanner.hideBanner();
        Account a = accountTable.selected();
        if (a == null) {
            accountBanner.show(Widgets.Banner.ERROR, "", "Please click an account in the table first.");
            return;
        }
        String warning = a.getBalance() > 0
                ? String.format(Locale.US, "Warning: this account still has RM %.2f. ", a.getBalance()) : "";
        boolean yes = Dialogs.confirm(this, "Delete this account?",
                warning + "Delete this account for good? This cannot be undone.",
                new String[][] {
                    {"Account", a.getName() + " (" + a.getAccountId() + ")"},
                    {"Type", a.getAccountType()},
                    {"Status", a.isFrozen() ? "FROZEN" : "ACTIVE"},
                    {"Balance", Theme.money(a.getBalance())}},
                "Delete for good", true);
        if (!yes) {
            accountBanner.show(Widgets.Banner.INFO, "", "Nothing was deleted.");
            return;
        }
        WalletService.Result r = service.deleteAccount(a.getAccountId());
        updateSaved();
        reloadAccounts();
        accountBanner.show(r.ok ? Widgets.Banner.OK : Widgets.Banner.ERROR, "", r.message);
    }

    // =====================================================================
    // Create an account
    // =====================================================================

    private JPanel buildCreate() {
        Widgets.ScrollPage page = new Widgets.ScrollPage(20);
        createType.setName("create.type");
        createType.onChange(i -> showCreateType());
        newMatric.input().setName("create.matric");
        newName.input().setName("create.name");
        newBusiness.input().setName("create.business");
        newPin.input().setName("create.pin");
        newPin2.input().setName("create.pin2");
        newBalance.input().setName("create.balance");
        newLimit.input().setName("create.limit");
        createBanner.setName("create.banner");
        newLimit.setText(String.format(Locale.US, "%.2f", StudentAccount.DEFAULT_DAILY_LIMIT));
        newBalance.setText("0.00");
        Widgets.Btn submit = new Widgets.Btn("Create account", Widgets.Btn.PRIMARY).icon("user-plus").wide();
        submit.setName("create.submit");
        submit.addActionListener(e -> doCreate());
        newPin2.onEnter(this::doCreate);

        Widgets.Card form = new Widgets.Card(12);
        form.add(Widgets.heading("New account", "The same checks as the console version.", null));
        form.add(createType);
        form.add(Widgets.columns(14, new double[] {1, 1}, newMatric, newName));
        form.add(newBusiness);
        form.add(Widgets.columns(14, new double[] {1, 1}, newPin, newPin2));
        form.add(Widgets.columns(14, new double[] {1, 1}, newBalance, newLimit));
        form.add(submit);
        form.add(createBanner);

        Widgets.Card info = new Widgets.Card(16);
        info.add(Widgets.heading("Rules", null, null));
        info.add(Widgets.infoLine("user", Theme.INDIGO_600, "Students",
                "The account ID is the 8-digit matric number. The daily limit is from RM 10.00 to RM 5,000.00."));
        info.add(Widgets.infoLine("store", Theme.AMBER, "Merchants",
                "The account ID is made for you (M0001, M0002, ...). They need a business name."));
        info.add(Widgets.infoLine("wallet", Theme.GREEN, "Opening balance",
                "From RM 0.00 to RM 5,000.00, with at most 2 decimals."));
        info.add(Widgets.infoLine("alert", Theme.RED, "No | character",
                "Names cannot contain |, because it separates the fields in the data files."));

        page.add(Widgets.columns(20, new double[] {0.6, 0.4}, form, info));
        showCreateType();
        return page;
    }

    private void showCreateType() {
        boolean student = createType.selected() == 0;
        newMatric.setVisible(student);
        newLimit.setVisible(student);
        newBusiness.setVisible(!student);
        revalidate();
        repaint();
    }

    private void doCreate() {
        Widgets.Field[] all = {newMatric, newName, newBusiness, newPin, newPin2, newBalance, newLimit};
        for (int i = 0; i < all.length; i++) {
            all[i].clearMessage();
        }
        createBanner.hideBanner();
        boolean student = createType.selected() == 0;
        WalletService.Result r = service.createAccount(student, newMatric.text(), newName.text(), newPin.text(),
                newPin2.text(), newBalance.text(), newLimit.text(), newBusiness.text());
        if (!r.ok) {
            if ("pin".equals(r.field) || "pin2".equals(r.field)) {
                newPin.setText("");
                newPin2.setText("");
            }
            Widgets.Field f = fieldFor(r.field);
            if (f != null) {
                f.showError(r.message);
                f.focus();
            } else {
                createBanner.show(Widgets.Banner.ERROR, "Could not create the account", r.message);
            }
            return;
        }
        updateSaved();
        for (int i = 0; i < all.length; i++) {
            all[i].clear();
        }
        newLimit.setText(String.format(Locale.US, "%.2f", StudentAccount.DEFAULT_DAILY_LIMIT));
        newBalance.setText("0.00");
        createBanner.show(Widgets.Banner.OK, "Account created", Widgets.withoutStart(r.message, "Created:"));
    }

    private Widgets.Field fieldFor(String field) {
        if (field == null) {
            return null;
        }
        switch (field) {
            case "matric":
                return newMatric;
            case "name":
                return newName;
            case "business":
                return newBusiness;
            case "pin":
                return newPin;
            case "pin2":
                return newPin2;
            case "balance":
                return newBalance;
            case "limit":
                return newLimit;
            default:
                return null;
        }
    }

    // =====================================================================
    // Admin report
    // =====================================================================

    private JPanel buildReport() {
        Widgets.ScrollPage page = new Widgets.ScrollPage(20);
        Widgets.Btn make = new Widgets.Btn("Generate admin report", Widgets.Btn.PRIMARY).icon("chart");
        make.setName("report.generate");
        make.addActionListener(e -> makeReport());
        openFolder.setName("report.open");
        openFolder.setEnabled(false);
        openFolder.addActionListener(e -> openReportsFolder());
        reportBanner.setName("report.banner");
        reportText.setName("report.text");
        reportText.setEditable(false);
        reportText.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        reportText.setForeground(Theme.TEXT);
        reportText.setBackground(new Color(0xFBFCFE));
        reportText.setBorder(new EmptyBorder(14, 16, 14, 16));
        JScrollPane scroll = new JScrollPane(reportText);
        scroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        scroll.setPreferredSize(new Dimension(400, 420));
        Widgets.slim(scroll);
        reportPreview.setOpaque(false);
        reportPreview.add(scroll, BorderLayout.CENTER);
        reportPreview.setVisible(false);

        Widgets.Card c = new Widgets.Card(16);
        c.add(Widgets.heading("Admin report", "Totals, money in all wallets, fees, the top spender and every account.",
                new Widgets.IconCircle("chart", Theme.INDIGO_600, Theme.INDIGO_50, 40)));
        c.add(Widgets.row(10, make, openFolder));
        c.add(reportBanner);
        c.add(reportPreview);
        page.add(c);
        return page;
    }

    private void makeReport() {
        String path = service.adminReport();
        if (path == null) {
            reportBanner.show(Widgets.Banner.ERROR, "The report could not be saved.",
                    "Check that the program can write to the reports folder.");
            reportPreview.setVisible(false);
            return;
        }
        reportBanner.show(Widgets.Banner.OK, "Report saved", "Find it in the project folder: " + path);
        String text = WalletService.readText(path);
        reportText.setText(text == null ? "(The file was saved but could not be read back.)" : text);
        reportText.setCaretPosition(0);
        reportPreview.setVisible(true);
        openFolder.setEnabled(canOpenFolders());
        reportPreview.revalidate();
    }
}
