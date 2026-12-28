package dev.tyty.dimdoorsfixes.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.tyty.dimdoorsfixes.FixesConfig;
import dev.tyty.dimdoorsfixes.WeightedChoice;
import java.util.Map;
import org.dimdev.dimdoors.api.util.math.MathUtil;
import org.spongepowered.asm.mixin.Mixin;

/**
 * {@code weightedRandom} adds up float weights in an {@code int}, which drops their fractions. Off by default,
 * because the rounding is what makes most doors create a new dungeon instead of joining an existing rift.
 *
 * <p>Suggested change: make {@code totalWeight} a float, then rebalance {@code newRiftWeight}.
 */
@Mixin(MathUtil.class)
abstract class MathUtilMixin {
    @WrapMethod(method = "weightedRandom")
    private static <T> T dimdoorsfixes$exactWeights(Map<T, Float> weights, Operation<T> original) {
        return FixesConfig.on(FixesConfig.EXACT_LINK_WEIGHTS) ? WeightedChoice.pick(weights, Math.random()) : original.call(weights);
    }
}
