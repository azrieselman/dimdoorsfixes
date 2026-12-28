package dev.tyty.dimdoorsfixes.mixin;

import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;
import org.dimdev.dimdoors.block.FabricBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * {@code canBeReplaced} assumes a player is placing the block. {@code BlockPlaceContext.getPlayer()} is null when a
 * falling block lands, so a falling block that settles inside fabric crashes the game. Swapping fabric for a held block
 * is a player action, so without a player the fabric stays and the falling block drops as an item.
 *
 * <p>Suggested change: start the method with {@code if (context.getPlayer() == null) return false;}.
 */
@Mixin(FabricBlock.class)
abstract class FabricBlockMixin {
    @Inject(method = "canBeReplaced", at = @At("HEAD"), cancellable = true)
    private void dimdoorsfixes$keepFabricWithoutPlayer(BlockState state, BlockPlaceContext context, CallbackInfoReturnable<Boolean> cir) {
        if (context.getPlayer() == null) {
            cir.setReturnValue(false);
        }
    }
}
