package durak.app;

import durak.gui.MainFrame;

import javax.swing.SwingUtilities;

/** Entry point. The window is created on the Swing event-dispatch thread. */
public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new MainFrame().setVisible(true));
    }
}
