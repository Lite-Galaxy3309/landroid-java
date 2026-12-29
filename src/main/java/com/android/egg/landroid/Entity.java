package com.android.egg.landroid;

public interface Entity {
    void update(Simulator sim, float dt);
    void postUpdate(Simulator sim, float dt);
}
