package dev.tyty.dimdoorsfixes.mixin.iris;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.tyty.dimdoorsfixes.compat.iris.ShaderDimensions;
import java.util.Optional;
import net.irisshaders.iris.Iris;
import net.irisshaders.iris.shaderpack.ShaderPack;
import net.irisshaders.iris.shaderpack.materialmap.NamespacedId;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Upstream issue #486: shaders look wrong inside pockets.
 *
 * <p>Cause: shader packs keep a list of dimensions. Pockets are not on it, so packs treat them as the overworld and draw
 * a sun, sky light and fog that do not exist there.
 *
 * <p>Suggested change: this belongs in the shader packs ({@code dimension.properties}), not in DimDoors. Until packs add
 * it, we name a similar dimension the pack already supports.
 */
@Mixin(Iris.class)
abstract class IrisMixin {
    @Shadow
    public static Optional<ShaderPack> getCurrentPack() {
        throw new AssertionError();
    }

    @ModifyReturnValue(method = "getCurrentDimension", at = @At("RETURN"))
    private static NamespacedId dimdoorsfixes$mapPockets(NamespacedId dimension) {
        ShaderPack pack = getCurrentPack().orElse(null);
        return pack == null ? dimension : ShaderDimensions.resolve(dimension, pack);
    }
}
