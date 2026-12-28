package dev.tyty.dimdoorsfixes;

import java.util.function.IntPredicate;

/** Finds the floor of a roofed room in one column. Kept free of Minecraft classes so it can be unit tested. */
final class FloorFinder {
    static final int NONE = Integer.MIN_VALUE;

    private FloorFinder() {
    }

    /** Goes down through the roof, then through the room, and returns the Y of the floor, or {@link #NONE}. */
    static int below(int roofY, int minY, IntPredicate isAir) {
        int y = roofY;
        while (y >= minY && !isAir.test(y)) {
            y--;
        }
        while (y >= minY && isAir.test(y)) {
            y--;
        }
        return y < minY ? NONE : y;
    }
}
