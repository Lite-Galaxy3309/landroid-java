package com.android.egg.landroid.desktop;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Random;

/**
 * Android 17 pre-easter-egg sequence: the 17-star heptadecagram puzzle followed by
 * the Cinnamon Bun platlogo starfield warp. Ported from AOSP PlatLogoActivity.java
 * behavior as captured in _ref-android17/src/components/PlatLogoStage.tsx.
 */
public final class Intro {
    public enum Phase { HEPTADECAGRAM, PLATLOGO, DONE }

    private static final int NUM_STARS = 128;
    private static final int NUM_PLANES = 4;
    private static final int MAX_DOTS = 17;
    private static final float MIN_WARP = 1f;
    private static final float MAX_WARP = 16f;
    private static final float ROTATION = (float) Math.toRadians(45);
    private static final long LAUNCH_MS = 5000L;
    private static final long EXTRA_HOLD_MS = 1000L;
    private static final long FADE_MS = 500L;
    private static final long WARP_IN_MS = 250L;

    private final Options options;
    private final Random random = new Random();
    private final ArrayList<Integer> path = new ArrayList<Integer>();

    private Phase phase = Phase.HEPTADECAGRAM;
    private boolean done;
    private boolean tracking;
    private boolean completed;
    private boolean warping;
    private boolean warpAnimActive;

    private long lastNanos;
    private long phaseStartNanos;
    private long warpStartNanos;
    private long warpAnimStartNanos;
    private long warpAnimDuration;

    private float warp = 0.1f;
    private float warpFrom;
    private float warpTo;
    private float heptaAlpha = 1f;
    private float logoAlpha;

    private float touchX;
    private float touchY;
    private float prevX;
    private float prevY;

    private final float[] dots = new float[MAX_DOTS * 2];
    private float ringRadius;
    private float dotRadius;
    private float hitRadius;
    private float lineWidth;

    private float[] stars;
    private int starW;
    private int starH;
    private float starRadius;
    private float starSize;
    private float jitterX;
    private float jitterY;
    private Path2D.Float[] logoShapes;
    private float uiScale = 1f;

    public Intro(Options options) {
        this.options = options;
        if (options.uiScale > 0f) this.uiScale = options.uiScale;
    }

    public boolean isDone() {
        return done;
    }

    public Phase getPhase() {
        return phase;
    }

    public void setUiScale(float scale) {
        if (scale > 0f) uiScale = scale;
    }

    public void update(long nanos, int w, int h) {
        if (lastNanos == 0L) lastNanos = nanos;
        float dt = (nanos - lastNanos) / 1_000_000_000f;
        if (dt < 0f) dt = 0f;
        if (dt > 0.1f) dt = 0.1f;
        lastNanos = nanos;

        ensureStars(w, h);
        layout(w, h);

        if (phase == Phase.PLATLOGO) {
            long elapsedMs = (nanos - phaseStartNanos) / 1_000_000L;
            heptaAlpha = Math.max(0f, 1f - elapsedMs / (float) FADE_MS);
            logoAlpha = Math.min(1f, elapsedMs / (float) FADE_MS);

            if (warpAnimActive) {
                float t = (nanos - warpAnimStartNanos) / (float) warpAnimDuration;
                if (t > 1f) t = 1f;
                if (t < 0f) t = 0f;
                warp = warpFrom + (warpTo - warpFrom) * t;
                if (t >= 1f) warpAnimActive = false;
            }

            if (warping && warpStartNanos > 0L
                    && (nanos - warpStartNanos) / 1_000_000L >= LAUNCH_MS + EXTRA_HOLD_MS) {
                warping = false;
                done = true;
                phase = Phase.DONE;
            }
        }

        updateStars(dt, w, h);
    }

    public void draw(Graphics2D g, int w, int h) {
        layout(w, h);
        ensureStars(w, h);

        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        drawStars(g, w, h);

        if (phase == Phase.HEPTADECAGRAM || heptaAlpha > 0f) {
            drawHeptadecagram(g, w, h);
        }
        if (phase == Phase.PLATLOGO || logoAlpha > 0f) {
            drawPlatLogo(g, w, h);
        }

        float warpFrac = (warp - MIN_WARP) / (MAX_WARP - MIN_WARP);
        if (warpFrac < 0f) warpFrac = 0f;
        if (warpFrac > 1f) warpFrac = 1f;
        if (warpFrac > 0f && phase == Phase.PLATLOGO) {
            g.setColor(new Color(1f, 1f, 1f, warpFrac * warpFrac));
            g.fillRect(0, 0, w, h);
        }

    }

    private void layout(int w, int h) {
        float min = Math.min(w, h);
        float stageSize = min * 0.78f;
        float cap = 620f * options.density;
        if (stageSize > cap) stageSize = cap;
        if (stageSize > w * 0.92f) stageSize = w * 0.92f;
        if (stageSize > h * 0.92f) stageSize = h * 0.92f;
        float cx = w * 0.5f;
        float cy = h * 0.5f;
        ringRadius = (stageSize * 0.5f) * 0.92f;
        dotRadius = Math.max(4.5f * options.density * uiScale, stageSize * 0.012f);
        hitRadius = Math.max(24f * options.density * uiScale, stageSize * 0.078f);
        lineWidth = Math.max(4f * options.density * uiScale, stageSize * 0.011f);

        for (int i = 0; i < MAX_DOTS; i++) {
            double angle = -Math.PI / 2.0 + (2.0 * Math.PI * i) / MAX_DOTS;
            dots[i * 2] = cx + (float) Math.cos(angle) * ringRadius;
            dots[i * 2 + 1] = cy + (float) Math.sin(angle) * ringRadius;
        }
    }

    private void ensureStars(int w, int h) {
        if (stars != null && w == starW && h == starH) return;
        starW = w;
        starH = h;
        starSize = 1.2f * options.density;
        float buffer = starSize * NUM_PLANES * 2f * MAX_WARP;
        starRadius = (float) Math.hypot(w, h) / 2f + buffer;
        stars = new float[NUM_STARS * 4];
        for (int i = 0; i < NUM_STARS; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double dist = random.nextDouble() * starRadius;
            stars[i * 4 + 0] = -10000f;
            stars[i * 4 + 1] = -10000f;
            stars[i * 4 + 2] = (float) Math.cos(angle) * (float) dist;
            stars[i * 4 + 3] = (float) Math.sin(angle) * (float) dist;
        }
    }

    private void updateStars(float dt, int w, int h) {
        if (stars == null || dt <= 0f || dt >= 1f) return;
        boolean inWarp = warp > MIN_WARP;
        float speedBase = 0.05f * dt * warp;
        float radiusSq = starRadius * starRadius;

        for (int i = 0; i < NUM_STARS; i++) {
            int plane = (i / (NUM_STARS / NUM_PLANES)) + 1;
            float x = stars[i * 4 + 2];
            float y = stars[i * 4 + 3];
            float speed = speedBase * plane;
            x += x * speed;
            y += y * speed;

            if (x * x + y * y >= radiusSq) {
                double angle = random.nextDouble() * Math.PI * 2.0;
                double dist = random.nextDouble() * 0.1 * starRadius;
                x = (float) Math.cos(angle) * (float) dist;
                y = (float) Math.sin(angle) * (float) dist;
            }

            stars[i * 4 + 2] = x;
            stars[i * 4 + 3] = y;
            if (inWarp) {
                float tailScale = 1f / (1f + speed * warp);
                stars[i * 4 + 0] = x * tailScale;
                stars[i * 4 + 1] = y * tailScale;
            } else {
                stars[i * 4 + 0] = -10000f;
                stars[i * 4 + 1] = -10000f;
            }
        }

        if (inWarp) {
            float f = (warp - MIN_WARP) / (MAX_WARP - MIN_WARP);
            jitterX = random.nextFloat() * f * 5f * options.density;
            jitterY = random.nextFloat() * f * 5f * options.density;
        } else {
            jitterX = 0f;
            jitterY = 0f;
        }
    }

    private void drawStars(Graphics2D g, int w, int h) {
        Graphics2D sg = (Graphics2D) g.create();
        sg.setColor(Color.BLACK);
        sg.fillRect(0, 0, w, h);
        sg.translate(w * 0.5f, h * 0.5f);
        sg.rotate(ROTATION);
        if (warp > MIN_WARP) sg.translate(jitterX, jitterY);

        int slice = NUM_STARS / NUM_PLANES;
        boolean inWarp = warp > MIN_WARP;

        for (int p = 0; p < NUM_PLANES; p++) {
            float value = Math.min(1f, (p + 1) / (float) (NUM_PLANES - 1));
            int c = Math.round(value * 255f);
            sg.setColor(new Color(c, c, c));
            float sw = starSize * (p + 1);
            int start = p * slice;
            int end = (p == NUM_PLANES - 1) ? NUM_STARS : (p + 1) * slice;

            if (inWarp) {
                Path2D.Float lines = new Path2D.Float();
                for (int i = start; i < end; i++) {
                    float x0 = stars[i * 4 + 0];
                    float y0 = stars[i * 4 + 1];
                    float x1 = stars[i * 4 + 2];
                    float y1 = stars[i * 4 + 3];
                    if (x0 > -9000f) {
                        lines.moveTo(x0, y0);
                        lines.lineTo(x1, y1);
                    }
                }
                sg.setStroke(new BasicStroke(sw, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                sg.draw(lines);
            }

            Path2D.Float squares = new Path2D.Float();
            for (int i = start; i < end; i++) {
                float x = stars[i * 4 + 2];
                float y = stars[i * 4 + 3];
                squares.moveTo(x - sw * 0.5f, y - sw * 0.5f);
                squares.lineTo(x + sw * 0.5f, y - sw * 0.5f);
                squares.lineTo(x + sw * 0.5f, y + sw * 0.5f);
                squares.lineTo(x - sw * 0.5f, y + sw * 0.5f);
                squares.closePath();
            }
            sg.fill(squares);
        }
        sg.dispose();
    }

    private void drawHeptadecagram(Graphics2D g, int w, int h) {
        Graphics2D hg = (Graphics2D) g.create();
        hg.setComposite(AlphaComposite.SrcOver.derive(Math.max(0f, Math.min(1f, heptaAlpha))));

        float cx = w * 0.5f;
        float cy = h * 0.5f;
        hg.setColor(Color.BLACK);
        hg.fill(new Ellipse2D.Float(cx - ringRadius, cy - ringRadius,
                ringRadius * 2f, ringRadius * 2f));

        hg.setColor(new Color(1f, 1f, 1f, 0.05f));
        hg.setStroke(new BasicStroke(1f));
        hg.draw(new Ellipse2D.Float(cx - ringRadius, cy - ringRadius,
                ringRadius * 2f, ringRadius * 2f));

        if (!path.isEmpty()) {
            Path2D.Float line = new Path2D.Float();
            int first = path.get(0).intValue();
            line.moveTo(dots[first * 2], dots[first * 2 + 1]);
            for (int i = 1; i < path.size(); i++) {
                int idx = path.get(i).intValue();
                line.lineTo(dots[idx * 2], dots[idx * 2 + 1]);
            }
            if (tracking && path.size() <= MAX_DOTS) {
                line.lineTo(touchX, touchY);
            }
            hg.setColor(Color.WHITE);
            hg.setStroke(new BasicStroke(lineWidth, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            hg.draw(line);
        }

        for (int i = 0; i < MAX_DOTS; i++) {
            hg.setColor(Color.WHITE);
            Graphics2D dg = (Graphics2D) hg.create();
            dg.translate(dots[i * 2], dots[i * 2 + 1]);
            dg.rotate(Math.PI / 4.0);
            dg.fill(new Rectangle2D.Float(-dotRadius, -dotRadius,
                    dotRadius * 2f, dotRadius * 2f));
            dg.dispose();
        }
        hg.dispose();
    }

    private void drawPlatLogo(Graphics2D g, int w, int h) {
        Graphics2D lg = (Graphics2D) g.create();
        lg.setComposite(AlphaComposite.SrcOver.derive(Math.max(0f, Math.min(1f, logoAlpha))));

        float size = logoSize(w, h);
        float frac = (warp - MIN_WARP) / (MAX_WARP - MIN_WARP);
        if (frac < 0f) frac = 0f;
        if (frac > 1f) frac = 1f;
        float jx = 0f;
        float jy = 0f;
        if (frac > 0f) {
            jx = random.nextFloat() * frac * 5f * options.density;
            jy = random.nextFloat() * frac * 5f * options.density;
        }

        lg.translate(w * 0.5f + jx, h * 0.5f + jy);
        lg.scale(size / 512f, size / 512f);
        lg.translate(-256f, -256f);

        Path2D.Float[] shapes = logoShapes();
        for (int pi = 0; pi < PlatLogoData.PATHS.length; pi++) {
            PlatLogoData.PathData p = PlatLogoData.PATHS[pi];
            Path2D.Float shape = shapes[pi];

            if (p.fill != 0) {
                lg.setColor(new Color(p.fill, true));
                lg.fill(shape);
            }
            if (p.stroke != 0) {
                lg.setColor(new Color(p.stroke, true));
                int cap = p.cap == 1 ? BasicStroke.CAP_ROUND
                        : (p.cap == 2 ? BasicStroke.CAP_SQUARE : BasicStroke.CAP_BUTT);
                lg.setStroke(new BasicStroke(Math.max(0.01f, p.strokeWidth), cap, BasicStroke.JOIN_ROUND));
                lg.draw(shape);
            }
        }
        lg.dispose();
    }

    private Path2D.Float[] logoShapes() {
        if (logoShapes != null) return logoShapes;
        Path2D.Float[] built = new Path2D.Float[PlatLogoData.PATHS.length];
        for (int pi = 0; pi < PlatLogoData.PATHS.length; pi++) {
            PlatLogoData.PathData p = PlatLogoData.PATHS[pi];
            Path2D.Float shape = new Path2D.Float(Path2D.WIND_NON_ZERO);
            for (float[] sub : p.subpaths) {
                if (sub.length < 4) continue;
                shape.moveTo(sub[0], sub[1]);
                for (int i = 2; i + 1 < sub.length; i += 2) {
                    shape.lineTo(sub[i], sub[i + 1]);
                }
                int n = sub.length;
                if (Math.abs(sub[0] - sub[n - 2]) < 0.01f
                        && Math.abs(sub[1] - sub[n - 1]) < 0.01f) {
                    shape.closePath();
                }
            }
            built[pi] = shape;
        }
        logoShapes = built;
        return built;
    }

    private float logoSize(int w, int h) {
        float size = Math.min(w, h) * 0.78f;
        float cap = 620f * options.density;
        if (size > cap) size = cap;
        if (size > w * 0.92f) size = w * 0.92f;
        if (size > h * 0.92f) size = h * 0.92f;
        return size;
    }

    public void mousePressed(float x, float y) {
        if (done) return;
        if (phase == Phase.HEPTADECAGRAM) {
            if (completed) return;
            path.clear();
            tracking = true;
            touchX = x;
            touchY = y;
            prevX = x;
            prevY = y;
            checkDotAtSegment(x, y, x, y);
        } else if (phase == Phase.PLATLOGO) {
            startWarp();
        }
    }

    public void mouseDragged(float x, float y) {
        if (done || !tracking || phase != Phase.HEPTADECAGRAM) return;
        prevX = touchX;
        prevY = touchY;
        touchX = x;
        touchY = y;
        checkDotAtSegment(prevX, prevY, touchX, touchY);
    }

    public void mouseReleased() {
        if (done) return;
        if (phase == Phase.HEPTADECAGRAM) {
            tracking = false;
            if (!completed) path.clear();
        } else if (phase == Phase.PLATLOGO) {
            stopWarp();
        }
    }

    public void keyPressed() {
        if (phase == Phase.PLATLOGO) startWarp();
    }

    public void keyReleased() {
        if (phase == Phase.PLATLOGO) stopWarp();
    }

    private void checkDotAtSegment(float ax, float ay, float bx, float by) {
        if (completed) return;
        float hitSq = hitRadius * hitRadius;
        float dist = (float) Math.hypot(bx - ax, by - ay);
        int steps = Math.max(1, (int) Math.ceil(dist / (hitRadius * 0.45f)));

        for (int s = 1; s <= steps; s++) {
            float t = s / (float) steps;
            float px = ax + (bx - ax) * t;
            float py = ay + (by - ay) * t;

            for (int i = 0; i < MAX_DOTS; i++) {
                float dx = px - dots[i * 2];
                float dy = py - dots[i * 2 + 1];
                if (dx * dx + dy * dy >= hitSq) continue;

                if (path.isEmpty()) {
                    path.add(Integer.valueOf(i));
                    break;
                }

                int last = path.get(path.size() - 1).intValue();
                if (last == i) continue;
                boolean visited = path.contains(Integer.valueOf(i));
                if (!visited || (path.size() == MAX_DOTS && path.get(0).intValue() == i)) {
                    path.add(Integer.valueOf(i));
                    if (path.size() > MAX_DOTS) {
                        completed = true;
                        tracking = false;
                        swapToPlatlogo();
                        return;
                    }
                }
            }
            if (completed) return;
        }
    }

    private void swapToPlatlogo() {
        if (phase != Phase.HEPTADECAGRAM) return;
        phase = Phase.PLATLOGO;
        phaseStartNanos = System.nanoTime();
        heptaAlpha = 1f;
        logoAlpha = 0f;
        warp = 0.1f;
        warpAnimActive = true;
        warpFrom = 0.1f;
        warpTo = MIN_WARP;
        warpAnimStartNanos = phaseStartNanos;
        warpAnimDuration = WARP_IN_MS * 1_000_000L;
        warping = false;
        warpStartNanos = 0L;
    }

    private void startWarp() {
        if (phase != Phase.PLATLOGO) swapToPlatlogo();
        if (warping) return;
        warping = true;
        warpStartNanos = System.nanoTime();
        warpAnimActive = true;
        warpFrom = warp;
        warpTo = MAX_WARP;
        warpAnimStartNanos = warpStartNanos;
        warpAnimDuration = LAUNCH_MS * 1_000_000L;
    }

    private void stopWarp() {
        if (!warping) return;
        warping = false;
        warpStartNanos = 0L;
        warpAnimActive = false;
        warp = MIN_WARP;
    }
}
