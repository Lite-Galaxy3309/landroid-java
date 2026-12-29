package com.android.egg.landroid;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Port of AOSP Autopilot.kt (Android 15+). */
public final class Autopilot implements Entity {
    public static final float BRAKING_TIME = 5f;
    public static final float SIGHTSEEING_TIME = 15f;
    public static final float LAUNCH_THRUST_TIME = 5f;
    public static final float STRATEGY_MIN_TIME = 0.5f;

    public final Spacecraft ship;
    public final Universe universe;
    public boolean enabled = false;
    public Planet target;
    public float landingAltitude = 0f;
    public float nextStrategyTime = 0f;
    public float brakingDistance = 0f;
    public Vec2 leadingPos = Vec2.ZERO;
    public Vec2 leadingVector = Vec2.ZERO;

    private String strategy = "NONE";
    private String debug = "";

    public Autopilot(Spacecraft ship, Universe universe) {
        this.ship = ship;
        this.universe = universe;
    }

    public String getStrategy() { return strategy; }

    public String getTelemetry() {
        if (!enabled) return "";
        String targetName = target != null
                ? target.name.toUpperCase(Locale.US)
                : "SELECTING...";
        String exe = strategy + (debug.length() > 0 ? " (" + debug + ")" : "");
        return "---- AUTOPILOT ENGAGED ----\n"
                + "TGT: " + targetName + "\n"
                + "EXE: " + exe;
    }

    @Override public void update(Simulator sim, float dt) {
        if (!enabled) return;
        if (sim.now < nextStrategyTime) return;

        String currentStrategy = strategy;

        if (ship.landing != null) {
            if (target != null) {
                strategy = "LANDED";
                debug = "";
                target = null;
                landingAltitude = 0f;
                nextStrategyTime = sim.now + SIGHTSEEING_TIME;
            } else {
                ship.thrust = Vec2.makeWithAngleMag(ship.angle, 1f);
                strategy = "LAUNCHING";
                debug = "";
                nextStrategyTime = sim.now + LAUNCH_THRUST_TIME;
            }
        } else {
            if (target == null) {
                List<Planet> sorted = new ArrayList<Planet>(universe.planets);
                Collections.sort(sorted, new Comparator<Planet>() {
                    @Override public int compare(Planet a, Planet b) {
                        return Float.compare(a.pos.sub(ship.pos).mag(), b.pos.sub(ship.pos).mag());
                    }
                });
                target = null;
                for (Planet p : sorted) {
                    if (!p.explored) {
                        target = p;
                        break;
                    }
                }
                brakingDistance = 0f;
                if (target == null && !universe.planets.isEmpty()) {
                    target = universe.planets.get(
                            (int) (Math.random() * universe.planets.size()));
                }
            }

            if (target != null) {
                Vec2 targetVector = target.pos.sub(ship.pos);
                float altitude = targetVector.mag() - target.radius;
                landingAltitude = Math.min(target.radius, 100f);

                Vec2 relativeV = ship.velocity.sub(target.velocity);
                float projection = relativeV.dot(targetVector.div(targetVector.mag()));
                float projectionSign = projection > 0f ? 1f : (projection < 0f ? -1f : 0f);
                float relativeSpeed = relativeV.mag() * projectionSign;
                float timeToTarget = relativeSpeed != 0f ? altitude / relativeSpeed : 1000f;

                float newBrakingDistance = BRAKING_TIME
                        * (relativeSpeed > 0f ? relativeSpeed : Universe.MAIN_ENGINE_ACCEL);
                brakingDistance = expSmooth(brakingDistance, newBrakingDistance, sim.dt, 5f);

                leadingPos = target.pos.add(Vec2.makeWithAngleMag(
                        target.velocity.angle(),
                        Math.min(altitude / 2f, target.velocity.mag())));
                leadingVector = leadingPos.sub(ship.pos);

                if (altitude < landingAltitude) {
                    strategy = "LANDING";
                    ship.angle = ship.pos.sub(target.pos).angle();
                    ship.thrust = Vec2.ZERO;
                } else if (relativeSpeed < 0f || altitude > brakingDistance) {
                    strategy = "CHASING";
                    ship.angle = leadingVector.angle();
                    ship.thrust = Vec2.makeWithAngleMag(ship.angle, 1f);
                } else {
                    strategy = "APPROACHING";
                    ship.angle = ship.velocity.mul(-1f).angle();
                    float decel = relativeSpeed / timeToTarget;
                    float decelThrust = decel / Universe.MAIN_ENGINE_ACCEL * 0.9f;
                    ship.thrust = Vec2.makeWithAngleMag(ship.angle, decelThrust);
                }
                debug = String.format(Locale.US, "DV=%.0f D=%.0f T%+.1f",
                        relativeSpeed, altitude, timeToTarget);
            }

            if (!strategy.equals(currentStrategy)) {
                nextStrategyTime = sim.now + STRATEGY_MIN_TIME;
            }
        }
    }

    @Override public void postUpdate(Simulator sim, float dt) {
        // no-op
    }

    private static float expSmooth(float current, float target, float dt, float speed) {
        return current + (target - current) * (1f - (float) Math.exp(-dt * speed));
    }
}
