package dev.tyty.dimdoorsfixes.mixin.iris.dh;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.tyty.dimdoorsfixes.compat.iris.DistantDepth;
import net.irisshaders.iris.compat.dh.DHCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Outlines of distant terrain appear around a pocket with shaders on.
 *
 * <p>Cause: when Distant Horizons is told to ignore a dimension, it skips its solid pass, which is what clears its depth
 * texture. Its transparent pass still runs, and Iris attaches and copies the old texture there. The shader pack then
 * draws the last view of the dimension the player came from.
 *
 * <p>Suggested change: none in DimDoors. Distant Horizons should skip both passes, and Iris should report empty depth
 * while Distant Horizons is not drawing.
 */
@Mixin(DHCompat.class)
abstract class DHCompatMixin {
    @ModifyReturnValue(method = {"getDepthTex", "getDepthTexNoTranslucent"}, at = @At("RETURN"))
    private int dimdoorsfixes$emptyWhenNotDrawn(int depthTexture) {
        return DistantDepth.currentOrEmpty(depthTexture);
    }
}
