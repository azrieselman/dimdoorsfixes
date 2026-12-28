package dev.tyty.dimdoorsfixes.mixin.rpg;

import com.rpgprefabhouses.placement.Drape;
import com.rpgprefabhouses.placement.PlacementMath;
import com.rpgprefabhouses.placement.PlacementRules;
import com.rpgprefabhouses.placement.PlacementValidator;
import com.rpgprefabhouses.placement.ValidationResult;
import com.rpgprefabhouses.structure.PrefabStructure;
import dev.tyty.dimdoorsfixes.PocketSpace;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import org.dimdev.dimdoors.world.pocket.type.Pocket;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Stops RPG Prefab Houses from building over dimensional doors, pocket walls, or past the edge of a pocket.
 * The preview runs the same check, so it turns invalid before the player commits.
 */
@Mixin(PlacementValidator.class)
abstract class PlacementValidatorMixin {
    @Shadow
    private static boolean writes(PrefabStructure structure, BlockPos origin, Rotation rotation, @Nullable Drape drape, BlockPos pos) {
        throw new AssertionError();
    }

    @Inject(method = "validate", at = @At("RETURN"))
    private static void dimdoorsfixes$protectPocket(Level level, PlacementRules rules, PrefabStructure structure, BlockPos origin,
            Rotation rotation, CallbackInfoReturnable<ValidationResult> cir) {
        ValidationResult result = cir.getReturnValue();
        if (!PocketSpace.shouldProtect(level) || !result.valid()) {
            return;
        }
        var box = PlacementMath.worldBox(structure, origin, rotation);
        Drape drape = result.drape();
        if (drape != null) {
            // Drape can move each column up or down by this much to follow the ground.
            box = box.inflatedBy(0, 16, 0);
        }
        // Pocket bounds are only known on the server. The client preview still checks doors and walls.
        Pocket<?, ?> pocket = PocketSpace.pocketAt(level, origin);
        for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            boolean outside = pocket != null && !pocket.isInBounds(pos);
            if (!outside && level.isEmptyBlock(pos)) {
                continue;
            }
            Component problem = PocketSpace.problemAt(level, pocket, pos);
            if (problem != null && writes(structure, origin, rotation, drape, pos)) {
                result.problem(problem);
                return;
            }
        }
    }
}
