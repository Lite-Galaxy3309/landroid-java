package com.android.egg.landroid;

public final class Fuse implements Removable {
    public float lifetime;

    public Fuse(float lifetime) {
        this.lifetime = lifetime;
    }

    public void update(float dt) {
        lifetime -= dt;
    }

    @Override public boolean canBeRemoved() {
        return lifetime < 0f;
    }
}
