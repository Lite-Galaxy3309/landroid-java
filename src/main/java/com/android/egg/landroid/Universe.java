package com.android.egg.landroid;

import java.awt.Color;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** Port of AOSP Universe.kt (Android 15/16/17 landroid simulation). */
public class Universe extends Simulator {
    public static final float UNIVERSE_RANGE = 200_000f;
    public static final float[] NUM_PLANETS_RANGE = {1f, 10f};
    public static final float STAR_RADIUS_MIN = 1_000f;
    public static final float STAR_RADIUS_MAX = 8_000f;
    public static final float PLANET_RADIUS_MIN = 50f;
    public static final float PLANET_RADIUS_MAX = 2_000f;
    public static final float PLANET_ORBIT_MIN = STAR_RADIUS_MAX * 2f;
    public static final float PLANET_ORBIT_MAX = UNIVERSE_RANGE * 0.75f;

    public static final float GRAVITATION = 1e-2f;
    public static final float KEPLER_CONSTANT = 50f;
    public static final float PLANETARY_DENSITY = 2.5f;
    public static final float STELLAR_DENSITY = 0.5f;
    public static final float SPACECRAFT_MASS = 10f;
    public static final float CRAFT_SPEED_LIMIT = 5_000f;
    public static final float MAIN_ENGINE_ACCEL = 1000f;
    public static final float LAUNCH_MECO = 2f;
    public static final float LANDING_REMOVAL_TIME = 60f * 15f;
    public static final boolean SCALED_THRUST = true;

    public static final float PIf = (float) Math.PI;
    public static final float PI2f = (float) (2.0 * Math.PI);

    public Namer namer;
    public Planet latestDiscovery;
    public Star star;
    public Spacecraft ship;
    public final List<Planet> planets = new ArrayList<Planet>();
    public Body follow;
    public final Container ringfence = new Container(UNIVERSE_RANGE);

    public Universe(Namer namer, long randomSeed) {
        super(randomSeed);
        this.namer = namer;
    }

    public static float lerp(float start, float stop, float fraction) {
        return start + (stop - start) * fraction;
    }

    public void initRandom() {
        String systemName = namer.nameSystem(rng);
        star = new Star(StarClass.values()[rng.nextInt(StarClass.values().length)],
                rng.nextFloatInRange(STAR_RADIUS_MIN, STAR_RADIUS_MAX));
        star.name = systemName;

        int count = rng.nextInt(1, 11);
        for (int i = 0; i < count; i++) {
            float radius = rng.nextFloatInRange(PLANET_RADIUS_MIN, PLANET_RADIUS_MAX);
            float orbitRadius = lerp(PLANET_ORBIT_MIN, PLANET_ORBIT_MAX, rng.nextFloat());

            // Kepler's third law (float arithmetic, matching Kotlin's Float.pow/sqrt).
            float orbitCubed = (float) Math.pow(orbitRadius, 3f);
            float period = (float) Math.sqrt(orbitCubed / star.mass) * KEPLER_CONSTANT;
            float speed = 2f * PIf * orbitRadius / period;

            Planet p = new Planet(star.pos, radius,
                    star.pos.add(Vec2.makeWithAngleMag(rng.nextFloat() * PI2f, orbitRadius)),
                    speed, Palette.EIGENGRAU4);
            p.description = namer.describePlanet(rng);
            p.atmosphere = namer.describeAtmo(rng);
            p.flora = namer.describeLife(rng);
            p.fauna = namer.describeLife(rng);
            planets.add(p);
            add(p);
        }

        Collections.sort(planets, new Comparator<Planet>() {
            @Override public int compare(Planet a, Planet b) {
                return Float.compare(a.pos.distance(star.pos), b.pos.distance(star.pos));
            }
        });
        for (int i = 0; i < planets.size(); i++) {
            planets.get(i).name = systemName + " " + (i + 1);
        }
        add(star);

        ship = new Spacecraft();
        ship.pos = star.pos.add(Vec2.makeWithAngleMag(
                rng.nextFloat() * PI2f,
                rng.nextFloatInRange(PLANET_ORBIT_MIN, PLANET_ORBIT_MAX)));
        ship.angle = rng.nextFloat() * PI2f;
        add(ship);

        ringfence.add(ship);
        add(ringfence);
        follow = ship;
    }

    public void initTest() {
        star = new Star(StarClass.A, STAR_RADIUS_MAX);
        star.name = "TEST SYSTEM";
        for (int i = 0; i < 10; i++) {
            float frac = i / 9f;
            float radius = lerp(PLANET_RADIUS_MIN, PLANET_RADIUS_MAX, frac);
            float orbitRadius = lerp(PLANET_ORBIT_MIN, PLANET_ORBIT_MAX, frac);
            float orbitCubed = (float) Math.pow(orbitRadius, 3f);
            float period = (float) Math.sqrt(orbitCubed / star.mass) * KEPLER_CONSTANT;
            float speed = 2f * PIf * orbitRadius / period;
            Planet p = new Planet(star.pos, radius,
                    star.pos.add(Vec2.makeWithAngleMag(frac * PI2f, orbitRadius)),
                    speed, Palette.EIGENGRAU4);
            p.description = "TEST PLANET #" + (i + 1);
            p.atmosphere = "radius=" + radius;
            p.flora = "mass=" + p.mass;
            p.fauna = "speed=" + speed;
            planets.add(p);
            add(p);
        }
        Collections.sort(planets, new Comparator<Planet>() {
            @Override public int compare(Planet a, Planet b) {
                return Float.compare(a.pos.distance(star.pos), b.pos.distance(star.pos));
            }
        });
        for (int i = 0; i < planets.size(); i++) planets.get(i).name = "TEST SYSTEM " + (i + 1);
        add(star);

        ship = new Spacecraft();
        ship.pos = planets.get(planets.size() - 1).pos.add(
                new Vec2(planets.get(0).radius * 1.5f, 0f));
        ship.angle = 0f;
        add(ship);
        ringfence.add(ship);
        add(ringfence);
        follow = ship;
    }

    @Override public void updateAll(float dt, List<Entity> entities) {
        ship.transit = false;

        List<Planet> bodies = new ArrayList<Planet>(planets);
        bodies.add(star);
        for (Planet planet : bodies) {
            Vec2 vector = planet.pos.sub(ship.pos);
            float d = vector.mag();
            if (d < planet.radius) {
                if (planet instanceof Star) ship.transit = true;
            } else if (now > ship.launchClock + LAUNCH_MECO) {
                float force = GRAVITATION * (ship.mass * planet.mass) / (d * d);
                ship.velocity = ship.velocity.add(Vec2.makeWithAngleMag(vector.angle(), force).mul(dt));
            }
        }
        super.updateAll(dt, entities);
    }

    public Planet closestPlanet() {
        List<Planet> bodies = new ArrayList<Planet>(planets);
        bodies.add(star);
        Planet best = bodies.get(0);
        float bestDist = best.pos.sub(ship.pos).mag();
        for (int i = 1; i < bodies.size(); i++) {
            float d = bodies.get(i).pos.sub(ship.pos).mag();
            if (d < bestDist) {
                bestDist = d;
                best = bodies.get(i);
            }
        }
        return best;
    }

    @Override public void solveAll(float dt, List<Constraint> constraints) {
        if (ship.landing == null) {
            Planet planet = closestPlanet();
            if (planet.collides) {
                float d = ship.pos.sub(planet.pos).mag() - ship.radius - planet.radius;
                float a = ship.pos.sub(planet.pos).angle();
                if (d < 0) {
                    float aDiff = Math.abs(ship.angle - a);
                    if (aDiff < PIf / 4f) {
                        Landing landing = new Landing(ship, planet, a,
                                namer.describeActivity(rng, planet));
                        ship.landing = landing;
                        ship.velocity = planet.velocity;
                        add(landing);
                        planet.explored = true;
                        latestDiscovery = planet;
                    } else {
                        Vec2 impact = planet.pos.add(Vec2.makeWithAngleMag(a, planet.radius));
                        ship.pos = planet.pos.add(Vec2.makeWithAngleMag(
                                a, planet.radius + ship.radius - d));
                        for (int i = 0; i < 10; i++) {
                            Spark spark = new Spark(
                                    rng.nextFloatInRange(0.5f, 2f),
                                    Spark.Style.DOT, Color.WHITE, 1f);
                            spark.pos = impact.add(Vec2.makeWithAngleMag(
                                    rng.nextFloatInRange(0f, 2f * PIf),
                                    rng.nextFloatInRange(0.1f, 0.5f)));
                            spark.opos = spark.pos;
                            spark.velocity = ship.velocity.mul(0.8f).add(Vec2.makeWithAngleMag(
                                    rng.nextFloatInRange(0f, 2f * PIf),
                                    rng.nextFloatInRange(0.1f, 0.5f)));
                            add(spark);
                        }
                    }
                }
            }
        }
        super.solveAll(dt, constraints);
    }

    @Override public void postUpdateAll(float dt, List<Entity> entities) {
        super.postUpdateAll(dt, entities);
        List<Entity> removeEntities = new ArrayList<Entity>();
        for (Entity e : entities) {
            if (e instanceof Removable && ((Removable) e).canBeRemoved()) removeEntities.add(e);
        }
        for (Entity e : removeEntities) remove(e);

        List<Constraint> removeConstraints = new ArrayList<Constraint>();
        for (Constraint c : constraints) {
            if (c instanceof Removable && ((Removable) c).canBeRemoved()) removeConstraints.add(c);
        }
        for (Constraint c : removeConstraints) remove(c);
    }
}
