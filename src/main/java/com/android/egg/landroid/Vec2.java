package com.android.egg.landroid;

import java.util.Locale;

/** Immutable 2-D vector, mirroring androidx.compose.ui.geometry.Offset semantics. */
public final class Vec2 {
    public static final Vec2 ZERO = new Vec2(0f, 0f);

    public final float x;
    public final float y;

    public Vec2(float x, float y) {
        this.x = x;
        this.y = y;
    }

    public Vec2 add(Vec2 o) { return new Vec2(x + o.x, y + o.y); }
    public Vec2 sub(Vec2 o) { return new Vec2(x - o.x, y - o.y); }
    public Vec2 mul(float f) { return new Vec2(x * f, y * f); }
    public Vec2 div(float f) { return new Vec2(x / f, y / f); }

    public float mag() { return (float) Math.sqrt((double) (x * x + y * y)); }
    public float distance(Vec2 o) { return sub(o).mag(); }
    public float angle() { return (float) Math.atan2(y, x); }
    public float dot(Vec2 o) { return x * o.x + y * o.y; }

    public Vec2 rotate(float a, Vec2 origin) {
        Vec2 t = sub(origin);
        float c = (float) Math.cos(a);
        float s = (float) Math.sin(a);
        return origin.add(new Vec2(t.x * c - t.y * s, t.x * s + t.y * c));
    }

    public static Vec2 makeWithAngleMag(float a, float m) {
        return new Vec2(m * (float) Math.cos(a), m * (float) Math.sin(a));
    }

    public String str(String fmt) {
        return String.format(Locale.US, "<" + fmt + "," + fmt + ">", x, y);
    }

    @Override public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Vec2)) return false;
        Vec2 v = (Vec2) o;
        return Float.compare(x, v.x) == 0 && Float.compare(y, v.y) == 0;
    }

    @Override public int hashCode() {
        return 31 * Float.floatToIntBits(x) + Float.floatToIntBits(y);
    }

    @Override public String toString() {
        return String.format(Locale.US, "Vec2(%.3f, %.3f)", x, y);
    }
}
