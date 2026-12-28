package dev.tyty.dimdoorsfixes.mixin.prefab;

import com.prefab.structures.base.BuildBlock;
import com.prefab.structures.base.BuildClear;
import com.prefab.structures.base.Structure;
import com.prefab.structures.config.StructureConfiguration;
import dev.tyty.dimdoorsfixes.PocketSpace;
import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import org.dimdev.dimdoors.world.pocket.type.Pocket;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Prefab checks only its clear box for unbreakable blocks. A structure can therefore replace the dimensional door the
 * player came in through, or build through the pocket wall. This checks every block it is about to write first.
 */
@Mixin(Structure.class)
abstract class StructureMixin {
    @Shadow
    public abstract BuildClear getClearSpace();

    @Shadow
    public abstract ArrayList<BuildBlock> getBlocks();

    @Inject(method = "BuildStructure", at = @At("HEAD"), cancellable = true)
    private void dimdoorsfixes$protectPocket(StructureConfiguration config, ServerLevel level, BlockPos origin, Player player,
            CallbackInfoReturnable<Boolean> cir) {
        if (!PocketSpace.shouldProtect(level)) {
            return;
        }
        Component problem = this.dimdoorsfixes$findProblem(config, level, origin);
        if (problem != null) {
            player.sendSystemMessage(problem);
            cir.setReturnValue(false);
        }
    }

    @Unique
    @Nullable
    private Component dimdoorsfixes$findProblem(StructureConfiguration config, ServerLevel level, BlockPos origin) {
        Pocket<?, ?> pocket = PocketSpace.pocketAt(level, origin);
        var shape = this.getClearSpace().getShape();
        Direction facing = config.houseFacing;

        // The same corner arithmetic as Structure.BuildStructure. An empty shape clears nothing.
        if (shape.getWidth() > 0 && shape.getLength() > 0) {
            BlockPos start = this.getClearSpace().getStartingPosition().getRelativePosition(origin, shape.getDirection(), facing);
            BlockPos end = start.relative(facing.getCounterClockWise(), shape.getWidth() - 1)
                    .relative(facing.getOpposite(), shape.getLength() - 1)
                    .above(shape.getHeight());
            for (BlockPos pos : BlockPos.betweenClosed(start, end)) {
                // Clearing air outside the pocket is harmless, so only existing blocks matter here.
                Component problem = level.isEmptyBlock(pos) ? null : PocketSpace.problemAt(level, pocket, pos);
                if (problem != null) {
                    return problem;
                }
            }
        }
        for (BuildBlock block : this.getBlocks()) {
            for (BuildBlock part = block; part != null; part = part.getSubBlock()) {
                BlockPos pos = part.getStartingPosition().getRelativePosition(origin, shape.getDirection(), facing);
                Component problem = PocketSpace.problemAt(level, pocket, pos);
                if (problem != null) {
                    return problem;
                }
            }
        }
        return null;
    }
}
