package dev.tyty.dimdoorsfixes.mixin.rpg;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.tyty.dimdoorsfixes.PocketSpace;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * RPG Prefab Houses looks for the ground from the top of the world down, so inside a pocket it finds the roof and
 * reports impossible terrain. These two classes read the ground while previewing and placing a house.
 */
@Mixin(targets = {
        "com.rpgprefabhouses.placement.Drape",
        "com.rpgprefabhouses.placement.Split"
})
abstract class HeightLevelMixin {
    @WrapOperation(method = {"groundAt", "site"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;getHeight(Lnet/minecraft/world/level/levelgen/Heightmap$Types;II)I"))
    private static int dimdoorsfixes$ignoreRoof(Level level, Heightmap.Types type, int x, int z, Operation<Integer> original) {
        return PocketSpace.heightBelowRoof(level, x, z, original.call(level, type, x, z));
    }
}
