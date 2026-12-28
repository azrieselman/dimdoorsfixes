package dev.tyty.dimdoorsfixes;

import java.util.Map;

/** Weighted random choice without integer rounding. Kept free of Minecraft classes so it can be unit tested. */
public final class WeightedChoice {
    private WeightedChoice() {
    }

    /** @param roll a random number from 0 (inclusive) to 1 (exclusive) */
    public static <T> T pick(Map<T, Float> weights, double roll) {
        double total = 0;
        for (float weight : weights.values()) {
            total += weight;
        }
        double left = roll * total;
        T last = null;
        for (Map.Entry<T, Float> entry : weights.entrySet()) {
            left -= entry.getValue();
            last = entry.getKey();
            if (left < 0) {
                return last;
            }
        }
        return last;
    }
}
