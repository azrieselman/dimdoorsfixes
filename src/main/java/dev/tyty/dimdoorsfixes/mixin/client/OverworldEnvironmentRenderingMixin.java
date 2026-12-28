package dev.tyty.dimdoorsfixes.mixin.client;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.tyty.dimdoorsfixes.client.FixesClientConfig;
import net.minecraft.client.renderer.GameRenderer;
import org.dimdev.dimdoors.client.effect.sky.OverworldEnvironmentRendering;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * {@code renderSky} draws the sky with whichever shader happened to be active. That may be null or belong to another mod.
 *
 * <p>Suggested change: call {@code RenderSystem.setShader(GameRenderer::getPositionShader)} first, as vanilla does.
 */
@Mixin(OverworldEnvironmentRendering.class)
abstract class OverworldEnvironmentRenderingMixin {
    @Inject(method = "renderSky", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/systems/RenderSystem;getShader()Lnet/minecraft/client/renderer/ShaderInstance;"))
    private static void dimdoorsfixes$selectSkyShader(CallbackInfo ci) {
        if (FixesClientConfig.on(FixesClientConfig.POCKET_SKY_SHADER)) {
            RenderSystem.setShader(GameRenderer::getPositionShader);
        }
    }
}
