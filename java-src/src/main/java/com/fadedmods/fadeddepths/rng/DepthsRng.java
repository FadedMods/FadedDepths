package com.fadedmods.fadeddepths.rng;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Deterministic arithmetic RNG. Same inputs always produce the same stream on
 * every JVM. Used for floor planning; never the engine ZombRand stream.
 */
public final class DepthsRng {
    private static final long GOLDEN = 0x9E3779B97F4A7C15L;
    private long state;
    private int draws;

    private DepthsRng(long state) {
        this.state = state == 0L ? GOLDEN : state;
    }

    public static long hash(Object... parts) {
        long h = 0xCBF29CE484222325L;
        for (Object part : parts) {
            h ^= mixComponent(part);
            h *= 0x100000001B3L;
            h = mix(h);
        }
        return mix(h);
    }

    public static DepthsRng stream(Object... parts) {
        return new DepthsRng(hash(parts));
    }

    public static DepthsRng fromState(long state) {
        return new DepthsRng(state);
    }

    public long nextLong() {
        draws++;
        state += GOLDEN;
        return mix(state);
    }

    public int nextInt() {
        return (int) (nextLong() >>> 33);
    }

    public int nextInt(int bound) {
        if (bound <= 1) {
            return 0;
        }
        long value = Integer.toUnsignedLong(nextInt());
        return (int) (value % bound);
    }

    public int nextInt(int lo, int hi) {
        if (hi <= lo) {
            return lo;
        }
        return lo + nextInt(hi - lo + 1);
    }

    public double nextDouble() {
        return (nextLong() >>> 11) * 0x1.0p-53;
    }

    public double range(double lo, double hi) {
        if (hi <= lo) {
            return lo;
        }
        return lo + nextDouble() * (hi - lo);
    }

    public boolean chance(double probability) {
        if (probability <= 0.0) {
            return false;
        }
        if (probability >= 1.0) {
            return true;
        }
        return nextDouble() < probability;
    }

    public boolean percent(int pct) {
        if (pct <= 0) {
            return false;
        }
        if (pct >= 100) {
            return true;
        }
        return nextInt(100) < pct;
    }

    public <T> T pick(List<T> list) {
        if (list == null || list.isEmpty()) {
            return null;
        }
        return list.get(nextInt(list.size()));
    }

    public <T> T pickWeighted(List<Weighted<T>> list) {
        if (list == null || list.isEmpty()) {
            return null;
        }
        int total = 0;
        for (Weighted<T> item : list) {
            if (item.weight > 0) {
                total += item.weight;
            }
        }
        if (total <= 0) {
            return null;
        }
        int roll = nextInt(total);
        int acc = 0;
        Weighted<T> last = null;
        for (Weighted<T> item : list) {
            if (item.weight <= 0) {
                continue;
            }
            acc += item.weight;
            last = item;
            if (roll < acc) {
                return item.value;
            }
        }
        return last == null ? null : last.value;
    }

    public String pickWeightedMap(Map<String, Integer> weights) {
        if (weights == null || weights.isEmpty()) {
            return null;
        }
        List<String> keys = new ArrayList<>();
        int total = 0;
        for (Map.Entry<String, Integer> entry : weights.entrySet()) {
            if (entry.getValue() != null && entry.getValue() > 0) {
                keys.add(entry.getKey());
                total += entry.getValue();
            }
        }
        if (total <= 0) {
            return null;
        }
        Collections.sort(keys);
        int roll = nextInt(total);
        int acc = 0;
        String last = null;
        for (String key : keys) {
            acc += weights.get(key);
            last = key;
            if (roll < acc) {
                return key;
            }
        }
        return last;
    }

    public <T> List<T> shuffledCopy(List<T> list) {
        List<T> copy = new ArrayList<>(list);
        shuffleInPlace(copy);
        return copy;
    }

    public <T> void shuffleInPlace(List<T> list) {
        for (int i = list.size() - 1; i >= 1; i--) {
            int j = nextInt(i + 1);
            Collections.swap(list, j, i);
        }
    }

    public int draws() {
        return draws;
    }

    public long state() {
        return state;
    }

    public static final class Weighted<T> {
        public final T value;
        public final int weight;

        public Weighted(T value, int weight) {
            this.value = value;
            this.weight = weight;
        }
    }

    public static Comparator<String> stableKey() {
        return String::compareTo;
    }

    private static long mixComponent(Object part) {
        if (part == null) {
            return 0L;
        }
        if (part instanceof Number number) {
            return mix(number.longValue());
        }
        byte[] bytes = String.valueOf(part).getBytes(StandardCharsets.UTF_8);
        long h = 5381L;
        for (byte value : bytes) {
            h = (h * 33L) + (value & 0xFF);
        }
        return mix(h);
    }

    private static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
}
