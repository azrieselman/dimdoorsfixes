package dev.tyty.dimdoorsfixes.mixin.iris;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.tyty.dimdoorsfixes.client.FixesClientConfig;
import dev.tyty.dimdoorsfixes.compat.iris.IrisMaterials;
import dev.tyty.dimdoorsfixes.compat.iris.ShaderPortal;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import org.dimdev.dimdoors.api.client.DimensionalPortalRenderer;
import org.dimdev.dimdoors.api.client.Transformer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Upstream issue #486: portal surfaces are far too bright or badly textured with shaders on.
 *
 * <p>Cause: with a pack loaded, the portal is drawn with a render type and vertex data the pack cannot interpret, and
 * with the id of the door instead of a portal.
 *
 * <p>Suggested change: when {@code IrisApi.isShaderPackInUse()}, draw like {@link ShaderPortal}, and ask packs to map
 * {@code dimdoors:dimensional_portal} in {@code block.properties}.
 */
@Mixin(DimensionalPortalRenderer.class)
abstract class DimensionalPortalRendererMixin {
    @Inject(method = "renderModelWithPortalShader", at = @At("HEAD"), cancellable = true)
    private static void dimdoorsfixes$drawForShaderPack(ModelPart model, PoseStack pose, MultiBufferSource buffers, Transformer transformer,
            float tickDelta, int light, int overlay, CallbackInfo ci) {
        if (!IrisMaterials.isPackInUse() || !FixesClientConfig.on(FixesClientConfig.PORTAL_MATERIAL)) {
            return;
        }
        ci.cancel();
        transformer.transform(pose);
        if (IrisMaterials.isRenderingLevel()) {
            ShaderPortal.draw(model, pose, buffers, light, overlay);
        } else {
            model.render(pose, buffers.getBuffer(DimensionalPortalRenderer.RENDER_LAYER), light, overlay);
        }
    }
}
