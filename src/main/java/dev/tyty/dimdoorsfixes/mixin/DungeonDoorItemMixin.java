package dev.tyty.dimdoorsfixes.mixin;

import dev.tyty.dimdoorsfixes.DungeonDoors;
import org.dimdev.dimdoors.block.entity.EntranceRiftBlockEntity;
import org.dimdev.dimdoors.item.door.DimensionalDoorItemRegistrar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Upstream issue #459: gold dimensional doors open an empty pocket instead of a dungeon.
 *
 * <p>Cause: the gold door's rift data asks for the pocket group {@code dimdoors:gold}, which holds only an empty void
 * room, not the dungeons.
 *
 * <p>Suggested change: point the gold door at {@code PocketGenerator.ALL_DUNGEONS}, or fill the gold group with dungeons.
 * Here the list of dungeon doors is also configurable.
 */
@Mixin(targets = {
        "org.dimdev.dimdoors.item.door.DimensionalDoorItemRegistrar$AutoGenDimensionalDoorBlockItem",
        "org.dimdev.dimdoors.item.door.DimensionalDoorItemRegistrar$AutoGenDimensionalDoorTrapDoorItem"
})
abstract class DungeonDoorItemMixin {
    @Inject(method = "setupRift", at = @At("HEAD"), cancellable = true)
    private void dimdoorsfixes$openDungeon(EntranceRiftBlockEntity rift, CallbackInfo ci) {
        var original = ((DimensionalDoorItemRegistrar.ChildItem) (Object) this).getOriginalItem();
        if (DungeonDoors.setUp(original, rift)) {
            ci.cancel();
        }
    }
}
