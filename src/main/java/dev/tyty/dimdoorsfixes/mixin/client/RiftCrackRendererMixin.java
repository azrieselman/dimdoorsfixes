package dev.tyty.dimdoorsfixes.mixin.client;

import dev.tyty.dimdoorsfixes.client.FixesClientConfig;
import org.dimdev.dimdoors.client.RiftCrackRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Rift cracks use the normal (0, 0, 0). Shaders normalise it, which divides by zero and can show as black or glowing pixels.
 *
 * <p>Suggested change: {@code setNormal(0, 1, 0)}.
 */
@Mixin(RiftCrackRenderer.class)
abstract class RiftCrackRendererMixin {
    @ModifyArg(method = "renderPoint", index = 1, at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/vertex/VertexConsumer;setNormal(FFF)Lcom/mojang/blaze3d/vertex/VertexConsumer;"))
    private static float dimdoorsfixes$pointUp(float y) {
        return FixesClientConfig.on(FixesClientConfig.RIFT_NORMALS) ? 1 : y;
    }
}
