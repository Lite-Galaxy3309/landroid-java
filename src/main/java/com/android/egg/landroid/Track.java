package com.android.egg.landroid;

import java.util.ArrayDeque;

/** The ship's breadcrumb trail. */
public final class Track {
    public static final int TRACK_LENGTH = 10_000;
    public final ArrayDeque<Vec2> positions = new ArrayDeque<Vec2>(TRACK_LENGTH);
    public final ArrayDeque<Float> angles = new ArrayDeque<Float>(TRACK_LENGTH);

    public void add(float x, float y, float a) {
        if (positions.size() >= (TRACK_LENGTH - 1)) {
            positions.removeFirst();
            angles.removeFirst();
            positions.removeFirst();
            angles.removeFirst();
        }
        positions.addLast(new Vec2(x, y));
        angles.addLast(a);
    }
}
