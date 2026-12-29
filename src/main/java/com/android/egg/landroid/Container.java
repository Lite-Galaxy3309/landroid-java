package com.android.egg.landroid;

import java.util.LinkedHashSet;
import java.util.Set;

/** Keeps bodies inside a circular ring fence. */
public final class Container implements Constraint {
    private final Set<Body> bodies = new LinkedHashSet<Body>();
    private final float softness = 0f;
    public final float radius;

    public Container(float radius) {
        this.radius = radius;
    }

    public void add(Body p) { bodies.add(p); }
    public void remove(Body p) { bodies.remove(p); }

    @Override public void solve(Simulator sim, float dt) {
        for (Body p : bodies) {
            if ((p.pos.mag() + p.radius) > radius) {
                p.pos = p.pos.mul(softness).add(
                        Vec2.makeWithAngleMag(p.pos.angle(), radius - p.radius).mul(1f - softness));
            }
        }
    }
}
