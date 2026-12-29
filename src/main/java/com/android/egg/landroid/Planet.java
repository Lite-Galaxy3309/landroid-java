package com.android.egg.landroid;

import java.awt.Color;

public class Planet extends Body {
    public final Vec2 orbitCenter;
    public float speed;
    public Color color;
    public String atmosphere = "";
    public String description = "";
    public String flora = "";
    public String fauna = "";
    public boolean explored = false;
    public final float orbitRadius;

    public Planet(Vec2 orbitCenter, float radius, Vec2 pos, float speed, Color color) {
        this.orbitCenter = orbitCenter;
        this.radius = radius;
        this.pos = pos;
        this.speed = speed;
        this.color = color;
        this.orbitRadius = pos.distance(orbitCenter);
        // AOSP bug faithfully preserved: 4 / 3 is integer division, so this is pi*r^3*density.
        this.mass = (float) Math.PI * (float) Math.pow(radius, 3f) * PLANET_DENSITY;
    }

    public static final float PLANET_DENSITY = Universe.PLANETARY_DENSITY;

    @Override public void update(Simulator sim, float dt) {
        float orbitAngle = pos.sub(orbitCenter).angle();
        velocity = Vec2.makeWithAngleMag(orbitAngle + Universe.PIf / 2f, speed);
        super.update(sim, dt);
    }

    @Override public void postUpdate(Simulator sim, float dt) {
        float orbitAngle = pos.sub(orbitCenter).angle();
        pos = orbitCenter.add(Vec2.makeWithAngleMag(orbitAngle, orbitRadius));
        super.postUpdate(sim, dt);
    }
}
