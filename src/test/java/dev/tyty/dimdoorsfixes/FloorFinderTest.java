package dev.tyty.dimdoorsfixes;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class FloorFinderTest {
    @Test
    void findsTheFloorUnderAThickRoof() {
        // Roof at 20-22, room at 11-19, floor at 0-10.
        assertEquals(10, FloorFinder.below(22, 0, y -> y > 10 && y < 20));
    }

    @Test
    void reportsNoFloorUnderASolidWallOrOpenVoid() {
        assertEquals(FloorFinder.NONE, FloorFinder.below(22, 0, y -> false));
        assertEquals(FloorFinder.NONE, FloorFinder.below(22, 0, y -> y < 20));
    }
}
