package dev.tyty.dimdoorsfixes;

import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import org.dimdev.dimdoors.DimensionalDoors;
import org.dimdev.dimdoors.api.rift.target.EntityTarget;
import org.dimdev.dimdoors.api.util.Location;
import org.dimdev.dimdoors.block.RiftProvider;
import org.dimdev.dimdoors.block.entity.EntranceRiftBlockEntity;
import org.dimdev.dimdoors.block.entity.RiftBlockEntity;
import org.dimdev.dimdoors.rift.targets.PrivatePocketExitTarget;
import org.dimdev.dimdoors.world.level.registry.DimensionalRegistry;
import org.dimdev.dimdoors.world.pocket.type.Pocket;
import org.jetbrains.annotations.Nullable;

/**
 * Finds a way back into a private pocket whose registered entrance no longer exists.
 *
 * <p>DimDoors remembers the entrance by position. When something removes that door without DimDoors noticing, the
 * registry keeps the old position and every later visit fails with "no valid entrance is registered". When the entry is
 * gone altogether, DimDoors instead creates a brand new pocket and the player loses access to the old one.
 */
public final class PrivatePocketRecovery {
    private static final ResourceLocation EXIT_DOOR =
            ResourceLocation.fromNamespaceAndPath("dimdoors", "block_ag_dim_dimdoors_quartz_door");

    private PrivatePocketRecovery() {
    }

    public static boolean isUsable(@Nullable Location entrance) {
        return entrance != null && entrance.getWorld() != null && entrance.getBlockEntity() instanceof EntityTarget;
    }

    /** Returns a working entrance, or null if the pocket has none and no room for one. */
    @Nullable
    public static Location recover(Pocket<?, ?> pocket) {
        ServerLevel level = DimensionalDoors.getWorld(pocket.getWorld());
        if (level == null) {
            return null;
        }
        Location found = findRegistered(pocket);
        if (found == null) {
            found = findUnregistered(pocket, level);
        }
        if (found == null) {
            found = placeDoor(pocket, level);
        }
        if (found != null) {
            forgetDeadEntrances(pocket);
            DimDoorsFixes.LOGGER.info("Recovered the entrance of private pocket {} at {}.", pocket.getId(), found.getBlockPos());
        }
        return found;
    }

    /** True when the pocket holds no blocks at all, so replacing it loses nothing. */
    public static boolean isEmpty(Pocket<?, ?> pocket) {
        ServerLevel level = DimensionalDoors.getWorld(pocket.getWorld());
        if (level == null) {
            return false;
        }
        var box = pocket.getBox();
        for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            if (!level.isEmptyBlock(pos)) {
                return false;
            }
        }
        return true;
    }

    @Nullable
    private static Location findRegistered(Pocket<?, ?> pocket) {
        for (Location entrance : DimensionalRegistry.getRiftRegistry().getPocketEntrances(pocket)) {
            if (isUsable(entrance)) {
                return entrance;
            }
        }
        return null;
    }

    /** A door or rift that exists in the pocket but is missing from the registry. Doors are preferred over loose rifts. */
    @Nullable
    private static Location findUnregistered(Pocket<?, ?> pocket, ServerLevel level) {
        RiftBlockEntity best = null;
        for (var blockEntity : pocket.getBlockEntities().values()) {
            if (blockEntity instanceof EntranceRiftBlockEntity door) {
                return register(pocket, level, door);
            }
            if (blockEntity instanceof RiftBlockEntity rift) {
                best = rift;
            }
        }
        return best == null ? null : register(pocket, level, best);
    }

    private static Location register(Pocket<?, ?> pocket, ServerLevel level, RiftBlockEntity rift) {
        Location location = Location.ofWorld(level, rift.getBlockPos());
        rift.register();
        var registry = DimensionalRegistry.getRiftRegistry();
        if (!registry.getPocketEntrances(pocket).contains(location)) {
            registry.addPocketEntrance(pocket, location);
        }
        return location;
    }

    /** Puts a quartz door in free space on solid ground, as close to the middle as possible. Never overwrites a block. */
    @Nullable
    private static Location placeDoor(Pocket<?, ?> pocket, ServerLevel level) {
        Block door = BuiltInRegistries.BLOCK.getOptional(EXIT_DOOR).orElse(null);
        if (!(door instanceof DoorBlock) || !(door instanceof RiftProvider<?> provider)) {
            return null;
        }
        var box = pocket.getBox();
        BlockPos center = box.getCenter();
        BlockPos best = null;
        Direction bestFacing = Direction.NORTH;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY() + 1, box.minZ(), box.maxX(), box.maxY() - 1, box.maxZ())) {
            double distance = pos.distSqr(center);
            if (distance >= bestDistance || !isFreeColumn(level, pos)
                    || !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) {
                continue;
            }
            for (Direction facing : new Direction[] {Direction.NORTH, Direction.EAST}) {
                if (isFreeColumn(level, pos.relative(facing)) && isFreeColumn(level, pos.relative(facing.getOpposite()))) {
                    best = pos.immutable();
                    bestFacing = facing;
                    bestDistance = distance;
                    break;
                }
            }
        }
        if (best == null) {
            return null;
        }
        BlockState lower = door.defaultBlockState().setValue(DoorBlock.FACING, bestFacing).setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER);
        // UPDATE_KNOWN_SHAPE stops the lower half from breaking before the upper half exists.
        int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        level.setBlock(best, lower, flags);
        level.setBlock(best.above(), lower.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), flags);
        RiftBlockEntity rift = provider.getRift(level, best, lower);
        if (rift == null) {
            return null;
        }
        rift.setDestination(PrivatePocketExitTarget.INSTANCE);
        return register(pocket, level, rift);
    }

    private static boolean isFreeColumn(ServerLevel level, BlockPos pos) {
        return level.isEmptyBlock(pos) && level.isEmptyBlock(pos.above());
    }

    /** Without this, the registry could hand out the dead position again on the next visit. */
    private static void forgetDeadEntrances(Pocket<?, ?> pocket) {
        var registry = DimensionalRegistry.getRiftRegistry();
        for (Location entrance : Set.copyOf(registry.getPocketEntrances(pocket))) {
            if (!isUsable(entrance)) {
                registry.removeRift(entrance);
            }
        }
    }
}
