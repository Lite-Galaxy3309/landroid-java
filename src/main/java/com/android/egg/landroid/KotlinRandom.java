package com.android.egg.landroid;

import java.util.List;

/**
 * Exact Java port of Kotlin's seeded XorWowRandom and the subset of kotlin.random.Random
 * used by the Android Easter egg. Verified against kotlin-stdlib 1.9.24 / 2.1.0.
 */
public final class KotlinRandom {
    private int x;
    private int y;
    private int z;
    private int w;
    private int v;
    private int addend;

    public KotlinRandom(long seed) {
        this((int) seed, (int) (seed >> 32));
    }

    public KotlinRandom(int seed1, int seed2) {
        x = seed1;
        y = seed2;
        z = 0;
        w = 0;
        v = ~seed1;
        addend = (seed1 << 10) ^ (seed2 >>> 4);
        if ((x | y | z | w | v) == 0) {
            throw new IllegalArgumentException("Initial state must have at least one non-zero element.");
        }
        for (int i = 0; i < 64; i++) nextInt();
    }

    public int nextInt() {
        int t = x;
        t ^= (t >>> 2);
        x = y;
        y = z;
        z = w;
        int v0 = v;
        w = v0;
        t = (t ^ (t << 1)) ^ v0 ^ (v0 << 4);
        v = t;
        addend += 362437;
        return t + addend;
    }

    public int nextBits(int bitCount) {
        return (nextInt() >>> (32 - bitCount)) & ((-bitCount) >> 31);
    }

    public int nextInt(int until) {
        if (until <= 0) throw new IllegalArgumentException("Random range is empty: [0, " + until + ").");
        if ((until & -until) == until) {
            int bitCount = 31 - Integer.numberOfLeadingZeros(until);
            return nextBits(bitCount);
        }
        int v;
        int bits;
        do {
            bits = nextInt() >>> 1;
            v = bits % until;
        } while (bits - v + (until - 1) < 0);
        return v;
    }

    public int nextInt(int from, int until) {
        if (until <= from) throw new IllegalArgumentException("Random range is empty.");
        int n = until - from;
        if (n > 0) {
            return from + nextInt(n);
        }
        while (true) {
            int rnd = nextInt();
            if (rnd >= from && rnd < until) return rnd;
        }
    }

    public float nextFloat() {
        return nextBits(24) / (float) (1 << 24);
    }

    public float nextFloatInRange(float from, float until) {
        return from + ((until - from) * nextFloat());
    }

    /** Exact kotlin.collections.shuffle(List, Random) order. */
    public <T> void shuffle(List<T> list) {
        for (int i = list.size() - 1; i >= 1; i--) {
            int j = nextInt(i + 1);
            T tmp = list.get(i);
            list.set(i, list.get(j));
            list.set(j, tmp);
        }
    }
}
