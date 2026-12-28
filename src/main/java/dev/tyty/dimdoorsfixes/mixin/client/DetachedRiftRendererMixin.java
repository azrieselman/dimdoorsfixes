package dev.tyty.dimdoorsfixes.mixin.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.tyty.dimdoorsfixes.client.FixesClientConfig;
import org.dimdev.dimdoors.block.entity.DetachedRiftBlockEntity;
import org.dimdev.dimdoors.client.DetachedRiftBlockEntityRenderer;
import org.spongepowered.asm.mixin.Mixin;

/**
 * The rift core turns a little on every rendered frame, so it spins faster at a higher frame rate, and faster still
 * when a shader pack also draws it into the shadow map.
 *
 * <p>Suggested change: work the angle out from the game time.
 */
@Mixin(DetachedRiftBlockEntityRenderer.class)
abstract class DetachedRiftRendererMixin {
    @WrapMethod(method = "nextAngle")
    private double dimdoorsfixes$angleFromTime(DetachedRiftBlockEntity rift, float tickDelta, Operation<Double> original) {
        if (rift.getLevel() == null || !FixesClientConfig.on(FixesClientConfig.STEADY_RIFT_SPIN)) {
            return original.call(rift, tickDelta);
        }
        // 5 degrees per tick is one full turn every 72 ticks. Wrapping there keeps the number small and precise.
        return (rift.getLevel().getGameTime() % 72 + tickDelta) * 5;
    }
}
