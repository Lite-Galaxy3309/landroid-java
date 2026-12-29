package com.android.egg.landroid.desktop;

import java.awt.Font;
import java.awt.Graphics2D;
import java.io.InputStream;

/** Loads the AOSP Droid Sans Mono font, with a safe fallback. */
public final class Fonts {
    private static Font base;

    private Fonts() {}

    private static synchronized Font base() {
        if (base == null) {
            try {
                InputStream in = Fonts.class.getResourceAsStream("/fonts/DroidSansMono.ttf");
                if (in != null) {
                    base = Font.createFont(Font.TRUETYPE_FONT, in);
                    in.close();
                }
            } catch (Exception ignored) {
                base = null;
            }
            if (base == null) base = new Font(Font.MONOSPACED, Font.PLAIN, 12);
        }
        return base;
    }

    public static Font mono(float size) {
        return base().deriveFont(Font.PLAIN, size);
    }

    /** Draw a string with Compose-style letter spacing (px per character). */
    public static void drawSpaced(Graphics2D g, String s, float x, float baseline, float spacing) {
        if (spacing == 0f) {
            g.drawString(s, x, baseline);
            return;
        }
        float px = x;
        for (int i = 0; i < s.length(); i++) {
            String ch = s.substring(i, i + 1);
            g.drawString(ch, px, baseline);
            px += g.getFontMetrics().charWidth(s.charAt(i)) + spacing;
        }
    }

    public static float spacedWidth(Graphics2D g, String s, float spacing) {
        if (s.isEmpty()) return 0f;
        float w = 0f;
        for (int i = 0; i < s.length(); i++) w += g.getFontMetrics().charWidth(s.charAt(i)) + spacing;
        return w;
    }
}
