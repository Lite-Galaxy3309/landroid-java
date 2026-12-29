package com.android.egg.landroid;

import java.awt.Color;

public class Star extends Planet {
    public final StarClass cls;
    public float anim = 0f;

    public Star(StarClass cls, float radius) {
        super(Vec2.ZERO, radius, Vec2.ZERO, 0f, colorFor(cls));
        this.cls = cls;
        pos = Vec2.ZERO;
        // Star mass in AOSP: 4 / 3 * pi * r^3 * STELLAR_DENSITY (integer division again).
        mass = (float) Math.PI * (float) Math.pow(radius, 3f) * Universe.STELLAR_DENSITY;
        collides = false;
    }

    public static Color colorFor(StarClass cls) {
        switch (cls) {
            case O: return Palette.STAR_O;
            case B: return Palette.STAR_B;
            case A: return Palette.STAR_A;
            case F: return Palette.STAR_F;
            case G: return Palette.STAR_G;
            case K: return Palette.STAR_K;
            case M: return Palette.STAR_M;
            default: return Color.WHITE;
        }
    }

    @Override public void update(Simulator sim, float dt) {
        anim += dt;
    }
}
