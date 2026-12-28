package dev.tyty.dimdoorsfixes;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.LinkedHashMap;
import org.junit.jupiter.api.Test;

class WeightedChoiceTest {
    @Test
    void weightsBelowOneStillCount() {
        var weights = new LinkedHashMap<String, Float>();
        weights.put("new", 0.5F);
        weights.put("existing", 0.25F);
        assertEquals("new", WeightedChoice.pick(weights, 0));
        assertEquals("new", WeightedChoice.pick(weights, 0.66));
        assertEquals("existing", WeightedChoice.pick(weights, 0.67));
        assertEquals("existing", WeightedChoice.pick(weights, 0.9999999));
    }
}
