package com.android.egg.landroid;

import java.awt.Color;

public final class Spacecraft extends Body {
    public Vec2 thrust = Vec2.ZERO;
    public float launchClock = 0f;
    public boolean transit = false;
    public final Track track = new Track();
    public Landing landing;
    public Autopilot autopilot;

    public Spacecraft() {
        mass = Universe.SPACECRAFT_MASS;
        radius = 12f;
    }

    @Override public void update(Simulator sim, float dt) {
        float thrustMag = thrust.mag();
        if (thrustMag > 0f) {
            float deltaV = Universe.MAIN_ENGINE_ACCEL * dt;
            if (Universe.SCALED_THRUST) deltaV *= Math.min(1f, Math.max(0f, thrustMag));

            if (landing != null) {
                if (launchClock == 0f) launchClock = sim.now + 1f;
                if (sim.now > launchClock) {
                    landing.ship = null;
                    landing = null;
                } else {
                    deltaV = 0f;
                }
            }

            velocity = velocity.add(Vec2.makeWithAngleMag(angle, deltaV));
        } else {
            if (launchClock != 0f) launchClock = 0f;
        }

        if (velocity.mag() > Universe.CRAFT_SPEED_LIMIT) {
            velocity = Vec2.makeWithAngleMag(velocity.angle(), Universe.CRAFT_SPEED_LIMIT);
        }

        super.update(sim, dt);
    }

    @Override public void postUpdate(Simulator sim, float dt) {
        super.postUpdate(sim, dt);
        track.add(pos.x, pos.y, angle);

        float mag = thrust.mag();
        if (sim.rng.nextFloat() < mag) {
            Spark spark = new Spark(
                    sim.rng.nextFloatInRange(0.5f, 1f),
                    true, 1f, Spark.Style.RING,
                    new Color(0x40FFFFFF, true), 1f);
            spark.pos = pos;
            spark.opos = pos;
            spark.velocity = velocity.add(Vec2.makeWithAngleMag(
                    angle + sim.rng.nextFloatInRange(-0.2f, 0.2f),
                    -Universe.MAIN_ENGINE_ACCEL * mag * 10f * dt));
            sim.add(spark);
        }
    }
}
