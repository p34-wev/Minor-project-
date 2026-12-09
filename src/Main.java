import javax.swing.SwingUtilities;

/**
 * Main.java
 *
 * Application entry point.
 * All Swing construction happens on the Event Dispatch Thread (EDT)
 * to satisfy Swing's single-thread rule.
 *
 * SRS: FR5 - Simple operation (one window, no startup dialogs)
 */
public class Main {
    public static void main(String[] args) {
        // All Swing work must start on the EDT
        SwingUtilities.invokeLater(() -> {
            MainFrame frame = new MainFrame();
            frame.setVisible(true);
        });
    }
}
