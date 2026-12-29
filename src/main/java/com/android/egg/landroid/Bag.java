package com.android.egg.landroid;

import java.util.ArrayList;
import java.util.List;

/** A bag of stones; pulled items are not replaced until the bag is exhausted. */
public final class Bag<T> {
    private final List<T> remaining;
    private int next;

    public Bag(T[] items) {
        remaining = new ArrayList<T>(items.length);
        for (T item : items) remaining.add(item);
        next = remaining.size();
    }

    public T pull(KotlinRandom rng) {
        if (next >= remaining.size()) {
            rng.shuffle(remaining);
            next = 0;
        }
        return remaining.get(next++);
    }
}
