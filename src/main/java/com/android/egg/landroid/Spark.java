package com.android.egg.landroid;

import java.awt.Color;

public final class Spark extends Body implements Removable {
    public enum Style { LINE, LINE_ABSOLUTE, DOT, DOT_ABSOLUTE, RING }

    public final float ttl;
    public final Style style;
    public final Color color;
    public final float size;
    public final Fuse fuse;

    public Spark(float ttl, Style style, Color color, float size) {
        this(ttl, false, 0f, style, color, size);
    }

    public Spark(float ttl, boolean collides, float mass, Style style, Color color, float size) {
        super("Spark");
        this.ttl = ttl;
        this.style = style;
        this.color = color;
        this.size = size;
        this.fuse = new Fuse(ttl);
        this.collides = collides;
        this.mass = mass;
    }

    @Override public void update(Simulator sim, float dt) {
        super.update(sim, dt);
        fuse.update(dt);
    }

    @Override public boolean canBeRemoved() {
        return fuse.canBeRemoved();
    }
}
