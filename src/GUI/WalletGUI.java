import java.awt.Dimension;
import java.awt.GraphicsEnvironment;
import java.awt.Image;
import java.awt.Rectangle;
import java.awt.Taskbar;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;
import javax.swing.WindowConstants;

/**
 * Starts the GUI version of the student e-wallet.
 * It loads the saved data, shows the login screen, opens the right screen for
 * each user, and saves the data after every change and when the window closes.
 * The rules (models, managers, storage, AI) are the same classes the console app uses;
 * only the way the user sees and clicks is different.
 *
 * Run from the project folder (the one with data/ inside):
 *   javac -d out (all .java files in src)
 *   java -cp out WalletGUI
 *
 * Owner: Rinn (Interface and Quality Developer), Group 6.
 */
public final class WalletGUI {

    private final WalletService service;
    private JFrame frame;
    private LoginFrame login;

    private WalletGUI() {
        service = new WalletService();
    }

    /**
     * Starts the app on Swing's event thread.
     * @param args not used
     */
    public static void main(String[] args) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
        SwingUtilities.invokeLater(() -> {
            try {
                // the same plain look on Windows, macOS and Linux; our own widgets draw the rest
                UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            } catch (ReflectiveOperationException | UnsupportedLookAndFeelException e) {
                // keep Java's default look
            }
            Theme.installDefaults();
            new WalletGUI().start();
        });
    }

    /** Builds the main window and shows the login screen. */
    private void start() {
        frame = new JFrame("Student E-Wallet  |  Ctrl+V+Win");
        frame.setName("main");
        frame.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                exit();
            }
        });
        Image icon = Icons.logo(256);
        frame.setIconImage(icon);
        setDockIcon(icon);

        Rectangle screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        int width = Math.min(1280, screen.width - 40);
        int height = Math.min(820, screen.height - 40);
        frame.setMinimumSize(new Dimension(Math.min(980, screen.width), Math.min(640, screen.height)));
        frame.setSize(Math.max(width, frame.getMinimumSize().width), Math.max(height, frame.getMinimumSize().height));

        login = new LoginFrame(this, service);
        frame.setContentPane(login);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
        login.focusFirst();
    }

    /** On macOS this also puts our logo in the Dock (other systems ignore it). */
    private static void setDockIcon(Image icon) {
        try {
            if (Taskbar.isTaskbarSupported() && Taskbar.getTaskbar().isSupported(Taskbar.Feature.ICON_IMAGE)) {
                Taskbar.getTaskbar().setIconImage(icon);
            }
        } catch (UnsupportedOperationException | SecurityException e) {
            // not possible on this computer: keep the default icon
        }
    }

    /** Opens the student or merchant screen after a correct login. */
    void openAccount(Account user) {
        DashboardFrame screen;
        if (user instanceof StudentAccount) {
            screen = new StudentFrame(this, service, (StudentAccount) user);
        } else if (user instanceof MerchantAccount) {
            screen = new MerchantFrame(this, service, (MerchantAccount) user);
        } else {
            return;
        }
        show(screen);
        Dialogs.toast(frame, "Welcome, " + user.getName() + "!", Dialogs.OK);
    }

    /** Opens the admin screen after a correct admin login. */
    void openAdmin() {
        show(new AdminFrame(this, service));
        Dialogs.toast(frame, "Welcome, admin!", Dialogs.OK);
    }

    /** Saves, then goes back to the login screen. */
    void logout() {
        service.save();
        login.reset();
        show(login);
        login.focusFirst();
        Dialogs.toast(frame, "Logged out. Your data is saved.", Dialogs.INFO);
    }

    /** Puts a screen in the window. */
    private void show(JComponent screen) {
        frame.setContentPane(screen);
        frame.revalidate();
        frame.repaint();
    }

    /** Saves everything and closes the program (the window's X button). */
    private void exit() {
        service.save();
        System.out.println("Data saved. Goodbye!");
        frame.dispose();
        System.exit(0);
    }

    /** @return the main window */
    JFrame frame() {
        return frame;
    }
}
