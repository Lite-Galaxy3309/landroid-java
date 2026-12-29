package com.android.egg.landroid.desktop;

import java.util.Calendar;
import java.util.GregorianCalendar;

/** Command-line options. */
public final class Options {
    public int sdk = 36;
    public long seed;
    public boolean seedSet = false;
    public boolean autopilot = false;
    public int frames = 0;
    public String screenshot = null;
    public int width = 1200;
    public int height = 2400;
    public boolean widthSet = false;
    public boolean heightSet = false;
    public float density = 3.5f;
    public float windowScale = 0.42f;
    public boolean flag = false;
    public float safeLeft = 0f;
    public float safeTop = 0f;
    public float safeRight = 0f;
    public float safeBottom = 0f;
    public boolean help = false;
    public boolean dump = false;
    public boolean selftest = false;
    public boolean followStar = false;
    public float zoom = 1f;
    public boolean landscape = false;
    public boolean orientationExplicit = false;
    public boolean fullscreen = false;
    public float uiScale = 0f; // 0 = auto (physical font capped near 22px)

    public static Options parse(String[] args) {
        Options o = new Options();
        for (int i = 0; i < args.length; i++) {
            String a = args[i];
            if (!a.startsWith("--")) {
                throw new IllegalArgumentException("Unknown argument: " + a);
            }
            String key;
            String value = null;
            int eq = a.indexOf('=');
            if (eq >= 0) {
                key = a.substring(2, eq);
                value = a.substring(eq + 1);
            } else {
                key = a.substring(2);
            }
            if ("help".equals(key)) {
                o.help = true;
                continue;
            }
            if ("autopilot".equals(key) || "auto".equals(key)) {
                o.autopilot = true;
                continue;
            }
            if ("flag".equals(key)) {
                o.flag = true;
                continue;
            }
            if ("classic".equals(key)) {
                // Android 16: old Namer tables, same planetary generator as 15.
                o.sdk = 36;
                continue;
            }
            if ("landscape".equals(key)) {
                o.landscape = true;
                o.orientationExplicit = true;
                continue;
            }
            if ("portrait".equals(key)) {
                o.landscape = false;
                o.orientationExplicit = true;
                continue;
            }
            if ("fullscreen".equals(key)) {
                o.fullscreen = true;
                continue;
            }
            if ("dump".equals(key)) {
                o.dump = true;
                continue;
            }
            if ("selftest".equals(key)) {
                o.selftest = true;
                continue;
            }
            if (value == null) {
                if (i + 1 < args.length && !args[i + 1].startsWith("--")) {
                    value = args[++i];
                } else {
                    throw new IllegalArgumentException("Missing value for --" + key);
                }
            }
            if ("version".equals(key)) {
                int v = Integer.parseInt(value);
                o.sdk = v == 15 ? 35 : (v == 16 ? 36 : (v == 17 ? 37 : v));
            } else if ("sdk".equals(key)) {
                o.sdk = Integer.parseInt(value);
            } else if ("seed".equals(key)) {
                o.seed = Long.parseLong(value);
                o.seedSet = true;
            } else if ("date".equals(key)) {
                o.seed = seedForDate(value);
                o.seedSet = true;
            } else if ("frames".equals(key)) {
                o.frames = Integer.parseInt(value);
            } else if ("screenshot".equals(key)) {
                o.screenshot = value;
            } else if ("width".equals(key)) {
                o.width = Integer.parseInt(value);
                o.widthSet = true;
            } else if ("height".equals(key)) {
                o.height = Integer.parseInt(value);
                o.heightSet = true;
            } else if ("density".equals(key)) {
                o.density = Float.parseFloat(value);
            } else if ("scale".equals(key)) {
                o.windowScale = Float.parseFloat(value);
            } else if ("safe-left".equals(key)) {
                o.safeLeft = Float.parseFloat(value);
            } else if ("safe-top".equals(key)) {
                o.safeTop = Float.parseFloat(value);
            } else if ("safe-right".equals(key)) {
                o.safeRight = Float.parseFloat(value);
            } else if ("safe-bottom".equals(key)) {
                o.safeBottom = Float.parseFloat(value);
            } else if ("follow".equals(key)) {
                o.followStar = "star".equalsIgnoreCase(value);
            } else if ("zoom".equals(key)) {
                o.zoom = Float.parseFloat(value);
            } else if ("ui-scale".equals(key)) {
                o.uiScale = Float.parseFloat(value);
            } else {
                throw new IllegalArgumentException("Unknown option: --" + key);
            }
        }
        if (o.landscape) {
            if (!o.widthSet) o.width = 2400;
            if (!o.heightSet) o.height = 1200;
        } else if (!o.widthSet && !o.heightSet) {
            o.width = 1200;
            o.height = 2400;
        }
        if (!o.seedSet) o.seed = dailySeed();
        return o;
    }

    /**
     * For the interactive player only: when neither --landscape/--portrait nor an explicit
     * size was given, follow the desktop screen aspect. Headless screenshots keep the
     * reference portrait canvas unless --landscape is passed.
     */
    public void autoOrientForScreen() {
        if (orientationExplicit || widthSet || heightSet) return;
        try {
            java.awt.Dimension screen = java.awt.Toolkit.getDefaultToolkit().getScreenSize();
            if (screen.width > screen.height) {
                landscape = true;
                width = 2400;
                height = 1200;
            }
        } catch (Exception ignored) {
            // headless / unusual toolkit: keep the portrait reference canvas
        }
    }

    public static long dailySeed() {
        Calendar c = new GregorianCalendar();
        return c.get(Calendar.YEAR) * 10_000L
                + c.get(Calendar.MONTH) * 100L
                + c.get(Calendar.DAY_OF_MONTH);
    }

    public static long seedForDate(String date) {
        String[] parts = date.split("-");
        if (parts.length != 3) throw new IllegalArgumentException("Date must be YYYY-MM-DD");
        int y = Integer.parseInt(parts[0]);
        int m = Integer.parseInt(parts[1]);
        int d = Integer.parseInt(parts[2]);
        return y * 10_000L + (m - 1) * 100L + d;
    }

    public String versionName() {
        if (sdk == 35) return "15";
        if (sdk == 36) return "16";
        if (sdk >= 37) return "17";
        return String.valueOf(sdk);
    }

    public static void printHelp() {
        System.out.println("Landroid / Android 17 Easter Egg (Java 8+)");
        System.out.println("Usage: java -jar landroid.jar [options]");
        System.out.println("  --version=15|16|17   Android version (default 16 classic)");
        System.out.println("  --classic             Shortcut for --version=16 (default many-planet tables)");
        System.out.println("  --date=YYYY-MM-DD     Daily seed date (default today)");
        System.out.println("  --seed=N              Explicit universe seed");
        System.out.println("  --autopilot           Start with AUTO engaged");
        System.out.println("  --screenshot=FILE.png Render a deterministic screenshot and exit");
        System.out.println("  --frames=N            Simulation frames for --screenshot (60 Hz)");
        System.out.println("  --width=N --height=N  Logical canvas size (default 1200x2400; GUI auto-follows screen)");
        System.out.println("  --landscape           Force 2400x1200 landscape mode");
        System.out.println("  --portrait            Force 1200x2400 portrait mode");
        System.out.println("  --density=F           Android density (default 3.5)");
        System.out.println("  --scale=F             Initial window scale (default 0.42)");
        System.out.println("  --ui-scale=F          HUD scale override (auto by default, ~22px text)");
        System.out.println("  --fullscreen          Start fullscreen (F11 toggles)");
        System.out.println("  --safe-top=F          Extra HUD top inset in logical px");
        System.out.println("  --safe-bottom=F       Extra HUD bottom inset in logical px");
        System.out.println("  --follow=star         Debug: center the camera on the star");
        System.out.println("  --zoom=F              Initial camera zoom (default 1)");
        System.out.println("  --flag                Draw the landing flag (feature flag)");
        System.out.println("  --dump                Print HUD/state text");
        System.out.println("  --selftest            Verify the 2026-12-29 reference universe");
        System.out.println("Controls: drag to steer/thrust, click AUTO, A toggles autopilot, Z toggles dynamic zoom, L rotates, F11 fullscreen.");
    }
}
