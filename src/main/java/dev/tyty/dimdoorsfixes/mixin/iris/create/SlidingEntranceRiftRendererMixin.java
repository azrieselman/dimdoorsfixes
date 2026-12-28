package dev.tyty.dimdoorsfixes.mixin.iris.create;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.tyty.dimdoorsfixes.compat.iris.IrisMaterials;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;

/**
 * The same fix as {@code EntranceRiftRendererMixin}, for DimDoors' Create sliding doors.
 */
@Mixin(targets = "org.dimdev.dimdoors.compat.create.SlidingEntranceRiftBlockEntityRenderer")
abstract class SlidingEntranceRiftRendererMixin {
    @WrapMethod(method = "renderBlockState")
    private void dimdoorsfixes$nameTheBlock(BlockState state, RandomSource random, PoseStack pose, MultiBufferSource buffers, int light,
            int overlay, Operation<Void> original) {
        IrisMaterials.drawAs(state, () -> original.call(state, random, pose, buffers, light, overlay));
    }
}
