package dev.tyty.dimdoorsfixes.mixin.iris;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.tyty.dimdoorsfixes.compat.iris.IrisMaterials;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;

/**
 * The door around the portal is drawn as part of a block entity, so shader packs do not know it is, say, an iron door.
 *
 * <p>Suggested change: set Iris' current block entity id around {@code renderBlockState}, or bake the door into the chunk
 * mesh and draw only the portal from the block entity.
 */
@Mixin(targets = "org.dimdev.dimdoors.client.EntranceRiftBlockEntityRenderer")
abstract class EntranceRiftRendererMixin {
    @WrapMethod(method = "renderBlockState")
    private void dimdoorsfixes$nameTheBlock(BlockState state, RandomSource random, PoseStack pose, MultiBufferSource buffers, int light,
            int overlay, Operation<Void> original) {
        IrisMaterials.drawAs(state, () -> original.call(state, random, pose, buffers, light, overlay));
    }
}
