package dev.tyty.dimdoorsfixes;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.dimdev.dimdoors.block.RiftProvider;
import org.dimdev.dimdoors.world.ModDimensions;
import org.dimdev.dimdoors.world.level.registry.DimensionalRegistry;
import org.dimdev.dimdoors.world.pocket.type.Pocket;
import org.jetbrains.annotations.Nullable;

/** Shared questions about the inside of a pocket, used by the structure mod fixes. */
public final class PocketSpace {
    private PocketSpace() {
    }

    public static boolean shouldProtect(Level level) {
        return ModDimensions.isPocketDimension(level) && FixesConfig.on(FixesConfig.PROTECT_POCKETS);
    }

    /** True for pocket walls, dimensional doors, rifts, and the block a dimensional door stands on. */
    public static boolean isProtected(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) {
            return false;
        }
        if (state.getDestroySpeed(level, pos) < 0 || state.getBlock() instanceof RiftProvider<?>) {
            return true;
        }
        var above = level.getBlockState(pos.above()).getBlock();
        return above instanceof DoorBlock && above instanceof RiftProvider<?>;
    }

    /** The pocket at a position, or null on the client and outside every pocket. */
    @Nullable
    public static Pocket<?, ?> pocketAt(Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel)) {
            return null;
        }
        var directory = DimensionalRegistry.peekPocketDirectory(level.dimension());
        return directory == null ? null : directory.getPocketAt(pos);
    }

    /**
     * Why a structure may not write to this position, or null if it may.
     *
     * @param pocket the pocket being built in; null skips the bounds check
     */
    @Nullable
    public static Component problemAt(Level level, @Nullable Pocket<?, ?> pocket, BlockPos pos) {
        if (pocket != null && !pocket.isInBounds(pos)) {
            return Component.translatable("dimdoorsfixes.structure.outside", pos.getX(), pos.getY(), pos.getZ());
        }
        if (isProtected(level, pos)) {
            return Component.translatable("dimdoorsfixes.structure.protected", pos.getX(), pos.getY(), pos.getZ());
        }
        return null;
    }

    /**
     * Heightmaps report the pocket roof as the surface. If the column's top block is a roof, returns the height of the
     * floor below it instead. Uses the heightmap convention: the first free block above the surface.
     */
    public static int heightBelowRoof(Level level, int x, int z, int height) {
        if (!ModDimensions.isPocketDimension(level) || !FixesConfig.on(FixesConfig.IGNORE_POCKET_ROOF)) {
            return height;
        }
        var pos = new BlockPos.MutableBlockPos(x, height - 1, z);
        BlockState top = level.getBlockState(pos);
        boolean roof = !top.isAir() && (top.getDestroySpeed(level, pos) < 0
                || top.getBlockHolder().is(key -> key.location().getNamespace().equals("dimdoors")));
        if (!roof) {
            return height;
        }
        int floor = FloorFinder.below(height - 1, level.getMinBuildHeight(), y -> level.getBlockState(pos.setY(y)).isAir());
        return floor == FloorFinder.NONE ? height : floor + 1;
    }
}
