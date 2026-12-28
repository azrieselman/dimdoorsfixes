package dev.tyty.dimdoorsfixes.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.tyty.dimdoorsfixes.FixesConfig;
import org.dimdev.dimdoors.rift.targets.RandomTarget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The elevation angle {@code theta} runs from 0 to pi, so its sine is never negative and links never lead to a
 * shallower depth. {@code negativeDepthFactor} is therefore unused. Off by default: with the shipped factors, half of
 * all new links would go up, usually to the overworld.
 *
 * <p>Suggested change: {@code theta} from -pi/2 to pi/2 and {@code phi} from 0 to 2 pi, then rebalance the factors.
 */
@Mixin(RandomTarget.class)
abstract class RandomTargetMixin {
    /** The second random number becomes theta after being multiplied by pi. */
    @ModifyExpressionValue(method = "receiveOther", at = @At(value = "INVOKE", target = "Ljava/lang/Math;random()D", ordinal = 1))
    private double dimdoorsfixes$fullElevation(double random) {
        return FixesConfig.on(FixesConfig.FULL_RANDOM_DIRECTION) ? random - 0.5 : random;
    }

    /** The third becomes phi. Doubling it covers the full circle, which theta used to do by flipping the sign. */
    @ModifyExpressionValue(method = "receiveOther", at = @At(value = "INVOKE", target = "Ljava/lang/Math;random()D", ordinal = 2))
    private double dimdoorsfixes$fullCircle(double random) {
        return FixesConfig.on(FixesConfig.FULL_RANDOM_DIRECTION) ? random * 2 : random;
    }
}
