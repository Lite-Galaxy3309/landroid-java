package com.android.egg.landroid;

/** Weighted loot table. */
public final class RandomTable<T> {
    private final float[] weights;
    private final T[] values;
    private final float total;

    @SafeVarargs
    public RandomTable(Pair<Float, T>... pairs) {
        weights = new float[pairs.length];
        values = (T[]) new Object[pairs.length];
        float sum = 0f;
        for (int i = 0; i < pairs.length; i++) {
            weights[i] = pairs[i].first;
            values[i] = pairs[i].second;
            sum += weights[i];
        }
        total = sum;
    }

    public T roll(KotlinRandom rng) {
        float x = rng.nextFloatInRange(0f, total);
        for (int i = 0; i < weights.length; i++) {
            x -= weights[i];
            if (x < 0f) return values[i];
        }
        return values[values.length - 1];
    }

    public static final class Pair<A, B> {
        public final A first;
        public final B second;
        public Pair(A first, B second) {
            this.first = first;
            this.second = second;
        }
    }

    public static <A, B> Pair<A, B> pair(A a, B b) {
        return new Pair<A, B>(a, b);
    }
}
