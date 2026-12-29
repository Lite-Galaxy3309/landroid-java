package com.android.egg.landroid;

public class Body implements Entity {
    public String name;
    public Vec2 pos = Vec2.ZERO;
    public Vec2 opos = Vec2.ZERO;
    public Vec2 velocity = Vec2.ZERO;
    public float mass;
    public float angle;
    public float radius;
    public boolean collides = true;

    public Body() {
        this("Unknown");
    }

    public Body(String name) {
        this.name = name;
    }

    @Override public void update(Simulator sim, float dt) {
        if (dt <= 0f) return;
        Vec2 vscaled = velocity.mul(dt);
        opos = pos;
        pos = pos.add(vscaled);
    }

    @Override public void postUpdate(Simulator sim, float dt) {
        if (dt <= 0f) return;
        velocity = pos.sub(opos).div(dt);
    }

    /** Current angular velocity, as in AOSP Body.omega. */
    public float getOmega() { return angle - oangle; }
    public void setOmega(float value) { oangle = angle - value; }
    public float oangle;
}
