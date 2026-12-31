package com.android.egg.landroid.desktop;

import com.android.egg.landroid.Autopilot;
import com.android.egg.landroid.Namer;
import com.android.egg.landroid.Planet;
import com.android.egg.landroid.Spacecraft;
import com.android.egg.landroid.Universe;
import com.android.egg.landroid.Vec2;

import javax.swing.JPanel;
import javax.swing.JFrame;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsDevice;
import java.awt.GraphicsEnvironment;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.util.Locale;

/** Swing host for the landroid simulation. */
public final class GamePanel extends JPanel {
    public static final float MIN_CAMERA_ZOOM = 250f / Universe.UNIVERSE_RANGE; // 0.00125
    public static final float MAX_CAMERA_ZOOM = 5f;

    public final Universe universe;
    public final Autopilot autopilot;
    public int logicalW;
    public int logicalH;
    public final float density;
    public final int sdk;
    public final boolean showControls;
    public final boolean flag;
    public final float safeLeft, safeTop, safeRight, safeBottom;
    private final float windowScale;
    private final float userUiScale;
    private final boolean fitWindow;
    private float uiScale = 1f;

    private final Renderer renderer;
    private final Hud hud = new Hud();
    private final String designation;
    private Intro intro;

    public boolean dynamicZoom;
    public float cameraZoom = 1f;
    public float elapsed = 0f;

    private long startNanos = 0L;
    private long lastNanos = 0L;
    private int frameCount = 0;

    private double viewScale = 1.0;
    private double viewOffsetX = 0.0;
    private double viewOffsetY = 0.0;

    // flight stick state, in logical pixels
    private boolean dragging = false;
    private Vec2 stickOrigin = Vec2.ZERO;
    private Vec2 stickTarget = Vec2.ZERO;
    private boolean autoPressed = false;

    private Timer timer;

    public GamePanel(Options o) {
        this.logicalW = o.width;
        this.logicalH = o.height;
        this.windowScale = o.windowScale;
        this.userUiScale = o.uiScale;
        this.fitWindow = !GraphicsEnvironment.isHeadless()
                && !o.widthSet && !o.heightSet;
        this.density = o.density;
        this.sdk = o.sdk;
        this.flag = o.flag;
        this.safeLeft = o.safeLeft;
        this.safeTop = o.safeTop;
        this.safeRight = o.safeRight;
        this.safeBottom = o.safeBottom;

        boolean android17 = sdk >= 37;
        this.showControls = sdk >= 36;
        Namer namer = new Namer(android17);
        this.universe = new Universe(namer, o.seed);
        this.universe.initRandom();

        this.autopilot = new Autopilot(universe.ship, universe);
        universe.ship.autopilot = autopilot;
        universe.add(autopilot);
        autopilot.enabled = o.autopilot;
        this.dynamicZoom = o.autopilot;
        this.designation = dessertCode(sdk) + "-" + (o.seed % 100_000L);
        this.renderer = new Renderer(flag);
        this.intro = o.intro ? new Intro(o) : null;

        setPreferredSize(new Dimension((int) (logicalW * o.windowScale),
                (int) (logicalH * o.windowScale)));
        setBackground(Color.BLACK);
        setFocusable(true);

        MouseAdapter mouse = new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                if (e.getButton() != MouseEvent.BUTTON1 && e.getButton() != MouseEvent.NOBUTTON) {
                    return;
                }
                requestFocusInWindow();
                Vec2 p = toLogical(e);
                if (intro != null) {
                    intro.mousePressed(p.x, p.y);
                    return;
                }
                if (showControls && elapsed >= 1.5f && hud.getAutoRect().contains(p.x, p.y)) {
                    autoPressed = true;
                    toggleAutopilot();
                    return;
                }
                autoPressed = false;
                dragging = true;
                stickOrigin = p;
                stickTarget = p;
                applyStick();
            }

            @Override public void mouseDragged(MouseEvent e) {
                if (intro != null) {
                    Vec2 p = toLogical(e);
                    intro.mouseDragged(p.x, p.y);
                    return;
                }
                if (!dragging) return;
                stickTarget = toLogical(e);
                applyStick();
            }

            @Override public void mouseReleased(MouseEvent e) {
                if (intro != null) {
                    intro.mouseReleased();
                    return;
                }
                if (autoPressed) {
                    autoPressed = false;
                    return;
                }
                dragging = false;
                stickOrigin = Vec2.ZERO;
                stickTarget = Vec2.ZERO;
                universe.ship.thrust = Vec2.ZERO;
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);

        addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) {
                if (intro != null) {
                    if (e.getKeyCode() == KeyEvent.VK_SPACE) intro.keyPressed();
                    else if (e.getKeyCode() == KeyEvent.VK_L) toggleOrientation();
                    else if (e.getKeyCode() == KeyEvent.VK_F11) toggleFullscreen();
                    return;
                }
                if (e.getKeyCode() == KeyEvent.VK_A) toggleAutopilot();
                else if (e.getKeyCode() == KeyEvent.VK_Z) dynamicZoom = !dynamicZoom;
                else if (e.getKeyCode() == KeyEvent.VK_L) toggleOrientation();
                else if (e.getKeyCode() == KeyEvent.VK_F11) toggleFullscreen();
            }

            @Override public void keyReleased(KeyEvent e) {
                if (intro != null && e.getKeyCode() == KeyEvent.VK_SPACE) {
                    intro.keyReleased();
                }
            }
        });
    }

    private Vec2 toLogical(MouseEvent e) {
        return new Vec2((float) ((e.getX() - viewOffsetX) / viewScale),
                (float) ((e.getY() - viewOffsetY) / viewScale));
    }

    public void toggleAutopilot() {
        autopilot.enabled = !autopilot.enabled;
        dynamicZoom = autopilot.enabled;
        if (!autopilot.enabled) universe.ship.thrust = Vec2.ZERO;
    }

    /** Rotate the logical canvas and, when hosted in a window, resize the window to match. */
    public void toggleOrientation() {
        int t = logicalW;
        logicalW = logicalH;
        logicalH = t;
        setPreferredSize(new Dimension((int) (logicalW * windowScale),
                (int) (logicalH * windowScale)));
        revalidate();
        if (getParent() instanceof JFrame) {
            JFrame f = (JFrame) getParent();
            f.setTitle(getWindowTitle());
            f.pack();
            Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
            int maxW = Math.max(320, screen.width - 80);
            int maxH = Math.max(240, screen.height - 120);
            Dimension size = f.getSize();
            if (size.width > maxW || size.height > maxH) {
                double fit = Math.min(maxW / (double) size.width,
                        maxH / (double) size.height);
                f.setSize((int) Math.round(size.width * fit),
                        (int) Math.round(size.height * fit));
            }
            f.setLocationRelativeTo(null);
        }
        repaint();
    }

    /** F11: true fullscreen when the platform allows it, otherwise maximize. */
    public void toggleFullscreen() {
        if (!(getParent() instanceof JFrame)) return;
        JFrame f = (JFrame) getParent();
        try {
            GraphicsDevice gd = f.getGraphicsConfiguration().getDevice();
            if (gd.getFullScreenWindow() == f) {
                gd.setFullScreenWindow(null);
            } else {
                gd.setFullScreenWindow(f);
            }
        } catch (Exception e) {
            // Some window managers do not allow a decorated frame in true fullscreen.
            if (f.getExtendedState() == JFrame.MAXIMIZED_BOTH) {
                f.setExtendedState(JFrame.NORMAL);
            } else {
                f.setExtendedState(JFrame.MAXIMIZED_BOTH);
            }
        }
        f.setVisible(true);
        revalidate();
        repaint();
    }

    public String getWindowTitle() {
        String version = sdk >= 37 ? "17" : (sdk == 36 ? "16" : (sdk == 35 ? "15" : String.valueOf(sdk)));
        return "Landroid - Android " + version + " Easter Egg (Java) ["
                + (logicalW > logicalH ? "Landscape " : "Portrait ")
                + logicalW + "x" + logicalH + "]";
    }

    private void applyStick() {
        Spacecraft ship = universe.ship;
        Vec2 vec = stickTarget.sub(stickOrigin);
        if (vec.equals(Vec2.ZERO)) {
            ship.thrust = Vec2.ZERO;
            return;
        }
        float a = vec.angle();
        ship.angle = a;
        float minRadius = 50f * density;
        float maxRadius = 100f * density;
        float m = vec.mag();
        if (m < minRadius) {
            ship.thrust = Vec2.ZERO;
        } else {
            float f = (m - minRadius) / (maxRadius - minRadius);
            if (f < 0f) f = 0f;
            if (f > 1f) f = 1f;
            ship.thrust = Vec2.makeWithAngleMag(a, f);
        }
    }

    public void startTimer() {
        if (timer != null) return;
        timer = new Timer(15, new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) {
                tick(System.nanoTime());
                repaint();
            }
        });
        timer.start();
    }

    public void tick(long nanos) {
        if (intro != null) {
            intro.setUiScale(uiScale);
            intro.update(nanos, logicalW, logicalH);
            if (intro.isDone()) {
                intro = null;
                startNanos = 0L;
                lastNanos = 0L;
                elapsed = 0f;
            }
            return;
        }
        if (startNanos == 0L) {
            startNanos = nanos;
            lastNanos = nanos;
        }
        universe.step(nanos);
        elapsed = (nanos - startNanos) / 1_000_000_000f;
        updateCamera();
        frameCount++;
    }

    /** Deterministic headless stepping at 60 Hz. */
    public void simulateFrames(int frames) {
        intro = null;
        long base = 1_000_000_000L;
        universe.step(base);
        elapsed = 0f;
        for (int i = 1; i <= frames; i++) {
            long nanos = base + Math.round(i * (1_000_000_000.0 / 60.0));
            universe.step(nanos);
            elapsed = i / 60f;
            updateCamera();
            frameCount++;
        }
    }

    public void updateCamera() {
        Planet closest = universe.closestPlanet();
        float distToNearestSurf = Math.max(0f,
                closest.pos.sub(universe.ship.pos).mag() - closest.radius * 1.2f);
        float targetZoom;
        if (dynamicZoom) {
            targetZoom = 500f / distToNearestSurf;
            if (targetZoom < MIN_CAMERA_ZOOM) targetZoom = MIN_CAMERA_ZOOM;
            if (targetZoom > MAX_CAMERA_ZOOM) targetZoom = MAX_CAMERA_ZOOM;
        } else {
            targetZoom = 1f;
        }
        float dt = universe.dt > 0f ? universe.dt : 1f / 60f;
        cameraZoom = cameraZoom + (targetZoom - cameraZoom)
                * (1f - (float) Math.exp(-dt * 1.5f));
    }

    @Override protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        if (fitWindow && getWidth() > 0 && getHeight() > 0) {
            int oldW = logicalW;
            int oldH = logicalH;
            if (getWidth() >= getHeight()) {
                logicalW = 2400;
                logicalH = Math.max(1, Math.round(2400f * getHeight() / getWidth()));
            } else {
                logicalH = 2400;
                logicalW = Math.max(1, Math.round(2400f * getWidth() / getHeight()));
            }
            if ((oldW != logicalW || oldH != logicalH)
                    && getParent() instanceof JFrame) {
                ((JFrame) getParent()).setTitle(getWindowTitle());
            }
        }

        viewScale = Math.min(getWidth() / (double) logicalW, getHeight() / (double) logicalH);
        viewOffsetX = (getWidth() - logicalW * viewScale) / 2.0;
        viewOffsetY = (getHeight() - logicalH * viewScale) / 2.0;
        uiScale = effectiveUiScale(viewScale);
        if (intro != null) intro.setUiScale(uiScale);

        g2.setColor(Color.BLACK);
        g2.fillRect(0, 0, getWidth(), getHeight());
        g2.translate(viewOffsetX, viewOffsetY);
        g2.scale(viewScale, viewScale);
        if (intro != null) {
            intro.draw(g2, logicalW, logicalH);
        } else {
            drawScene(g2, logicalW, logicalH, uiScale);
        }
        g2.dispose();
    }

    /** Draw a complete frame at the logical resolution. */
    public void drawScene(Graphics2D g, int w, int h, float hudScale) {
        Graphics2D world = (Graphics2D) g.create();
        renderer.draw(world, universe, w, h, density, cameraZoom, sdk);
        world.dispose();

        if (dragging && !stickOrigin.equals(Vec2.ZERO)) {
            Graphics2D stick = (Graphics2D) g.create();
            stick.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            Vec2 delta = stickTarget.sub(stickOrigin);
            float mag = Math.min(100f * density, delta.mag());
            float r = Math.max(50f * density, mag);
            float a = delta.angle();
            stick.setColor(Color.GREEN);
            stick.setStroke(new BasicStroke(2f));
            stick.draw(new Ellipse2D.Float(stickOrigin.x - r, stickOrigin.y - r,
                    2f * r, 2f * r));
            Vec2 end = stickOrigin.add(Vec2.makeWithAngleMag(a, mag));
            stick.draw(new Line2D.Float(stickOrigin.x, stickOrigin.y, end.x, end.y));
            stick.dispose();
        }

        Graphics2D overlay = (Graphics2D) g.create();
        hud.draw(overlay, universe, autopilot, w, h, density, hudScale, elapsed, designation,
                showControls, safeLeft, safeTop, safeRight, safeBottom);
        overlay.dispose();
    }

    /**
     * Keep the HUD at a comfortable physical size on desktop/fullscreen. Screenshots use
     * scale 1 so they remain pixel-identical to the Android reference; --ui-scale overrides.
     */
    private float effectiveUiScale(double viewScale) {
        if (userUiScale > 0f) return userUiScale;
        float physical = 12f * density * (float) viewScale;
        if (physical <= 1f) return 1f;
        float s = 22f / physical;
        if (s < 0.5f) s = 0.5f;
        if (s > 1f) s = 1f;
        return s;
    }

    public String getDesignation() { return designation; }

    public static String dessertCode(int sdk) {
        if (sdk == 35) return "VIC";
        if (sdk == 36) return "16";
        if (sdk == 37) return "17";
        if (sdk > 37 && sdk <= 99) return String.valueOf(sdk);
        return "17";
    }

    public String stateLine() {
        return String.format(Locale.US,
                "T=%.2f STAR=%s CLASS=%s RADIUS=%d MASS=%.3g PLANETS=%d POS=%s VEL=%.0f AUTO=%s",
                universe.now, universe.star.name, universe.star.cls, (int) universe.star.radius,
                universe.star.mass, universe.planets.size(), universe.ship.pos.str("%+7.0f"),
                universe.ship.velocity.mag(), autopilot.enabled);
    }
}
