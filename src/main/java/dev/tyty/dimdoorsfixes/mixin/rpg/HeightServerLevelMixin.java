package dev.tyty.dimdoorsfixes.mixin.rpg;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.tyty.dimdoorsfixes.PocketSpace;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The server-side half of {@link HeightLevelMixin}: site markers, the place command and house extensions.
 */
@Mixin(targets = {
        "com.rpgprefabhouses.site.BuildingSites",
        "com.rpgprefabhouses.command.PrefabHouseCommand",
        "com.rpgprefabhouses.expansion.ExpansionPlanner"
})
abstract class HeightServerLevelMixin {
    @WrapOperation(method = {"markerPos", "spot", "score"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerLevel;getHeight(Lnet/minecraft/world/level/levelgen/Heightmap$Types;II)I"))
    private static int dimdoorsfixes$ignoreRoof(ServerLevel level, Heightmap.Types type, int x, int z, Operation<Integer> original) {
        return PocketSpace.heightBelowRoof(level, x, z, original.call(level, type, x, z));
    }
}
