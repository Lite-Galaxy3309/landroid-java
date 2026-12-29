package com.android.egg.landroid.desktop;

import com.android.egg.landroid.Autopilot;
import com.android.egg.landroid.Landing;
import com.android.egg.landroid.Namer;
import com.android.egg.landroid.Palette;
import com.android.egg.landroid.Planet;
import com.android.egg.landroid.Universe;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Compose Telemetry() in Java2D, including the wide/landscape layout. */
public final class Hud {
    private static final float PAD_DP = 6f;
    private static final float FONT_SP = 12f;
    private static final float LETTER_SP = 1f;
    private static final float AUTO_MIN_DP = 48f;

    private final Rectangle autoRect = new Rectangle();

    public Rectangle getAutoRect() { return autoRect; }

    public void draw(Graphics2D g, Universe u, Autopilot ap, int w, int h,
                     float density, float uiScale, float elapsed, String designation, boolean showControls,
                     float safeLeft, float safeTop, float safeRight, float safeBottom) {
        float hudDensity = density * uiScale;
        float pad = PAD_DP * hudDensity;
        float fontPx = FONT_SP * hudDensity;
        float letter = LETTER_SP * hudDensity;
        float lineH = fontPx;

        // AOSP: val wide = maxWidth > maxHeight
        boolean wide = w > h;
        float contentW = Math.max(1f, w - 2f * pad - safeLeft - safeRight);
        float columnW = wide ? contentW * 0.45f : contentW;
        float columnX = wide
                ? w - pad - safeRight - columnW
                : pad + safeLeft;

        g.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING,
                java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        // top catalog: always top-start, independent of wide
        if (elapsed >= 1f) {
            float alpha = Math.min(1f, (elapsed - 1f) / 1f);
            List<String> lines = topLines(u, designation);
            float fs = fontPx;
            float topLineH = lineH;
            if (lines.size() * topLineH > h * 0.92f) {
                fs = 8f * hudDensity;
                topLineH = fs;
            } else {
                float available = w - (pad + safeLeft) - pad - safeRight;
                while (fs > 8f * hudDensity
                        && maxLineWidth(g, lines, fs, letter) > available) {
                    fs -= 0.5f * hudDensity;
                    topLineH = fs;
                }
            }
            drawLines(g, lines, pad + safeLeft, pad + safeTop, fs, letter, topLineH,
                    Palette.CONSOLE, alpha);
        }

        // bottom console: bottom-start in portrait, bottom-end 45% in landscape
        if (elapsed >= 1f) {
            float alpha = Math.min(1f, (elapsed - 1f) / 1f);
            List<String> telemetry = new ArrayList<String>();
            if (ap != null && ap.enabled) {
                String t = ap.getTelemetry();
                for (String s : t.split("\n", -1)) telemetry.add(s);
            }
            List<String> console = bottomLines(u);

            float gap = PAD_DP * hudDensity;
            float autoH = autoHeight(g, hudDensity);
            float autoW = autoWidth(g, hudDensity);
            float consoleLimit = Math.max(1f, columnW - autoW - gap);
            telemetry = wrapLines(g, telemetry, columnW, fontPx, letter);
            console = wrapLines(g, console, consoleLimit, fontPx, letter);

            float consoleH = console.size() * lineH;
            float rowH = Math.max(autoH, consoleH + gap);
            float blockBottom = h - pad - safeBottom - fontPx * 0.25f;
            float rowTop = blockBottom - rowH;
            float consoleTop = rowTop + gap;

            drawLines(g, telemetry, columnX,
                    rowTop - telemetry.size() * lineH,
                    fontPx, letter, lineH, Palette.AUTOPILOT, alpha);
            drawLines(g, console, columnX, consoleTop,
                    fontPx, letter, lineH, Palette.CONSOLE, alpha);

            if (showControls && elapsed >= 1.5f) {
                float buttonAlpha = Math.min(1f, (elapsed - 1.5f) / 1f);
                computeAutoRect(w - pad - safeRight, rowTop, autoW, autoH);
                boolean enabled = ap != null && ap.enabled;
                g.setComposite(java.awt.AlphaComposite.getInstance(
                        java.awt.AlphaComposite.SRC_OVER, buttonAlpha));
                if (enabled) {
                    g.setColor(Palette.AUTOPILOT);
                    g.fill(autoRect);
                }
                g.setColor(Palette.CONSOLE);
                g.setStroke(new BasicStroke(1f * hudDensity));
                g.draw(autoRect);
                drawAutoText(g, autoRect, fontPx, letter);
                g.setComposite(java.awt.AlphaComposite.SrcOver);
            }
        }
    }

    private float autoHeight(Graphics2D g, float density) {
        Font font = Fonts.mono(FONT_SP * density);
        g.setFont(font);
        FontMetrics fm = g.getFontMetrics();
        float minSize = AUTO_MIN_DP * density;
        return Math.max(minSize, fm.getHeight() + 2f * PAD_DP * density);
    }

    private float autoWidth(Graphics2D g, float density) {
        Font font = Fonts.mono(FONT_SP * density);
        g.setFont(font);
        FontMetrics fm = g.getFontMetrics();
        float letter = LETTER_SP * density;
        float textW = 0f;
        for (int i = 0; i < "AUTO".length(); i++) {
            textW += fm.charWidth("AUTO".charAt(i)) + letter;
        }
        if (textW > 0) textW -= letter;
        float minSize = AUTO_MIN_DP * density;
        return Math.max(minSize, textW + 2f * PAD_DP * density);
    }

    private void computeAutoRect(float rightEdge, float rowTop, float autoW, float autoH) {
        autoRect.setRect(rightEdge - autoW, rowTop, autoW, autoH);
    }

    private void drawAutoText(Graphics2D g, Rectangle box, float fontPx, float letter) {
        g.setFont(Fonts.mono(fontPx));
        FontMetrics fm = g.getFontMetrics();
        float textW = 0f;
        for (int i = 0; i < "AUTO".length(); i++) {
            textW += fm.charWidth("AUTO".charAt(i)) + letter;
        }
        if (textW > 0) textW -= letter;
        float x = box.x + (box.width - textW) / 2f;
        float baseline = box.y + (box.height - (fm.getAscent() + fm.getDescent())) / 2f
                + fm.getAscent();
        Fonts.drawSpaced(g, "AUTO", x, baseline, letter);
    }

    private void drawLines(Graphics2D g, List<String> lines, float x, float y,
                           float fontPx, float letter, float lineH, Color color, float alpha) {
        g.setFont(Fonts.mono(fontPx));
        g.setColor(new Color(color.getRed() / 255f, color.getGreen() / 255f,
                color.getBlue() / 255f, alpha));
        float baseline = y + fontPx * 0.78f;
        for (String line : lines) {
            Fonts.drawSpaced(g, line, x, baseline, letter);
            baseline += lineH;
        }
    }

    private float maxLineWidth(Graphics2D g, List<String> lines, float fontPx, float letter) {
        g.setFont(Fonts.mono(fontPx));
        float max = 0f;
        for (String line : lines) {
            float w = Fonts.spacedWidth(g, line, letter);
            if (w > max) max = w;
        }
        return max;
    }

    /** Greedy Compose-like wrapping at spaces for the narrow landscape console column. */
    private List<String> wrapLines(Graphics2D g, List<String> lines, float maxWidth,
                                   float fontPx, float letter) {
        g.setFont(Fonts.mono(fontPx));
        FontMetrics fm = g.getFontMetrics();
        float limit = Math.max(fm.charWidth('M') + letter, maxWidth);
        List<String> out = new ArrayList<String>();
        for (String line : lines) {
            if (line == null || line.isEmpty()) {
                out.add("");
                continue;
            }
            if (Fonts.spacedWidth(g, line, letter) <= limit) {
                out.add(line);
                continue;
            }
            int start = 0;
            while (start < line.length()) {
                int end = start;
                float used = 0f;
                int lastSpace = -1;
                while (end < line.length()) {
                    char c = line.charAt(end);
                    float cw = fm.charWidth(c) + letter;
                    if (end > start && used + cw > limit) break;
                    used += cw;
                    if (c == ' ') lastSpace = end;
                    end++;
                }
                if (end < line.length() && lastSpace > start) end = lastSpace;
                out.add(line.substring(start, end));
                start = end;
                while (start < line.length() && line.charAt(start) == ' ') start++;
            }
        }
        return out;
    }

    public static List<String> topLines(Universe u, String designation) {
        List<String> lines = new ArrayList<String>();
        lines.add("  STAR: " + u.star.name + " (" + designation + ")");
        lines.add(" CLASS: " + u.star.cls.name());
        lines.add("RADIUS: " + (int) u.star.radius);
        lines.add(String.format(Locale.US, "  MASS: %.3g", u.star.mass));
        int explored = 0;
        for (Planet p : u.planets) if (p.explored) explored++;
        lines.add("BODIES: " + explored + " / " + u.planets.size());
        lines.add("");
        for (Planet p : u.planets) {
            if (!p.explored) continue;
            lines.add("  BODY: " + p.name);
            lines.add("  TYPE: " + Namer.capitalize(p.description));
            lines.add("  ATMO: " + Namer.capitalize(p.atmosphere));
            lines.add(" FAUNA: " + Namer.capitalize(p.fauna));
            lines.add(" FLORA: " + Namer.capitalize(p.flora));
            lines.add("");
        }
        return lines;
    }

    public static List<String> bottomLines(Universe u) {
        List<String> lines = new ArrayList<String>();
        Planet closest = u.closestPlanet();
        int distToClosest = (int) (closest.pos.sub(u.ship.pos).mag() - closest.radius);
        Landing landing = u.ship.landing;
        if (landing != null) {
            lines.add("LND: " + landing.planet.name.toUpperCase(Locale.US));
            lines.add("JOB: " + landing.text.toUpperCase(Locale.US));
        } else if (distToClosest < 10_000) {
            lines.add("ALT: " + distToClosest);
        }
        lines.add(String.format(Locale.US, "THR: %.0f%%", u.ship.thrust.mag() * 100f));
        lines.add("POS: " + u.ship.pos.str("%+7.0f"));
        lines.add(String.format(Locale.US, "VEL: %.0f", u.ship.velocity.mag()));
        return lines;
    }
}
