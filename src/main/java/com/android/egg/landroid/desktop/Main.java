package com.android.egg.landroid.desktop;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import java.awt.Dimension;
import java.awt.GraphicsEnvironment;
import java.awt.Insets;
import java.awt.Toolkit;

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
                if (frame.getExtendedState() != JFrame.NORMAL) {
                    frame.setExtendedState(JFrame.NORMAL);
                }
                Dimension pref = panel.getPreferredSize();
                Insets insets = frame.getInsets();
                frame.setSize(pref.width + insets.left + insets.right,
                        pref.height + insets.top + insets.bottom);
                Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
                int maxW = Math.max(320, screen.width - 80);
                int maxH = Math.max(240, screen.height - 120);
                Dimension size = frame.getSize();
                if (size.width > maxW || size.height > maxH) {
                    double fit = Math.min(maxW / (double) size.width,
                            maxH / (double) size.height);
                    frame.setSize((int) Math.round(size.width * fit),
                            (int) Math.round(size.height * fit));
                }
                frame.setLocationRelativeTo(null);
                frame.setVisible(true);
                panel.requestFocusInWindow();
                panel.startTimer();
                if (options.fullscreen) panel.toggleFullscreen();
            }
        });
    }
}
