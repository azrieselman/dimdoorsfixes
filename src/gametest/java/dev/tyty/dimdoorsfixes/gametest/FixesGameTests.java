package dev.tyty.dimdoorsfixes.gametest;

import dev.tyty.dimdoorsfixes.DimDoorsFixes;
import dev.tyty.dimdoorsfixes.PocketSpace;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Rotations;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.dimdev.dimdoors.DimensionalDoors;
import org.dimdev.dimdoors.api.util.Location;
import org.dimdev.dimdoors.block.entity.DetachedRiftBlockEntity;
import org.dimdev.dimdoors.block.entity.EntranceRiftBlockEntity;
import org.dimdev.dimdoors.block.entity.RiftBlockEntity;
import org.dimdev.dimdoors.item.door.DimensionalDoorBlockItem;
import org.dimdev.dimdoors.pockets.PocketGenerator;
import org.dimdev.dimdoors.rift.registry.LinkProperties;
import org.dimdev.dimdoors.rift.targets.DungeonTarget;
import org.dimdev.dimdoors.rift.targets.EscapeTarget;
import org.dimdev.dimdoors.rift.targets.PrivatePocketTarget;
import org.dimdev.dimdoors.rift.targets.RiftReference;
import org.dimdev.dimdoors.rift.targets.VirtualTarget;
import org.dimdev.dimdoors.world.ModDimensions;
import org.dimdev.dimdoors.world.level.registry.DimensionalRegistry;
import org.dimdev.dimdoors.world.pocket.VirtualLocation;
import org.dimdev.dimdoors.world.pocket.type.Pocket;
import org.spongepowered.asm.mixin.MixinEnvironment;

@GameTestHolder(DimDoorsFixes.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FixesGameTests {
    private static final String EMPTY = "empty";
    private static final BlockPos FLOOR = new BlockPos(2, 1, 2);
    private static final BlockPos DOOR = FLOOR.above();

    /** Loads every class any mixin targets, so a fix that no longer matches its target fails here. */
    @GameTest(template = EMPTY)
    public static void everyMixinApplies(GameTestHelper helper) {
        MixinEnvironment.getCurrentEnvironment().audit();
        helper.succeed();
    }

    @GameTest(template = EMPTY, timeoutTicks = 1200)
    public static void newGoldDoorOpensDungeon(GameTestHelper helper) {
        EntranceRiftBlockEntity rift = placeDoor(helper.getLevel(), helper.absolutePos(DOOR), "dimdoors_gold");
        var item = (DimensionalDoorBlockItem) BuiltInRegistries.ITEM.get(id("item_ag_dim_dimdoors_gold_door"));
        item.setupRift(rift);
        rift.register();
        assertOpensDungeon(helper, rift);
    }

    @GameTest(template = EMPTY, timeoutTicks = 1200)
    public static void goldDoorPlacedBeforeTheFixOpensDungeon(GameTestHelper helper) {
        EntranceRiftBlockEntity rift = placeDoor(helper.getLevel(), helper.absolutePos(DOOR), "dimdoors_gold");
        rift.setDestination(DungeonTarget.builder().acceptedGroups(Set.of(0)).coordFactor(1).negativeDepthFactor(160)
                .positiveDepthFactor(10000).newRiftWeight(1).weightMaximum(100).noLink(false).noLinkBack(false)
                .dungeonGroup(goldGroup()).build());
        rift.setProperties(LinkProperties.builder().groups(0, 1).linksRemaining(1).build());
        rift.register();
        assertOpensDungeon(helper, rift);
    }

    /** Documents the upstream bug: if this fails, DimDoors has filled the gold group and the fix can go. */
    @GameTest(template = EMPTY, timeoutTicks = 1200)
    public static void upstreamGoldGroupIsEmptyRoom(GameTestHelper helper) {
        Pocket<?, ?> pocket = PocketGenerator.generateDungeonPocketV2(new VirtualLocation(Level.OVERWORLD, 5000, 5000, 1),
                VirtualTarget.NoneTarget.INSTANCE, LinkProperties.builder().groups(0, 1).linksRemaining(1).build(), goldGroup());
        int blocks = countDungeonBlocks(pocket);
        DimDoorsFixes.LOGGER.info("[test] upstream gold group pocket has {} furnishing blocks", blocks);
        helper.assertTrue(blocks == 0, "gold group pocket has " + blocks + " furnishing blocks");
        helper.succeed();
    }

    @GameTest(template = EMPTY, timeoutTicks = 1200)
    public static void privatePocketSurvivesLosingItsDoor(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var uuid = player.getUUID();
        var target = privateTarget(helper);
        ServerLevel personal = ModDimensions.PERSONAL_POCKET_DIMENSION;
        helper.assertTrue(enter(helper, target, player), "first visit failed");
        var pocket = DimensionalRegistry.getPrivateRegistry().getPrivatePocket(uuid);
        var entrance = DimensionalRegistry.getRiftRegistry().getPocketEntrance(pocket);
        BlockPos keepsake = pocket.getBox().getCenter();
        personal.setBlockAndUpdate(keepsake, Blocks.DIAMOND_BLOCK.defaultBlockState());

        // Same end state as the crash reports: the registry still lists the entrance, but no door is there.
        for (BlockPos pos : new BlockPos[] {entrance.getBlockPos().above(), entrance.getBlockPos()}) {
            personal.removeBlockEntity(pos);
            personal.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        if (!DimensionalRegistry.getRiftRegistry().isRiftAt(entrance)) {
            DimensionalRegistry.getRiftRegistry().addRift(entrance);
            DimensionalRegistry.getRiftRegistry().addPocketEntrance(pocket, entrance);
        }
        helper.assertTrue(enter(helper, target, player), "visit after losing the door failed");
        assertSamePocket(helper, uuid, pocket, keepsake);
        helper.assertTrue(!DimensionalRegistry.getRiftRegistry().getPocketEntrances(pocket).contains(entrance)
                || entrance.getBlockEntity() instanceof RiftBlockEntity, "the dead entrance is still registered");
        helper.succeed();
    }

    @GameTest(template = EMPTY, timeoutTicks = 1200)
    public static void privatePocketSurvivesAnEmptyRegistry(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var uuid = player.getUUID();
        var target = privateTarget(helper);
        ServerLevel personal = ModDimensions.PERSONAL_POCKET_DIMENSION;
        helper.assertTrue(enter(helper, target, player), "first visit failed");
        var pocket = DimensionalRegistry.getPrivateRegistry().getPrivatePocket(uuid);
        BlockPos keepsake = pocket.getBox().getCenter();
        personal.setBlockAndUpdate(keepsake, Blocks.DIAMOND_BLOCK.defaultBlockState());
        for (Location entrance : Set.copyOf(DimensionalRegistry.getRiftRegistry().getPocketEntrances(pocket))) {
            DimensionalRegistry.getRiftRegistry().removeRift(entrance);
        }
        DimensionalRegistry.getRiftRegistry().setLastPrivatePocketEntrance(uuid, null);
        helper.assertTrue(enter(helper, target, player), "visit with an empty registry failed");
        assertSamePocket(helper, uuid, pocket, keepsake);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void removingARiftUnlinksItsPartner(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos a = helper.absolutePos(new BlockPos(1, 2, 1));
        BlockPos b = helper.absolutePos(new BlockPos(3, 2, 3));
        EntranceRiftBlockEntity from = placeDoor(level, a, "dimdoors_gold");
        EntranceRiftBlockEntity to = placeDoor(level, b, "dimdoors_gold");
        to.register();
        from.setDestination(new RiftReference(Location.ofWorld(level, b)));
        from.register();
        helper.assertTrue(DimensionalRegistry.getRiftRegistry().getTargets(Location.ofWorld(level, a)).size() == 1, "the rifts were not linked");
        DimensionalRegistry.getRiftRegistry().removeRift(Location.ofWorld(level, b));
        helper.assertTrue(from.getDestination() == VirtualTarget.NoneTarget.INSTANCE, "still points at " + from.getDestination());
        helper.succeed();
    }

    /** The reported crash: a falling block settles in a space that fabric already fills. */
    @GameTest(template = EMPTY)
    public static void fallingBlockLandingInFabricDoesNotCrash(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(DOOR);
        var fabric = blackFabric().defaultBlockState();
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        FallingBlockEntity falling = FallingBlockEntity.fall(level, pos, fabric);
        level.setBlockAndUpdate(pos, fabric);
        for (int i = 0; i < 20 && !falling.isRemoved(); i++) {
            falling.tick();
        }
        helper.assertTrue(falling.isRemoved(), "the falling block never landed");
        helper.assertTrue(level.getBlockState(pos) == fabric, "the fabric was replaced");
        helper.assertItemEntityPresent(blackFabric().asItem(), DOOR, 2);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void playerCanStillSwapFabric(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(DOOR);
        var fabric = blackFabric().defaultBlockState();
        helper.getLevel().setBlockAndUpdate(pos, fabric);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var stone = new ItemStack(Items.STONE);
        player.setItemInHand(InteractionHand.MAIN_HAND, stone);
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        helper.assertTrue(fabric.canBeReplaced(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, stone, hit)), "stone no longer replaces fabric");
        helper.succeed();
    }

    /** Blows up a block of fabric. With Explosion Overhaul loaded this throws fabric around, as in the reported crash. */
    @GameTest(template = EMPTY, batch = "explosion", timeoutTicks = 400)
    public static void explosionInFabricDoesNotCrash(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = helper.absolutePos(DOOR).above(20);
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-6, -6, -6), center.offset(6, 2, 6))) {
            level.setBlock(pos, blackFabric().defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        AABB area = new AABB(center).inflate(40);
        for (int i = 0; i < 4; i++) {
            level.explode(null, center.getX() + 0.5, center.getY() + 0.5 - i, center.getZ() + 0.5, 4, Level.ExplosionInteraction.TNT);
        }
        int thrown = level.getEntitiesOfClass(FallingBlockEntity.class, area).size();
        DimDoorsFixes.LOGGER.info("[test] explosion threw {} falling blocks", thrown);
        helper.assertTrue(thrown > 0 == ModList.get().isLoaded("explosionoverhaul"), thrown + " falling blocks were thrown");
        helper.runAfterDelay(200, () -> {
            // Blocks that flew into chunks no player keeps active are paused, not stuck.
            helper.assertTrue(level.getEntitiesOfClass(FallingBlockEntity.class, area, block -> level.isPositionEntityTicking(block.blockPosition())).isEmpty(),
                    "some blocks never landed");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 1200)
    public static void playerWithoutBedCanLeaveLimbo(GameTestHelper helper) {
        var limbo = DimensionalDoors.getConfig().getLimboConfig();
        boolean before = limbo.tryPlayerBedSpawn;
        limbo.tryPlayerBedSpawn = true;
        try {
            var player = helper.makeMockServerPlayerInLevel();
            player.teleportTo(ModDimensions.LIMBO_DIMENSION, 0, 100, 0, 0, 0);
            helper.assertTrue(player.getRespawnPosition() == null, "the test player should have no spawn point");
            new EscapeTarget(true).receiveEntity(player, Vec3.ZERO, new Rotations(0, 0, 0), Vec3.ZERO, null);
            helper.assertTrue(player.level().dimension() == Level.OVERWORLD, "still in " + player.level().dimension().location());
            helper.succeed();
        } finally {
            limbo.tryPlayerBedSpawn = before;
        }
    }

    /** Upstream only. Checks whether a rift forgets its link when the block under its door is removed. */
    @GameTest(template = EMPTY)
    public static void doorThatLosesItsFloorKeepsItsLink(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(DOOR);
        EntranceRiftBlockEntity rift = placeDoor(level, pos, "dimdoors_gold");
        rift.setDestination(new EscapeTarget(true));
        rift.register();
        level.setBlockAndUpdate(pos.below(), Blocks.AIR.defaultBlockState());
        var now = level.getBlockEntity(pos);
        helper.assertTrue(now instanceof DetachedRiftBlockEntity, "left behind: " + level.getBlockState(pos) + " / " + now);
        helper.assertTrue(((RiftBlockEntity) now).getDestination() instanceof EscapeTarget, "the link was lost: " + ((RiftBlockEntity) now).getDestination());
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void helmetRecipeMakesAHelmet(GameTestHelper helper) {
        var recipe = helper.getLevel().getRecipeManager().byKey(id("garment_of_reality_helmet")).orElseThrow();
        var result = recipe.value().getResultItem(helper.getLevel().registryAccess());
        helper.assertTrue(BuiltInRegistries.ITEM.getKey(result.getItem()).getPath().equals("garment_of_reality_helmet"), "makes " + result);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void pocketRoofIsNotGroundAndDoorsAreProtected(GameTestHelper helper) {
        ServerLevel level = ModDimensions.PUBLIC_POCKET_DIMENSION;
        BlockPos base = new BlockPos(100_000, 60, 100_000);
        Block wall = BuiltInRegistries.BLOCK.get(id("black_ancient_fabric"));
        helper.assertTrue(wall != Blocks.AIR, "ancient fabric is missing");
        level.setBlockAndUpdate(base, Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(base.above(10), wall.defaultBlockState());
        placeDoor(level, base.offset(3, 1, 0), "dimdoors_gold");

        int height = level.getHeight(Heightmap.Types.WORLD_SURFACE, base.getX(), base.getZ());
        helper.assertTrue(height == base.getY() + 11, "the heightmap should see the roof, got " + height);
        int fixed = PocketSpace.heightBelowRoof(level, base.getX(), base.getZ(), height);
        helper.assertTrue(fixed == base.getY() + 1, "found the ground at " + fixed);

        helper.assertTrue(PocketSpace.isProtected(level, base.above(10)), "pocket walls must be protected");
        helper.assertTrue(PocketSpace.isProtected(level, base.offset(3, 1, 0)), "doors must be protected");
        helper.assertTrue(PocketSpace.isProtected(level, base.offset(3, 0, 0)), "the block under a door must be protected");
        helper.assertTrue(!PocketSpace.isProtected(level, base), "ordinary blocks must not be protected");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void prefabCannotReplaceADoorInAPocket(GameTestHelper helper) {
        if (ModList.get().isLoaded("prefab")) {
            PrefabChecks.run(helper);
        }
        helper.succeed();
    }

    static EntranceRiftBlockEntity placeDoor(ServerLevel level, BlockPos pos, String kind) {
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        var lower = BuiltInRegistries.BLOCK.get(id("block_ag_dim_" + kind + "_door")).defaultBlockState()
                .setValue(DoorBlock.FACING, Direction.NORTH);
        int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        level.setBlock(pos, lower, flags);
        level.setBlock(pos.above(), lower.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), flags);
        return (EntranceRiftBlockEntity) level.getBlockEntity(pos);
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("dimdoors", path);
    }

    private static ResourceKey<org.dimdev.dimdoors.pockets.virtual.VirtualPocket> goldGroup() {
        return ResourceKey.create(PocketGenerator.ALL_DUNGEONS.registryKey(), id("gold"));
    }

    private static void assertOpensDungeon(GameTestHelper helper, EntranceRiftBlockEntity rift) {
        Entity pig = helper.spawn(EntityType.PIG, new BlockPos(0, 2, 0));
        helper.assertTrue(rift.teleport(pig), "the door did not teleport");
        var targets = DimensionalRegistry.getRiftRegistry().getTargets(Location.ofWorld(helper.getLevel(), rift.getBlockPos()));
        helper.assertTrue(targets.size() == 1, "the door has " + targets.size() + " destinations");
        Location inside = targets.iterator().next();
        helper.assertTrue(ModDimensions.isDungeonDimension(inside.getWorldId()), "the door leads to " + inside.getWorldId().location());
        Pocket<?, ?> pocket = PocketSpace.pocketAt(inside.getWorld(), inside.getBlockPos());
        int blocks = countDungeonBlocks(pocket);
        DimDoorsFixes.LOGGER.info("[test] gold door opened a pocket with {} furnishing blocks", blocks);
        helper.assertTrue(blocks > 0, "the door opened an empty room");
        helper.succeed();
    }

    private static Block blackFabric() {
        return BuiltInRegistries.BLOCK.get(id("black_fabric"));
    }

    /** Blocks other than air, doors and black wall fabric. Some dungeons, such as lantredom_red, are only colored fabric. */
    private static int countDungeonBlocks(Pocket<?, ?> pocket) {
        ServerLevel level = DimensionalDoors.getWorld(pocket.getWorld());
        var box = pocket.getBox();
        int count = 0;
        for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            var state = level.getBlockState(pos);
            var name = BuiltInRegistries.BLOCK.getKey(state.getBlock());
            boolean coloredFabric = name.getPath().endsWith("_fabric") && !name.getPath().startsWith("black_");
            if (!state.isAir() && (!name.getNamespace().equals("dimdoors") || coloredFabric)) {
                count++;
            }
        }
        return count;
    }

    private static PrivatePocketTarget privateTarget(GameTestHelper helper) {
        PrivatePocketTarget target = PrivatePocketTarget.INSTANCE;
        target.setLocation(Location.ofWorld(helper.getLevel(), helper.absolutePos(DOOR)));
        return target;
    }

    /** Sends an owned snowball, because a fake player cannot receive the packets a real one gets on arrival. */
    private static boolean enter(GameTestHelper helper, PrivatePocketTarget target, Player player) {
        var snowball = new Snowball(helper.getLevel(), player);
        helper.getLevel().addFreshEntity(snowball);
        return target.receiveEntity(snowball, Vec3.ZERO, new Rotations(0, 0, 0), Vec3.ZERO, null);
    }

    private static void assertSamePocket(GameTestHelper helper, java.util.UUID owner, Pocket<?, ?> pocket, BlockPos keepsake) {
        var now = DimensionalRegistry.getPrivateRegistry().getPrivatePocket(owner);
        helper.assertTrue(now.getId() == pocket.getId(), "pocket " + pocket.getId() + " was replaced by " + now.getId());
        helper.assertTrue(ModDimensions.PERSONAL_POCKET_DIMENSION.getBlockState(keepsake).is(Blocks.DIAMOND_BLOCK), "a player's block was overwritten");
        var entrance = DimensionalRegistry.getRiftRegistry().getPocketEntrance(pocket);
        helper.assertTrue(entrance != null && entrance.getBlockEntity() instanceof RiftBlockEntity, "the recovered entrance is not a rift");
    }

    private FixesGameTests() {
    }
}
