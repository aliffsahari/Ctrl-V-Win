import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JViewport;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;

/**
 * The tables of transactions and accounts, with coloured badges for types and
 * statuses. The data is kept in plain arrays (no ArrayList), like the rest of the project.
 *
 * Owner: Rinn (Interface and Quality Developer), Group 6.
 */
public final class Tables {

    // how each column is drawn
    private static final int TEXT = 0;
    private static final int SMALL = 1;
    private static final int TYPE = 2;
    private static final int STATUS = 3;
    private static final int MONEY = 4;
    private static final int MONEY_GREEN = 5;
    private static final int REFUND = 6;
    private static final int ACCOUNT_STATUS = 7;
    private static final int ROLE = 8;
    private static final int BOLD = 9;

    private static final Color STRIPE = new Color(0xFAFBFE);

    /** No objects are made from this class: it only holds the table classes. */
    private Tables() {
    }

    /** Gives a table the app's look: tall rows, no grid lines, our renderers and column widths. */
    private static WideTable makeTable(AbstractTableModel model, int[] kinds, int[] widths) {
        WideTable t = new WideTable(model);
        t.setRowHeight(46);
        t.setShowGrid(false);
        t.setIntercellSpacing(new Dimension(0, 0));
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.setBackground(Color.WHITE);
        t.setSelectionBackground(Theme.INDIGO_50);
        t.setSelectionForeground(Theme.TEXT);
        t.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        t.setFont(Theme.font(Font.PLAIN, 13));
        JTableHeader header = t.getTableHeader();
        header.setReorderingAllowed(false);
        header.setPreferredSize(new Dimension(100, 40));
        header.setBackground(Theme.SOFT);
        Cell cell = new Cell(kinds);
        for (int i = 0; i < t.getColumnCount(); i++) {
            TableColumn c = t.getColumnModel().getColumn(i);
            c.setCellRenderer(cell);
            c.setHeaderRenderer(new Header(kinds[i]));
            c.setPreferredWidth(widths[i]);
        }
        return t;
    }

    /**
     * Puts the table (with its header) and an "empty" message together. The table never
     * scrolls up and down by itself (the page does that); on a narrow window it scrolls
     * sideways instead of squeezing the columns.
     */
    private static JPanel holder(JTable table, CardLayout cards, String emptyText) {
        JPanel box = new JPanel(cards);
        box.setOpaque(false);
        JScrollPane withRows = new JScrollPane(table, JScrollPane.VERTICAL_SCROLLBAR_NEVER,
                JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        withRows.setBorder(BorderFactory.createEmptyBorder());
        withRows.setViewportBorder(null);
        withRows.getViewport().setBackground(Color.WHITE);
        withRows.setBackground(Color.WHITE);
        withRows.setWheelScrollingEnabled(false);   // so the mouse wheel scrolls the page, not the table
        Widgets.slim(withRows);
        JPanel empty = new JPanel(new BorderLayout(0, 10));
        empty.setOpaque(false);
        empty.setBorder(new EmptyBorder(34, 10, 34, 10));
        JPanel iconRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        iconRow.setOpaque(false);
        iconRow.add(new Widgets.IconCircle("receipt", Theme.MUTED, Theme.SOFT, 52));
        JLabel words = Widgets.label(emptyText, Font.PLAIN, 14, Theme.TEXT_2);
        words.setHorizontalAlignment(SwingConstants.CENTER);
        words.setName("table.empty");
        empty.add(iconRow, BorderLayout.NORTH);
        empty.add(words, BorderLayout.CENTER);
        box.add(withRows, "rows");
        box.add(empty, "empty");
        return box;
    }

    /** A table that keeps its columns at full width and scrolls sideways when the window is too narrow. */
    private static final class WideTable extends JTable {
        private static final long serialVersionUID = 1L;

        WideTable(AbstractTableModel model) {
            super(model);
        }

        /** The width that shows every column fully: the sum of the columns' wanted widths. */
        int neededWidth() {
            int sum = 0;
            for (int i = 0; i < getColumnModel().getColumnCount(); i++) {
                sum += getColumnModel().getColumn(i).getPreferredWidth();
            }
            return sum;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            java.awt.Container p = getParent();
            return !(p instanceof JViewport) || p.getWidth() >= neededWidth();
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(neededWidth(), getRowCount() * getRowHeight());
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }
    }

    /** The height a table needs to show all its rows (plus a sideways scroll bar when it is too narrow). */
    private static Dimension tableSize(JPanel owner, WideTable table) {
        boolean narrow = owner.getWidth() > 0 && owner.getWidth() < table.neededWidth();
        int h = table.getTableHeader().getPreferredSize().height + table.getRowCount() * table.getRowHeight()
                + (narrow ? 12 : 0) + 1;
        return new Dimension(Math.min(table.neededWidth(), 420), h);
    }

    /** Lets the renderer ask a table model for the colour of a money cell. */
    private interface Colours {
        Color colourAt(int row, int column);
    }

    // =====================================================================
    // Transactions
    // =====================================================================

    /** A table of transactions. The columns depend on who is looking (student, merchant, refunds or admin). */
    public static final class TxTable extends JPanel {
        private static final long serialVersionUID = 1L;
        public static final int STUDENT = 0;
        public static final int MERCHANT = 1;
        public static final int REFUNDS = 2;
        public static final int ADMIN = 3;

        private final TxModel model;
        private final WideTable table;
        private final CardLayout cards = new CardLayout();
        private final JPanel box;

        public TxTable(int view, WalletService service, String emptyText) {
            super(new BorderLayout());
            setOpaque(false);
            String[] names;
            int[] kinds;
            int[] widths;
            if (view == MERCHANT) {
                names = new String[] {"Date & time", "ID", "Student", "Amount", "Fee (1.5%)", "You got", "Status"};
                kinds = new int[] {SMALL, BOLD, TEXT, MONEY, MONEY, MONEY_GREEN, STATUS};
                widths = new int[] {140, 92, 200, 100, 90, 100, 100};
            } else if (view == REFUNDS) {
                names = new String[] {"Date & time", "ID", "Student", "Amount", "Payment", "Refund"};
                kinds = new int[] {SMALL, BOLD, TEXT, MONEY, STATUS, REFUND};
                widths = new int[] {140, 92, 210, 100, 100, 130};
            } else if (view == ADMIN) {
                names = new String[] {"Date & time", "ID", "Type", "From", "To", "Amount", "Fee", "Status"};
                kinds = new int[] {SMALL, BOLD, TYPE, TEXT, TEXT, MONEY, MONEY, STATUS};
                widths = new int[] {140, 92, 104, 160, 160, 96, 76, 96};
            } else {
                names = new String[] {"Date & time", "ID", "Type", "Details", "Amount", "Fee", "Status"};
                kinds = new int[] {SMALL, BOLD, TYPE, TEXT, MONEY, MONEY, STATUS};
                widths = new int[] {140, 92, 104, 250, 110, 76, 96};
            }
            model = new TxModel(view, names, service);
            table = makeTable(model, kinds, widths);
            table.setName("table.transactions");
            box = holder(table, cards, emptyText);
            add(box, BorderLayout.CENTER);
            cards.show(box, "empty");
        }

        /**
         * Shows these transactions.
         * @param rows the transactions, in the order to show them
         * @param viewerId the account looking at them (decides "in" or "out")
         * @param extra one extra word per row (the refund state), or null
         */
        public void setRows(Transaction[] rows, String viewerId, String[] extra) {
            model.set(rows, viewerId, extra);
            cards.show(box, rows.length == 0 ? "empty" : "rows");
            revalidate();
            repaint();
        }

        /** @return the selected transaction, or null */
        public Transaction selected() {
            int r = table.getSelectedRow();
            return r < 0 ? null : model.rows[r];
        }

        /** @return the extra word of the selected row (the refund state), or null */
        public String selectedExtra() {
            int r = table.getSelectedRow();
            return r < 0 || model.extra == null ? null : model.extra[r];
        }

        /** Runs the action when the selected row changes. */
        public void onSelect(Runnable action) {
            table.getSelectionModel().addListSelectionListener(e -> {
                if (!e.getValueIsAdjusting()) {
                    action.run();
                }
            });
        }

        /** Selects the row with this transaction ID, if it is shown. */
        public void selectById(String transactionId) {
            for (int i = 0; i < model.rows.length; i++) {
                if (model.rows[i].getTransactionId().equalsIgnoreCase(transactionId)) {
                    table.setRowSelectionInterval(i, i);
                    table.scrollRectToVisible(table.getCellRect(i, 0, true));
                    return;
                }
            }
            table.clearSelection();
        }

        @Override
        public Dimension getPreferredSize() {
            return model.getRowCount() == 0 ? super.getPreferredSize() : tableSize(this, table);
        }
    }

    /** The data behind a transaction table: the rows and the text of every cell, worked out once. */
    private static final class TxModel extends AbstractTableModel implements Colours {
        private static final long serialVersionUID = 1L;
        private final int view;
        private final String[] names;
        private final transient WalletService service;
        private transient Transaction[] rows = new Transaction[0];
        private String[] extra;
        private String[][] cells = new String[0][];
        private Color[] amountColours = new Color[0];

        TxModel(int view, String[] names, WalletService service) {
            this.view = view;
            this.names = names;
            this.service = service;
        }

        void set(Transaction[] newRows, String viewer, String[] newExtra) {
            rows = newRows;
            extra = newExtra;
            cells = new String[rows.length][];
            amountColours = new Color[rows.length];
            for (int i = 0; i < rows.length; i++) {
                cells[i] = cellsFor(rows[i], viewer, newExtra == null ? null : newExtra[i], i);
            }
            fireTableDataChanged();
        }

        /** "Name (ID)", or just the ID when the account was deleted. */
        private String who(String id) {
            String name = service.displayName(id);
            return name.equals(id) ? id : name + " (" + id + ")";
        }

        private String[] cellsFor(Transaction t, String viewer, String more, int row) {
            boolean failed = !"SUCCESS".equals(t.getStatus());
            String type = t.getType();
            if (view == MERCHANT_VIEW) {
                amountColours[row] = Theme.TEXT;
                return new String[] {t.getDateTime(), t.getTransactionId(), who(t.getSenderId()),
                    Theme.money(t.getAmount()), Theme.money(t.getFee()), Theme.money(t.getAmount() - t.getFee()),
                    t.getStatus()};
            }
            if (view == REFUNDS_VIEW) {
                amountColours[row] = failed ? Theme.MUTED : Theme.TEXT;
                return new String[] {t.getDateTime(), t.getTransactionId(), who(t.getSenderId()),
                    Theme.money(t.getAmount()), t.getStatus(), more == null ? "" : more};
            }
            if (view == ADMIN_VIEW) {
                amountColours[row] = failed ? Theme.MUTED : Theme.TEXT;
                return new String[] {t.getDateTime(), t.getTransactionId(), type, who(t.getSenderId()),
                    who(t.getReceiverId()), Theme.money(t.getAmount()),
                    t.getFee() > 0 ? Theme.money(t.getFee()) : "-", t.getStatus()};
            }
            // a student's own history
            boolean topUp = "TOPUP".equals(type);
            boolean out = !topUp && viewer.equalsIgnoreCase(t.getSenderId());
            String details;
            if (topUp) {
                details = "Top-up to your wallet";
            } else if ("PAYMENT".equals(type)) {
                details = "Paid " + who(t.getReceiverId());
            } else if ("TRANSFER".equals(type)) {
                details = out ? "Sent to " + who(t.getReceiverId()) : "From " + who(t.getSenderId());
            } else if ("REFUND".equals(type)) {
                details = "Refund from " + who(t.getSenderId());
            } else {
                details = t.getSenderId() + " to " + t.getReceiverId();
            }
            String amount;
            if (failed) {
                amount = Theme.money(t.getAmount());
                amountColours[row] = Theme.MUTED;
            } else if (out) {
                amount = "-" + Theme.money(t.getAmount());
                amountColours[row] = Theme.TEXT;
            } else {
                amount = "+" + Theme.money(t.getAmount());
                amountColours[row] = Theme.GREEN;
            }
            // the student only pays a fee on a transfer; a payment's fee is paid by the merchant
            String fee = out && "TRANSFER".equals(type) && !failed ? Theme.money(t.getFee()) : "-";
            return new String[] {t.getDateTime(), t.getTransactionId(), type, details, amount, fee, t.getStatus()};
        }

        private static final int MERCHANT_VIEW = TxTable.MERCHANT;
        private static final int REFUNDS_VIEW = TxTable.REFUNDS;
        private static final int ADMIN_VIEW = TxTable.ADMIN;

        @Override
        public int getRowCount() {
            return rows.length;
        }

        @Override
        public int getColumnCount() {
            return names.length;
        }

        @Override
        public String getColumnName(int column) {
            return names[column];
        }

        @Override
        public Object getValueAt(int row, int column) {
            return cells[row][column];
        }

        @Override
        public Color colourAt(int row, int column) {
            return amountColours[row];
        }
    }

    // =====================================================================
    // Accounts (admin)
    // =====================================================================

    /** A table of accounts for the admin. */
    public static final class AccountTable extends JPanel {
        private static final long serialVersionUID = 1L;
        private final AccountModel model = new AccountModel();
        private final WideTable table;
        private final CardLayout cards = new CardLayout();
        private final JPanel box;

        public AccountTable(String emptyText) {
            super(new BorderLayout());
            setOpaque(false);
            int[] kinds = {BOLD, TEXT, ROLE, MONEY, ACCOUNT_STATUS, SMALL};
            int[] widths = {104, 210, 110, 120, 110, 190};
            table = makeTable(model, kinds, widths);
            table.setName("table.accounts");
            box = holder(table, cards, emptyText);
            add(box, BorderLayout.CENTER);
            cards.show(box, "empty");
        }

        public void setRows(Account[] rows) {
            model.set(rows);
            cards.show(box, rows.length == 0 ? "empty" : "rows");
            revalidate();
            repaint();
        }

        /** @return the selected account, or null */
        public Account selected() {
            int r = table.getSelectedRow();
            return r < 0 ? null : model.rows[r];
        }

        /** Selects the row of this account ID, if it is shown. */
        public void select(String accountId) {
            for (int i = 0; i < model.rows.length; i++) {
                if (model.rows[i].getAccountId().equalsIgnoreCase(accountId)) {
                    table.setRowSelectionInterval(i, i);
                    return;
                }
            }
            table.clearSelection();
        }

        public void onSelect(Runnable action) {
            table.getSelectionModel().addListSelectionListener(e -> {
                if (!e.getValueIsAdjusting()) {
                    action.run();
                }
            });
        }

        @Override
        public Dimension getPreferredSize() {
            return model.getRowCount() == 0 ? super.getPreferredSize() : tableSize(this, table);
        }
    }

    /** The data behind the accounts table. */
    private static final class AccountModel extends AbstractTableModel implements Colours {
        private static final long serialVersionUID = 1L;
        private final String[] names = {"ID", "Name", "Type", "Balance", "Status", "Daily limit / business"};
        private transient Account[] rows = new Account[0];

        void set(Account[] newRows) {
            rows = newRows;
            fireTableDataChanged();
        }

        @Override
        public int getRowCount() {
            return rows.length;
        }

        @Override
        public int getColumnCount() {
            return names.length;
        }

        @Override
        public String getColumnName(int column) {
            return names[column];
        }

        @Override
        public Object getValueAt(int row, int column) {
            Account a = rows[row];
            switch (column) {
                case 0:
                    return a.getAccountId();
                case 1:
                    return a.getName();
                case 2:
                    return a.getAccountType();
                case 3:
                    return Theme.money(a.getBalance());
                case 4:
                    return a.isFrozen() ? "FROZEN" : "ACTIVE";
                default:
                    if (a instanceof StudentAccount) {
                        return "Limit " + Theme.money(((StudentAccount) a).getDailyLimit()) + " a day";
                    }
                    if (a instanceof MerchantAccount) {
                        return ((MerchantAccount) a).getBusinessName();
                    }
                    return "";
            }
        }

        @Override
        public Color colourAt(int row, int column) {
            return Theme.TEXT;
        }
    }

    // =====================================================================
    // Drawing the cells
    // =====================================================================

    /** Draws every cell: plain text, small grey text, money, or a coloured badge. */
    private static final class Cell implements TableCellRenderer {
        private final int[] kinds;
        private final JLabel text = new JLabel();
        private final JPanel badgeBox = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 11));
        private final Widgets.Badge badge = new Widgets.Badge("", Theme.TEXT, Theme.SOFT, null);

        Cell(int[] kinds) {
            this.kinds = kinds;
            text.putClientProperty("html.disable", Boolean.TRUE);
            text.setOpaque(true);
            text.setBorder(new EmptyBorder(0, 14, 0, 14));
            badgeBox.add(badge);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                       boolean focused, int row, int column) {
            int kind = kinds[table.convertColumnIndexToModel(column)];
            Color bg = selected ? Theme.INDIGO_50 : row % 2 == 0 ? Color.WHITE : STRIPE;
            String s = value == null ? "" : value.toString();
            switch (kind) {
                case TYPE:
                    badge.set(Theme.typeName(s), Theme.typeColour(s), Theme.typeBackground(s), null);
                    return badgeIn(bg);
                case STATUS:
                    badge.setStatus(s);
                    return badgeIn(bg);
                case ACCOUNT_STATUS:
                    badge.setFrozen("FROZEN".equals(s));
                    return badgeIn(bg);
                case ROLE:
                    if ("MERCHANT".equals(s)) {
                        badge.set("Merchant", Theme.AMBER, Theme.AMBER_BG, "store");
                    } else {
                        badge.set("Student", Theme.INDIGO_700, Theme.INDIGO_50, "user");
                    }
                    return badgeIn(bg);
                case REFUND:
                    if ("REFUNDABLE".equals(s)) {
                        badge.set("Can refund", Theme.INDIGO_700, Theme.INDIGO_100, "refund");
                    } else if ("REFUNDED".equals(s)) {
                        badge.set("Refunded", Theme.GREEN, Theme.GREEN_BG, "check");
                    } else if ("NO ACCOUNT".equals(s)) {
                        badge.set("Student deleted", Theme.TEXT_2, Theme.SOFT, null);
                    } else {
                        badge.set("Not possible", Theme.RED, Theme.RED_BG, null);
                    }
                    return badgeIn(bg);
                default:
                    break;
            }
            text.setText(s);
            text.setToolTipText(s.length() > 22 ? s : null);
            text.setBackground(bg);
            text.setHorizontalAlignment(kind == MONEY || kind == MONEY_GREEN ? SwingConstants.RIGHT : SwingConstants.LEFT);
            if (kind == SMALL) {
                text.setFont(Theme.font(Font.PLAIN, 12));
                text.setForeground(Theme.TEXT_2);
            } else if (kind == BOLD) {
                text.setFont(Theme.font(Font.BOLD, 13));
                text.setForeground(Theme.TEXT);
            } else if (kind == MONEY) {
                text.setFont(Theme.font(Font.BOLD, 13));
                Color c = table.getModel() instanceof Colours
                        ? ((Colours) table.getModel()).colourAt(row, column) : Theme.TEXT;
                text.setForeground(c == null ? Theme.TEXT : c);
            } else if (kind == MONEY_GREEN) {
                text.setFont(Theme.font(Font.BOLD, 13));
                text.setForeground(Theme.GREEN);
            } else {
                text.setFont(Theme.font(Font.PLAIN, 13));
                text.setForeground(Theme.TEXT);
            }
            return text;
        }

        private Component badgeIn(Color bg) {
            badgeBox.setBackground(bg);
            return badgeBox;
        }
    }

    /** Draws the column titles: small grey capitals on a light strip. */
    private static final class Header implements TableCellRenderer {
        private final JLabel label = new JLabel();
        private final int kind;

        Header(int kind) {
            this.kind = kind;
            label.putClientProperty("html.disable", Boolean.TRUE);
            label.setOpaque(true);
            label.setBackground(Theme.SOFT);
            label.setForeground(Theme.TEXT_2);
            label.setFont(Theme.font(Font.BOLD, 11));
            label.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER), new EmptyBorder(0, 14, 0, 14)));
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                       boolean focused, int row, int column) {
            label.setText(value == null ? "" : value.toString().toUpperCase());
            label.setHorizontalAlignment(kind == MONEY || kind == MONEY_GREEN ? SwingConstants.RIGHT : SwingConstants.LEFT);
            return label;
        }
    }
}
