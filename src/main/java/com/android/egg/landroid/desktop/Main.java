package com.android.egg.landroid.desktop;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import java.awt.GraphicsEnvironment;

/** Application entry point. */
public final class Main {
    private Main() {}

    public static void main(String[] args) {
        final Options options;
        try {
            options = Options.parse(args);
        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            Options.printHelp();
            System.exit(2);
            return;
        }
        if (options.help) {
            Options.printHelp();
            return;
        }
        if (GraphicsEnvironment.isHeadless()) {
            System.err.println("Landroid Java requires a graphical desktop environment (Swing).");
            System.exit(1);
            return;
        }

        SwingUtilities.invokeLater(new Runnable() {
            @Override public void run() {
                options.autoOrientForScreen();
                GamePanel panel = new GamePanel(options);
                JFrame frame = new JFrame(panel.getWindowTitle());
                frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
                frame.setContentPane(panel);
                frame.pack();
                frame.setLocationRelativeTo(null);
                frame.setVisible(true);
                panel.requestFocusInWindow();
                panel.startTimer();
                if (options.fullscreen) panel.toggleFullscreen();
            }
        });
    }
}
