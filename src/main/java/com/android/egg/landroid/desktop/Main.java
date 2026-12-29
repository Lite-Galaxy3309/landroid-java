package com.android.egg.landroid.desktop;

import javax.imageio.ImageIO;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import java.awt.image.BufferedImage;
import java.io.File;

public final class Main {
    public static void main(String[] args) throws Exception {
        final Options o;
        try {
            o = Options.parse(args);
        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            Options.printHelp();
            System.exit(2);
            return;
        }
        if (o.help) {
            Options.printHelp();
            return;
        }

        if (o.selftest) {
            System.setProperty("java.awt.headless", "true");
            GamePanel panel = new GamePanel(o);
            System.out.println(panel.stateLine());
            for (String line : Hud.topLines(panel.universe, panel.getDesignation())) {
                System.out.println("TOP|" + line);
            }
            for (String line : Hud.bottomLines(panel.universe)) {
                System.out.println("BOT|" + line);
            }
            if (o.seed == 20261129L && o.sdk <= 36) {
                boolean ok = "Zombiegingerbread Sigma".equals(panel.universe.star.name)
                        && panel.universe.star.cls.name().equals("A")
                        && (int) panel.universe.star.radius == 3305
                        && panel.universe.planets.size() == 10;
                System.out.println(ok ? "SELFTEST OK (classic 16)" : "SELFTEST FAILED (classic 16)");
                if (!ok) System.exit(1);
            } else if (o.seed == 20261129L && o.sdk >= 37) {
                boolean ok = "Zebraball#4375".equals(panel.universe.star.name)
                        && panel.universe.star.cls.name().equals("G")
                        && (int) panel.universe.star.radius == 4811
                        && panel.universe.planets.size() == 1
                        && "Glossy body".equals(panel.universe.planets.get(0).description)
                        && "Bumpy".equals(panel.universe.planets.get(0).atmosphere)
                        && "Microscopic".equals(panel.universe.planets.get(0).flora)
                        && "Absent".equals(panel.universe.planets.get(0).fauna);
                System.out.println(ok ? "SELFTEST OK" : "SELFTEST FAILED");
                if (!ok) System.exit(1);
            }
            return;
        }

        if (o.screenshot != null) {
            System.setProperty("java.awt.headless", "true");
            final GamePanel panel = new GamePanel(o);
            panel.simulateFrames(Math.max(0, o.frames));
            BufferedImage image = panel.renderImage();
            File out = new File(o.screenshot);
            File parent = out.getAbsoluteFile().getParentFile();
            if (parent != null) parent.mkdirs();
            ImageIO.write(image, "png", out);
            System.out.println("screenshot: " + out.getAbsolutePath());
            System.out.println(panel.stateLine());
            if (o.dump) {
                for (String line : Hud.topLines(panel.universe, panel.getDesignation())) {
                    System.out.println("TOP|" + line);
                }
                for (String line : Hud.bottomLines(panel.universe)) {
                    System.out.println("BOT|" + line);
                }
            }
            return;
        }

        SwingUtilities.invokeLater(new Runnable() {
            @Override public void run() {
                o.autoOrientForScreen();
                GamePanel panel = new GamePanel(o);
                JFrame frame = new JFrame(panel.getWindowTitle());
                frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
                frame.setContentPane(panel);
                frame.pack();
                frame.setLocationRelativeTo(null);
                frame.setVisible(true);
                panel.requestFocusInWindow();
                panel.startTimer();
                if (o.fullscreen) panel.toggleFullscreen();
                System.out.println("Landroid: " + panel.logicalW + "x" + panel.logicalH
                        + " (" + (panel.logicalW > panel.logicalH ? "landscape" : "portrait") + ")");

                if (o.dump) {
                    System.out.println(panel.stateLine());
                    for (String line : Hud.topLines(panel.universe, panel.getDesignation())) {
                        System.out.println("TOP|" + line);
                    }
                    for (String line : Hud.bottomLines(panel.universe)) {
                        System.out.println("BOT|" + line);
                    }
                }
            }
        });
    }
}
