package dev.tyty.dimdoorsfixes.mixin.iris;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.tyty.dimdoorsfixes.compat.iris.ShaderDimensions;
import net.irisshaders.iris.uniforms.CommonUniforms;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Dungeons are almost black with shaders on.
 *
 * <p>Cause: pockets are lit by constant noon skylight. Shader packs make skylight faint in dimensions that have no sun.
 *
 * <p>Every pack brightens the scene by the standard {@code nightVision} value, so pockets report a little of it.
 *
 * <p>Suggested change: none in DimDoors. Packs that list the DimDoors dimensions can light them as they like.
 */
@Mixin(CommonUniforms.class)
abstract class CommonUniformsMixin {
    @ModifyReturnValue(method = "getNightVision", at = @At("RETURN"))
    private static float dimdoorsfixes$brightenPockets(float nightVision) {
        return Math.max(nightVision, ShaderDimensions.pocketBrightness());
    }
}