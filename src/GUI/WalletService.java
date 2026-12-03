import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * The "brain" behind the GUI. Every button in the windows calls one method here.
 * It follows exactly the same rules and messages as the console menus
 * (StudentMenu, MerchantMenu, AdminMenu and Main), uses the team's classes for
 * the real work, and saves the data files after every change.
 * It has no Swing code, so it can be tested on its own.
 *
 * Owner: Rinn (Interface and Quality Developer), Group 6.
 */
public final class WalletService {

    // ---- limits: the same numbers as the console menus ----
    /** Smallest top-up (StudentMenu). */
    public static final double MIN_TOP_UP = 1.00;
    /** Largest top-up (StudentMenu.MAX_TOP_UP). */
    public static final double MAX_TOP_UP = 5000.00;
    /** Smallest payment or transfer. */
    public static final double MIN_AMOUNT = 0.01;
    /** Largest payment or transfer (StudentMenu.MAX_AMOUNT). */
    public static final double MAX_AMOUNT = 5000.00;
    /** Largest opening balance an admin can give (AdminMenu). */
    public static final double MAX_OPENING_BALANCE = 5000.00;
    /** Daily limit range an admin can choose (AdminMenu). */
    public static final double MIN_DAILY_LIMIT = 10.00;
    public static final double MAX_DAILY_LIMIT = 5000.00;
    /** Wrong PINs allowed before going back to the start (Main). */
    public static final int MAX_PIN_TRIES = 3;

    /** Demo admin login, the same as the console version (Main). */
    private static final String ADMIN_ID = "admin";
    private static final String ADMIN_PASSWORD = "admin123";

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("h:mm a", Locale.US);

    /** Message when the transaction array is full (same words as the console). */
    private static final String LIST_FULL = " Warning: the transaction list is full, so this record was not kept.";

    private final AccountManager am = new AccountManager();
    private final TransactionManager tm = new TransactionManager();
    private final FileManager fm = new FileManager();
    private final ReportGenerator reports = new ReportGenerator();
    private final SpendingAdvisor advisor;
    private final Admin admin = new Admin(ADMIN_ID, ADMIN_PASSWORD);

    private boolean lastSaveOk = true;
    private String lastSaveTime = "";

    /** Loads the saved data (data/accounts.txt and data/transactions.txt) and gets the AI ready. */
    public WalletService() {
        fm.loadAll(am, tm);
        advisor = new SpendingAdvisor(new AIHelper());
    }

    // =====================================================================
    // The answer of one action
    // =====================================================================

    /** What happened after an action: success or not, the message to show, and more details. */
    public static final class Result {
        /** True when the action worked. */
        public final boolean ok;
        /** The message for the user (the same words the console prints). */
        public final String message;
        /** Which input box was wrong (for example "pin"), or null. */
        public final String field;
        /** The transaction that was recorded (SUCCESS or FAILED), or null. */
        public final Transaction record;
        /** The account that was created, or null. */
        public final Account account;

        private Result(boolean ok, String message, String field, Transaction record, Account account) {
            this.ok = ok;
            this.message = message;
            this.field = field;
            this.record = record;
            this.account = account;
        }

        static Result success(String message, Transaction record, Account account) {
            return new Result(true, message, null, record, account);
        }

        static Result failure(String message, String field, Transaction record) {
            return new Result(false, message, field, record, null);
        }
    }

    // =====================================================================
    // Checking typed text (the same rules as InputValidator)
    // =====================================================================

    /** True when the text has exactly length digits (0 to 9). */
    public static boolean isDigits(String text, int length) {
        if (text == null || text.length() != length) {
            return false;
        }
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c < '0' || c > '9') {
                return false;
            }
        }
        return true;
    }

    /**
     * Reads an amount of money like InputValidator.readDouble does.
     * @return the amount, or null if it is not a number from min to max with at most 2 decimals
     */
    public static Double parseAmount(String text, double min, double max) {
        if (text == null) {
            return null;
        }
        try {
            double value = Double.parseDouble(text.trim());
            boolean twoDecimals = Math.round(value * 100) / 100.0 == value;
            if (value >= min && value <= max && twoDecimals) {
                return value + 0.0;   // + 0.0 turns -0 into 0
            }
        } catch (NumberFormatException e) {
            // not a number: return null below
        }
        return null;
    }

    /** The console's message for a wrong amount. */
    public static String amountRule(double min, double max) {
        return String.format(Locale.US, "Please enter an amount from %.2f to %.2f, with at most 2 decimals.", min, max);
    }

    /** The console's message for a wrong matric number. */
    public static String matricRule() {
        return "A matric number has exactly " + InputValidator.MATRIC_LENGTH + " digits, for example 25000001.";
    }

    /** The console's message for a wrong PIN. */
    public static String pinRule() {
        return "A PIN has exactly " + InputValidator.PIN_LENGTH + " digits.";
    }

    /** Checks a name like InputValidator.readNonEmpty: not empty and no '|' (the file separator). */
    private static String textProblem(String text) {
        if (text == null || text.trim().isEmpty()) {
            return "This cannot be empty.";
        }
        if (text.indexOf('|') >= 0) {
            return "Please do not use the | character.";
        }
        return null;
    }

    private static String clean(String text) {
        return text == null ? "" : text.trim();
    }

    // =====================================================================
    // Logging in and registering (Main)
    // =====================================================================

    /** Finds an account by ID, ignoring spaces and small or capital letters, or returns null. */
    public Account findAccount(String id) {
        if (id == null) {
            return null;
        }
        return am.findById(id.trim().toUpperCase());
    }

    /** Checks the admin ID and password (spaces at both ends are ignored, like the console). */
    public boolean checkAdmin(String id, String password) {
        return id != null && password != null
                && id.trim().equals(admin.getAdminId()) && admin.checkPassword(password.trim());
    }

    /**
     * Creates a student or merchant account with a zero balance, like Main.register.
     * Students use their matric number as the ID; merchants get the next M number.
     */
    public Result register(boolean student, String matricText, String nameText, String pin, String pinAgain,
                           String businessText) {
        if (am.isFull()) {
            return Result.failure("Sorry, no new accounts can be added (the account list is full).", null, null);
        }
        String matric = null;
        if (student) {
            matric = clean(matricText);
            if (!isDigits(matric, InputValidator.MATRIC_LENGTH)) {
                return Result.failure(matricRule(), "matric", null);
            }
            if (am.idExists(matric)) {
                return Result.failure("An account with matric number " + matric + " already exists. Please log in.",
                        "matric", null);
            }
        }
        String name = clean(nameText);
        String problem = textProblem(name);
        if (problem != null) {
            return Result.failure(problem, "name", null);
        }
        Result pinCheck = checkNewPin(pin, pinAgain);
        if (pinCheck != null) {
            return pinCheck;
        }
        String business = null;
        if (!student) {
            business = clean(businessText);
            problem = textProblem(business);
            if (problem != null) {
                return Result.failure(problem, "business", null);
            }
        }
        Account a;
        if (student) {
            a = new StudentAccount(matric, name, pin, 0.0, false, StudentAccount.DEFAULT_DAILY_LIMIT);
        } else {
            a = new MerchantAccount(am.generateNewId("M"), name, pin, 0.0, false, business);
        }
        if (am.addAccount(a)) {
            save();
            return Result.success("Account created. Your account ID is " + a.getAccountId() + ". Use it to log in.",
                    null, a);
        }
        return Result.failure("Sorry, the account could not be created.", null, null);
    }

    /** Checks a new PIN typed twice (InputValidator.readNewPin). Returns null when it is fine. */
    private static Result checkNewPin(String pin, String pinAgain) {
        if (!isDigits(pin, InputValidator.PIN_LENGTH)) {
            return Result.failure(pinRule(), "pin", null);
        }
        if (!isDigits(pinAgain, InputValidator.PIN_LENGTH)) {
            return Result.failure(pinRule(), "pin2", null);
        }
        if (!pin.equals(pinAgain)) {
            return Result.failure("The two PINs are different. Try again.", "pin2", null);
        }
        return null;
    }

    // =====================================================================
    // Student actions (StudentMenu)
    // =====================================================================

    /** Adds money to a student's balance and records a TOPUP. */
    public Result topUp(StudentAccount user, double amount) {
        try {
            user.topUp(amount);
        } catch (IllegalArgumentException e) {
            return Result.failure("Top-up failed: " + e.getMessage(), "amount", null);
        }
        Transaction t = record(user.getAccountId(), "TOPUP", user.getAccountId(), amount, 0.0, "SUCCESS");
        save();
        return Result.success(String.format(Locale.US, "Top-up done. New balance: RM %.2f", user.getBalance())
                + (t == null ? LIST_FULL : ""), t, null);
    }

    /**
     * Pays a merchant. On success the record's fee is the merchant's 1.5% receiving fee
     * (the student pays only the amount). A failed payment is recorded as FAILED with no fee.
     */
    public Result pay(StudentAccount user, MerchantAccount shop, double amount) {
        try {
            user.pay(shop, amount);
        } catch (InsufficientFundsException | DailyLimitExceededException | AccountFrozenException e) {
            Transaction t = record(user.getAccountId(), "PAYMENT", shop.getAccountId(), amount, 0.0, "FAILED");
            save();
            return Result.failure("Payment failed. " + e.getMessage() + (t == null ? LIST_FULL : ""), null, t);
        } catch (IllegalArgumentException e) {
            return Result.failure("Payment failed. " + e.getMessage(), null, null);
        }
        Transaction t = record(user.getAccountId(), "PAYMENT", shop.getAccountId(), amount,
                shop.calculateFee(amount), "SUCCESS");
        save();
        return Result.success(String.format(Locale.US, "Payment done. New balance: RM %.2f", user.getBalance())
                + (t == null ? LIST_FULL : ""), t, null);
    }

    /** Sends money to another student; the sender also pays the RM 0.50 fee. A failed transfer is recorded as FAILED. */
    public Result transfer(StudentAccount user, StudentAccount receiver, double amount) {
        double fee = StudentAccount.TRANSFER_FEE;
        try {
            user.transfer(receiver, amount);
        } catch (InsufficientFundsException | DailyLimitExceededException | AccountFrozenException e) {
            Transaction t = record(user.getAccountId(), "TRANSFER", receiver.getAccountId(), amount, 0.0, "FAILED");
            save();
            return Result.failure("Transfer failed. " + e.getMessage() + (t == null ? LIST_FULL : ""), null, t);
        } catch (IllegalArgumentException e) {
            return Result.failure("Transfer failed. " + e.getMessage(), null, null);
        }
        Transaction t = record(user.getAccountId(), "TRANSFER", receiver.getAccountId(), amount, fee, "SUCCESS");
        save();
        return Result.success(String.format(Locale.US, "Transfer done. New balance: RM %.2f", user.getBalance())
                + (t == null ? LIST_FULL : ""), t, null);
    }

    /**
     * Checks the receiver of a transfer like StudentMenu.doTransfer.
     * @return the problem to show, or null when the matric number belongs to another student
     */
    public String transferProblem(StudentAccount user, String matricText) {
        String id = clean(matricText);
        if (!isDigits(id, InputValidator.MATRIC_LENGTH)) {
            return matricRule();
        }
        if (id.equals(user.getAccountId())) {
            return "You cannot transfer to yourself.";
        }
        if (!(am.findById(id) instanceof StudentAccount)) {
            return "No student with matric number " + id + ".";
        }
        return null;
    }

    /** Finds a student by matric number, or returns null. */
    public StudentAccount findStudent(String matricText) {
        Account a = am.findById(clean(matricText));
        return a instanceof StudentAccount ? (StudentAccount) a : null;
    }

    /** Asks the AI to explain the student's spending (it can take a few seconds; call it off the screen thread). */
    public String explainSpending(StudentAccount user, Transaction[] history) throws AIServiceException {
        return advisor.explainSpending(user, history);
    }

    /** Saves the statement to reports/statement_ID.txt. @return the file path, or null if it failed */
    public String exportStatement(Account a) {
        return reports.generateStatement(a, tm);
    }

    // =====================================================================
    // Merchant actions (MerchantMenu)
    // =====================================================================

    /** True when t is a payment that a student made to this merchant (any status). */
    public static boolean isPaymentTo(MerchantAccount m, Transaction t) {
        return t != null && t.getType().equals("PAYMENT") && m.getAccountId().equalsIgnoreCase(t.getReceiverId());
    }

    private static boolean isSuccess(Transaction t) {
        return "SUCCESS".equals(t.getStatus());
    }

    /**
     * Stops the same money from being refunded twice, exactly like MerchantMenu:
     * it counts the successful payments and refunds of the same amount between
     * this merchant and this student.
     */
    public boolean alreadyRefunded(MerchantAccount m, Transaction payment) {
        String me = m.getAccountId();
        String student = payment.getSenderId();
        int payments = 0;
        int refunds = 0;
        for (int i = 0; i < tm.getCount(); i++) {
            Transaction t = tm.getAt(i);
            if (!isSuccess(t) || Math.abs(t.getAmount() - payment.getAmount()) >= 0.005) {
                continue;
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
    public Transaction findTransaction(String id) {
        String target = clean(id);
        for (int i = 0; i < tm.getCount(); i++) {
            Transaction t = tm.getAt(i);
            if (t.getTransactionId().equalsIgnoreCase(target)) {
                return t;
            }
        }
        return null;
    }

    /**
     * Checks a refund like MerchantMenu.doRefund.
     * @return the problem to show, or null when the payment can be refunded
     */
    public String refundProblem(MerchantAccount m, String transactionId) {
        String id = clean(transactionId).toUpperCase();
        Transaction t = findTransaction(id);
        if (t == null || !isPaymentTo(m, t)) {
            return "No payment to you with ID " + id + ".";
        }
        if (!isSuccess(t)) {
            return "This payment cannot be refunded (status: " + t.getStatus() + ").";
        }
        if (alreadyRefunded(m, t)) {
            return "This payment has already been refunded.";
        }
        if (am.findById(t.getSenderId()) == null) {
            return "The student account " + t.getSenderId() + " no longer exists.";
        }
        return null;
    }

    /** Gives back the money of one payment. A failed refund is recorded as FAILED. */
    public Result refund(MerchantAccount m, String transactionId) {
        String problem = refundProblem(m, transactionId);
        if (problem != null) {
            return Result.failure(problem, null, null);
        }
        Transaction payment = findTransaction(transactionId);
        Account student = am.findById(payment.getSenderId());
        double amount = payment.getAmount();
        try {
            m.pay(student, amount);
        } catch (InsufficientFundsException | DailyLimitExceededException | AccountFrozenException e) {
            Transaction t = record(m.getAccountId(), "REFUND", student.getAccountId(), amount, 0.0, "FAILED");
            save();
            return Result.failure("Refund failed. " + e.getMessage() + (t == null ? LIST_FULL : ""), null, t);
        } catch (IllegalArgumentException e) {
            return Result.failure("Refund failed. " + e.getMessage(), null, null);
        }
        Transaction t = record(m.getAccountId(), "REFUND", student.getAccountId(), amount, 0.0, "SUCCESS");
        save();
        return Result.success(String.format(Locale.US, "Refund done. New balance: RM %.2f", m.getBalance())
                + (t == null ? LIST_FULL : ""), t, null);
    }

    /**
     * The refund state of each payment, for the refunds table:
     * "REFUNDABLE", "REFUNDED", "FAILED" (the payment itself failed) or "NO ACCOUNT" (student deleted).
     * A refund record does not say which payment it was for, so each successful refund is matched
     * to the newest earlier payment of the same student and amount that is not matched yet.
     * A payment is never shown as refundable when the console's counting rule (alreadyRefunded) says no.
     * @param payments payments to this merchant, oldest first
     */
    public String[] refundStates(MerchantAccount m, Transaction[] payments) {
        int n = payments.length;
        int[] position = new int[n];            // where each payment is in the full list (time order)
        for (int i = 0; i < n; i++) {
            position[i] = -1;
            for (int k = 0; k < tm.getCount(); k++) {
                if (tm.getAt(k) == payments[i]) {
                    position[i] = k;
                }
            }
        }
        boolean[] refunded = new boolean[n];
        for (int k = 0; k < tm.getCount(); k++) {
            Transaction t = tm.getAt(k);
            if (!isSuccess(t) || !t.getType().equals("REFUND") || !m.getAccountId().equalsIgnoreCase(t.getSenderId())) {
                continue;
            }
            int best = -1;
            for (int i = 0; i < n; i++) {
                Transaction p = payments[i];
                if (!refunded[i] && isSuccess(p) && position[i] < k
                        && p.getSenderId().equalsIgnoreCase(t.getReceiverId())
                        && Math.abs(p.getAmount() - t.getAmount()) < 0.005) {
                    best = i;   // payments are oldest first, so this ends on the newest match
                }
            }
            if (best >= 0) {
                refunded[best] = true;
            }
        }
        String[] states = new String[n];
        for (int i = 0; i < n; i++) {
            Transaction p = payments[i];
            if (!isSuccess(p)) {
                states[i] = p.getStatus();
            } else if (refunded[i] || alreadyRefunded(m, p)) {
                states[i] = "REFUNDED";
            } else if (am.findById(p.getSenderId()) == null) {
                states[i] = "NO ACCOUNT";
            } else {
                states[i] = "REFUNDABLE";
            }
        }
        return states;
    }

    /** All payments to this merchant (any status), oldest first. */
    public Transaction[] paymentsTo(MerchantAccount m) {
        Transaction[] mine = tm.findByAccount(m.getAccountId());
        int count = 0;
        for (int i = 0; i < mine.length; i++) {
            if (isPaymentTo(m, mine[i])) {
                count++;
            }
        }
        Transaction[] result = new Transaction[count];
        int next = 0;
        for (int i = 0; i < mine.length; i++) {
            if (isPaymentTo(m, mine[i])) {
                result[next] = mine[i];
                next++;
            }
        }
        return result;
    }

    /**
     * The sales summary, worked out exactly like MerchantMenu.viewSalesSummary.
     * @return {payments received, total sales, total fees, refunds paid, net income}
     */
    public double[] salesSummary(MerchantAccount m) {
        Transaction[] list = tm.findByAccount(m.getAccountId());
        int count = 0;
        double sales = 0;
        double fees = 0;
        double refunds = 0;
        for (int i = 0; i < list.length; i++) {
            Transaction t = list[i];
            if (!isSuccess(t)) {
                continue;
            }
            if (isPaymentTo(m, t)) {
                count++;
                sales += t.getAmount();
                fees += t.getFee();
            } else if (t.getType().equals("REFUND") && t.getSenderId().equals(m.getAccountId())) {
                refunds += t.getAmount();
            }
        }
        return new double[] {count, sales, fees, refunds, sales - fees - refunds};
    }

    // =====================================================================
    // Admin actions (AdminMenu)
    // =====================================================================

    /**
     * Creates a student or merchant with an opening balance, like AdminMenu.createAccount.
     * Students also get a daily limit; merchants get a business name.
     */
    public Result createAccount(boolean student, String matricText, String nameText, String pin, String pinAgain,
                                String balanceText, String limitText, String businessText) {
        if (am.isFull()) {
            return Result.failure("No new accounts can be added (the account list is full).", null, null);
        }
        String matric = null;
        if (student) {
            matric = clean(matricText);
            if (!isDigits(matric, InputValidator.MATRIC_LENGTH)) {
                return Result.failure(matricRule(), "matric", null);
            }
            if (am.idExists(matric)) {
                return Result.failure("An account with matric number " + matric + " already exists.", "matric", null);
            }
        }
        String name = clean(nameText);
        String problem = textProblem(name);
        if (problem != null) {
            return Result.failure(problem, "name", null);
        }
        Result pinCheck = checkNewPin(pin, pinAgain);
        if (pinCheck != null) {
            return pinCheck;
        }
        Double balance = parseAmount(balanceText, 0.00, MAX_OPENING_BALANCE);
        if (balance == null) {
            return Result.failure(amountRule(0.00, MAX_OPENING_BALANCE), "balance", null);
        }
        Account a;
        if (student) {
            Double limit = parseAmount(limitText, MIN_DAILY_LIMIT, MAX_DAILY_LIMIT);
            if (limit == null) {
                return Result.failure(amountRule(MIN_DAILY_LIMIT, MAX_DAILY_LIMIT), "limit", null);
            }
            a = new StudentAccount(matric, name, pin, balance, false, limit);
        } else {
            String business = clean(businessText);
            problem = textProblem(business);
            if (problem != null) {
                return Result.failure(problem, "business", null);
            }
            a = new MerchantAccount(am.generateNewId("M"), name, pin, balance, false, business);
        }
        if (am.addAccount(a)) {
            save();
            return Result.success("Created: " + a, null, a);
        }
        return Result.failure("The account could not be created.", null, null);
    }

    /** Freezes (freeze = true) or unfreezes (freeze = false) an account, like AdminMenu. */
    public Result setFrozen(String accountId, boolean freeze) {
        Account a = findAccount(accountId);
        if (a == null) {
            return Result.failure("No account with ID " + clean(accountId).toUpperCase() + ".", null, null);
        }
        if (freeze) {
            if (a.isFrozen()) {
                return Result.failure(a.getAccountId() + " is already frozen.", null, null);
            }
            a.freeze();
            save();
            return Result.success(a.getAccountId() + " is now frozen.", null, a);
        }
        if (!a.isFrozen()) {
            return Result.failure(a.getAccountId() + " is not frozen.", null, null);
        }
        a.unfreeze();
        save();
        return Result.success(a.getAccountId() + " is active again.", null, a);
    }

    /** Deletes an account for good (the caller asks the admin to confirm first). */
    public Result deleteAccount(String accountId) {
        Account a = findAccount(accountId);
        if (a == null) {
            return Result.failure("No account with ID " + clean(accountId).toUpperCase() + ".", null, null);
        }
        if (am.deleteAccount(a.getAccountId())) {
            save();
            return Result.success(a.getAccountId() + " was deleted.", null, a);
        }
        return Result.failure("The account could not be deleted.", null, null);
    }

    /** Saves the admin report to reports/admin_report.txt. @return the file path, or null if it failed */
    public String adminReport() {
        return reports.generateAdminReport(am, tm);
    }

    // =====================================================================
    // Numbers and lists for the screens (all with plain arrays and loops)
    // =====================================================================

    /** Every account, in the order they are stored. */
    public Account[] accounts() {
        Account[] list = new Account[am.getCount()];
        for (int i = 0; i < list.length; i++) {
            list[i] = am.getAt(i);
        }
        return list;
    }

    /** Every merchant account. */
    public MerchantAccount[] merchants() {
        int count = 0;
        for (int i = 0; i < am.getCount(); i++) {
            if (am.getAt(i) instanceof MerchantAccount) {
                count++;
            }
        }
        MerchantAccount[] list = new MerchantAccount[count];
        int next = 0;
        for (int i = 0; i < am.getCount(); i++) {
            if (am.getAt(i) instanceof MerchantAccount) {
                list[next] = (MerchantAccount) am.getAt(i);
                next++;
            }
        }
        return list;
    }

    /** The transactions of one account, oldest first (for the AI and statements). */
    public Transaction[] historyOldestFirst(String accountId) {
        return tm.findByAccount(accountId);
    }

    /** The transactions of one account, newest first (for the screens). */
    public Transaction[] historyNewestFirst(String accountId) {
        return reverse(tm.findByAccount(accountId));
    }

    /** The newest transactions of the whole system (at most max of them). */
    public Transaction[] latest(int max) {
        int n = Math.min(max, tm.getCount());
        Transaction[] list = new Transaction[n];
        for (int i = 0; i < n; i++) {
            list[i] = tm.getAt(tm.getCount() - 1 - i);
        }
        return list;
    }

    /** A new array with the same items in the opposite order. */
    public static Transaction[] reverse(Transaction[] list) {
        Transaction[] result = new Transaction[list.length];
        for (int i = 0; i < list.length; i++) {
            result[i] = list[list.length - 1 - i];
        }
        return result;
    }

    /** The name to show for an ID: the business name of a merchant, the name of a student, or the ID if deleted. */
    public String displayName(String accountId) {
        Account a = am.findById(accountId);
        if (a == null) {
            return accountId;
        }
        if (a instanceof MerchantAccount) {
            return ((MerchantAccount) a).getBusinessName();
        }
        return a.getName();
    }

    /**
     * Money numbers for one student, from successful transactions only.
     * @return {topped up, paid to merchants, sent to students, transfer fees, received, biggest payment, failed attempts}
     */
    public double[] studentNumbers(String id) {
        double topUps = 0;
        double paid = 0;
        double sent = 0;
        double fees = 0;
        double received = 0;
        double biggest = 0;
        int failed = 0;
        Transaction[] list = tm.findByAccount(id);
        for (int i = 0; i < list.length; i++) {
            Transaction t = list[i];
            boolean out = id.equalsIgnoreCase(t.getSenderId());
            if (!isSuccess(t)) {
                if (out) {
                    failed++;
                }
                continue;
            }
            String type = t.getType();
            if (type.equals("TOPUP")) {
                topUps += t.getAmount();
            } else if (type.equals("PAYMENT") && out) {
                paid += t.getAmount();
                biggest = Math.max(biggest, t.getAmount());
            } else if (type.equals("TRANSFER") && out) {
                sent += t.getAmount();
                fees += t.getFee();
            } else if (id.equalsIgnoreCase(t.getReceiverId())) {
                received += t.getAmount();
            }
        }
        return new double[] {topUps, paid, sent, fees, received, biggest, failed};
    }

    /**
     * The merchant this student paid most often (successful payments).
     * @return {merchant ID, number of payments as text}, or null if there are none
     */
    public String[] favouriteMerchant(String id) {
        Transaction[] list = tm.findByAccount(id);
        String[] ids = new String[list.length];
        int[] counts = new int[list.length];
        int used = 0;
        for (int i = 0; i < list.length; i++) {
            Transaction t = list[i];
            if (!isSuccess(t) || !t.getType().equals("PAYMENT") || !id.equalsIgnoreCase(t.getSenderId())) {
                continue;
            }
            int slot = -1;
            for (int k = 0; k < used; k++) {
                if (ids[k].equalsIgnoreCase(t.getReceiverId())) {
                    slot = k;
                }
            }
            if (slot == -1) {
                slot = used;
                ids[used] = t.getReceiverId();
                used++;
            }
            counts[slot]++;
        }
        int best = -1;
        for (int k = 0; k < used; k++) {
            if (best == -1 || counts[k] > counts[best]) {
                best = k;
            }
        }
        return best == -1 ? null : new String[] {ids[best], String.valueOf(counts[best])};
    }

    /** The students this student sent money to most recently (newest first, no repeats, at most max). */
    public String[] recentReceivers(String id, int max) {
        Transaction[] list = historyNewestFirst(id);
        String[] found = new String[max];
        int used = 0;
        for (int i = 0; i < list.length && used < max; i++) {
            Transaction t = list[i];
            if (!isSuccess(t) || !t.getType().equals("TRANSFER") || !id.equalsIgnoreCase(t.getSenderId())) {
                continue;
            }
            if (!(am.findById(t.getReceiverId()) instanceof StudentAccount)) {
                continue;
            }
            boolean seen = false;
            for (int k = 0; k < used; k++) {
                if (found[k].equalsIgnoreCase(t.getReceiverId())) {
                    seen = true;
                }
            }
            if (!seen) {
                found[used] = t.getReceiverId();
                used++;
            }
        }
        String[] result = new String[used];
        for (int k = 0; k < used; k++) {
            result[k] = found[k];
        }
        return result;
    }

    /**
     * Money out of a student on each of the last days (successful payments, and transfers with their fee).
     * @return one total per day, oldest day first; the matching dates come from lastDays(days)
     */
    public double[] spendingPerDay(String id, int days) {
        String[] dates = lastDays(days);
        double[] totals = new double[days];
        Transaction[] list = tm.findByAccount(id);
        for (int i = 0; i < list.length; i++) {
            Transaction t = list[i];
            if (!isSuccess(t) || !id.equalsIgnoreCase(t.getSenderId())) {
                continue;
            }
            double out;
            if (t.getType().equals("PAYMENT")) {
                out = t.getAmount();
            } else if (t.getType().equals("TRANSFER")) {
                out = t.getAmount() + t.getFee();
            } else {
                continue;
            }
            for (int d = 0; d < days; d++) {
                if (t.getDateTime().startsWith(dates[d])) {
                    totals[d] += out;
                }
            }
        }
        return totals;
    }

    /** Sales of a merchant on each of the last days (successful payments to it). */
    public double[] salesPerDay(MerchantAccount m, int days) {
        String[] dates = lastDays(days);
        double[] totals = new double[days];
        Transaction[] list = paymentsTo(m);
        for (int i = 0; i < list.length; i++) {
            if (!isSuccess(list[i])) {
                continue;
            }
            for (int d = 0; d < days; d++) {
                if (list[i].getDateTime().startsWith(dates[d])) {
                    totals[d] += list[i].getAmount();
                }
            }
        }
        return totals;
    }

    /** The dates of the last days as text (yyyy-MM-dd), oldest first, today last. */
    public static String[] lastDays(int days) {
        String[] dates = new String[days];
        LocalDate today = LocalDate.now();
        for (int d = 0; d < days; d++) {
            dates[d] = today.minusDays(days - 1 - d).toString();
        }
        return dates;
    }

    /**
     * Totals for the admin, worked out like the admin report.
     * @return {accounts, students, merchants, frozen, money in wallets, transactions, failed, fees collected}
     */
    public double[] adminNumbers() {
        int frozen = 0;
        double money = 0;
        for (int i = 0; i < am.getCount(); i++) {
            Account a = am.getAt(i);
            money += a.getBalance();
            if (a.isFrozen()) {
                frozen++;
            }
        }
        int failed = 0;
        double fees = 0;
        for (int i = 0; i < tm.getCount(); i++) {
            Transaction t = tm.getAt(i);
            if (!"SUCCESS".equalsIgnoreCase(t.getStatus())) {
                failed++;
            } else {
                fees += t.getFee();
            }
        }
        return new double[] {am.getCount(), am.countByType("STUDENT"), am.countByType("MERCHANT"), frozen, money,
            tm.getCount(), failed, fees};
    }

    /** How many successful transactions of each type: {TOPUP, PAYMENT, TRANSFER, REFUND}. */
    public double[] typeCounts() {
        String[] types = {"TOPUP", "PAYMENT", "TRANSFER", "REFUND"};
        double[] counts = new double[types.length];
        for (int i = 0; i < tm.getCount(); i++) {
            Transaction t = tm.getAt(i);
            if (!"SUCCESS".equalsIgnoreCase(t.getStatus())) {
                continue;
            }
            for (int k = 0; k < types.length; k++) {
                if (types[k].equalsIgnoreCase(t.getType())) {
                    counts[k]++;
                }
            }
        }
        return counts;
    }

    /** The account that paid out the most (like the admin report), as {ID, amount as text}, or null. */
    public String[] topSpender() {
        String topId = null;
        double top = 0;
        for (int i = 0; i < am.getCount(); i++) {
            double spent = tm.totalSpent(am.getAt(i).getAccountId());
            if (spent > top) {
                top = spent;
                topId = am.getAt(i).getAccountId();
            }
        }
        return topId == null ? null : new String[] {topId, String.format(Locale.US, "RM %,.2f", top)};
    }

    // =====================================================================
    // Saving and files
    // =====================================================================

    /** Records one transaction, like record() in the console menus. @return it, or null if the list is full */
    private Transaction record(String senderId, String type, String to, double amount, double fee, String status) {
        String time = LocalDateTime.now().format(TIME_FORMAT);
        double roundedFee = Math.round(fee * 100) / 100.0;
        Transaction t = new Transaction(tm.generateNewId(), type, senderId, to, amount, roundedFee, time, status);
        if (!tm.addTransaction(t)) {
            return null;
        }
        return t;
    }

    /**
     * Saves all accounts and transactions to the data files and checks that the files were written.
     * @return true if the save worked
     */
    public boolean save() {
        long before = System.currentTimeMillis();
        fm.saveAll(am, tm);
        File accounts = new File("data/accounts.txt");
        File transactions = new File("data/transactions.txt");
        lastSaveOk = accounts.isFile() && transactions.isFile()
                && accounts.lastModified() >= before - 2000 && transactions.lastModified() >= before - 2000;
        lastSaveTime = LocalDateTime.now().format(CLOCK);
        return lastSaveOk;
    }

    public boolean lastSaveOk() {
        return lastSaveOk;
    }

    /** The time of the last save, e.g. 11:52 PM (empty before the first save). */
    public String lastSaveTime() {
        return lastSaveTime;
    }

    /** How many accounts were loaded (0 usually means the program was started from the wrong folder). */
    public int accountCount() {
        return am.getCount();
    }

    /** Reads a text file (a statement or report) so it can be shown on screen. @return the text, or null */
    public static String readText(String path) {
        if (path == null) {
            return null;
        }
        try {
            return new String(Files.readAllBytes(new File(path).toPath()), StandardCharsets.UTF_8);
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }
}
