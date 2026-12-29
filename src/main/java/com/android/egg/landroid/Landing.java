package com.android.egg.landroid;

public final class Landing implements Constraint, Removable {
    public Spacecraft ship;
    public final Planet planet;
    public final float angle;
    public final String text;
    private final Fuse fuse;

    public Landing(Spacecraft ship, Planet planet, float angle, String text) {
        this(ship, planet, angle, text, new Fuse(Universe.LANDING_REMOVAL_TIME));
    }

    public Landing(Spacecraft ship, Planet planet, float angle, String text, Fuse fuse) {
        this.ship = ship;
        this.planet = planet;
        this.angle = angle;
        this.text = text;
        this.fuse = fuse;
    }

    @Override public void solve(Simulator sim, float dt) {
        if (ship != null) {
            Vec2 landingVector = Vec2.makeWithAngleMag(angle, ship.radius + planet.radius);
            Vec2 desiredPos = planet.pos.add(landingVector);
            ship.pos = ship.pos.mul(0.5f).add(desiredPos.mul(0.5f));
            ship.angle = angle;
        }
        fuse.update(dt);
    }

    @Override public boolean canBeRemoved() {
        return fuse.canBeRemoved();
    }
}
