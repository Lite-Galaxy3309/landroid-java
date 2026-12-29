package com.android.egg.landroid;

import java.util.ArrayList;
import java.util.List;

/** Position-based-dynamics simulator, ported from AOSP Physics.kt. */
public class Simulator {
    public static final float TIME_SCALE = 1f;
    public static final float MAX_VALID_DT = 1f;

    private long wallClockNanos;
    public float now;
    public float dt;
    public final long randomSeed;
    public final KotlinRandom rng;
    public final List<Entity> entities = new ArrayList<Entity>();
    public final List<Constraint> constraints = new ArrayList<Constraint>();
    private Runnable stepListener;

    public Simulator(long randomSeed) {
        this.randomSeed = randomSeed;
        this.rng = new KotlinRandom(randomSeed);
    }

    public void add(Entity e) { entities.add(e); }
    public boolean remove(Entity e) { return entities.remove(e); }
    public void add(Constraint c) { constraints.add(c); }
    public boolean remove(Constraint c) { return constraints.remove(c); }

    public void setStepListener(Runnable listener) { this.stepListener = listener; }

    public void updateAll(float dt, List<Entity> list) {
        for (Entity e : list) e.update(this, dt);
    }

    public void solveAll(float dt, List<Constraint> list) {
        for (Constraint c : list) c.solve(this, dt);
    }

    public void postUpdateAll(float dt, List<Entity> list) {
        for (Entity e : list) e.postUpdate(this, dt);
    }

    public void step(long nanos) {
        boolean firstFrame = wallClockNanos == 0L;
        dt = (nanos - wallClockNanos) / 1_000_000_000f * TIME_SCALE;
        wallClockNanos = nanos;

        if (firstFrame || dt > MAX_VALID_DT) return;
        now += dt;

        List<Entity> localEntities = new ArrayList<Entity>(entities);
        List<Constraint> localConstraints = new ArrayList<Constraint>(constraints);

        updateAll(dt, localEntities);
        solveAll(dt, localConstraints);
        postUpdateAll(dt, localEntities);

        if (stepListener != null) stepListener.run();
    }
}
