package dev.tyty.dimdoorsfixes.gametest;

import com.prefab.structures.base.BuildBlock;
import com.prefab.structures.base.PositionOffset;
import com.prefab.structures.base.Structure;
import com.prefab.structures.config.StructureConfiguration;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import org.dimdev.dimdoors.block.entity.EntranceRiftBlockEntity;
import org.dimdev.dimdoors.world.ModDimensions;

/** Kept apart so the other tests load without Prefab. */
final class PrefabChecks {
    private PrefabChecks() {
    }

    static void run(GameTestHelper helper) {
        ServerLevel level = ModDimensions.PUBLIC_POCKET_DIMENSION;
        BlockPos door = new BlockPos(101_000, 60, 100_000);
        FixesGameTests.placeDoor(level, door, "dimdoors_gold");
        helper.assertTrue(!build(helper, level, door), "Prefab was allowed to build on a door");
        helper.assertTrue(level.getBlockEntity(door) instanceof EntranceRiftBlockEntity, "Prefab removed the door");

        BlockPos free = door.offset(20, 0, 0);
        build(helper, level, free);
        helper.assertTrue(level.getBlockState(free).is(Blocks.STONE), "Prefab could not build in free space");
    }

    private static boolean build(GameTestHelper helper, ServerLevel level, BlockPos pos) {
        var block = new BuildBlock();
        block.setBlockDomain("minecraft");
        block.setBlockName("stone");
        block.setStartingPosition(new PositionOffset());
        var structure = new Structure();
        structure.getBlocks().add(block);
        var config = new StructureConfiguration();
        config.houseFacing = Direction.NORTH;
        config.pos = pos;
        return structure.BuildStructure(config, level, pos, helper.makeMockPlayer(GameType.CREATIVE));
    }
}
