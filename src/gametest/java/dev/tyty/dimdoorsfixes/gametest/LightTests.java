package dev.tyty.dimdoorsfixes.gametest;

import dev.tyty.dimdoorsfixes.DimDoorsFixes;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.BundlePacket;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.network.protocol.game.ClientboundLightUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundLightUpdatePacketData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.DataLayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.dimdev.dimdoors.ModRegistryKeys;
import org.dimdev.dimdoors.pockets.PocketGenerationContext;
import org.dimdev.dimdoors.pockets.PocketGenerator;
import org.dimdev.dimdoors.rift.registry.LinkProperties;
import org.dimdev.dimdoors.rift.targets.VirtualTarget;
import org.dimdev.dimdoors.world.ModDimensions;
import org.dimdev.dimdoors.world.pocket.VirtualLocation;
import org.dimdev.dimdoors.world.pocket.type.Pocket;

/** Torches and lamps placed with a dungeon must light it. */
@GameTestHolder(DimDoorsFixes.MOD_ID)
@PrefixGameTestTemplate(false)
public final class LightTests {
    private static final int POCKETS = 20;

    /** A player arrives at once, so the chunks stay loaded. */
    @GameTest(template = "empty", batch = "light_loaded", timeoutTicks = 2400)
    public static void dungeonIsLitWhenPlayerArrives(GameTestHelper helper) {
        run(helper);
    }

    /**
     * What a player standing in the dungeon sees. The server sends light once, with the chunk, so light that is
     * finished later never reaches the player even though the server has it.
     */
    @GameTest(template = "empty", batch = "light_client", timeoutTicks = 4000)
    public static void playerReceivesDungeonLight(GameTestHelper helper) throws ReflectiveOperationException {
        var player = helper.makeMockServerPlayerInLevel();
        var field = Connection.class.getDeclaredField("channel");
        field.setAccessible(true);
        var channel = (EmbeddedChannel) field.get(player.connection.getConnection());
        visit(helper, player, channel, 0, new int[4]);
    }

    /** Light that changes on the server after the chunk was sent must still reach a player standing in the pocket. */
    @GameTest(template = "empty", batch = "light_late", timeoutTicks = 400)
    public static void lateLightReachesPlayer(GameTestHelper helper) throws ReflectiveOperationException {
        var player = helper.makeMockServerPlayerInLevel();
        var field = Connection.class.getDeclaredField("channel");
        field.setAccessible(true);
        var channel = (EmbeddedChannel) field.get(player.connection.getConnection());
        ServerLevel level = ModDimensions.DUNGEON_POCKET_DIMENSION;
        BlockPos center = generate(level, 900).getBox().getCenter();
        player.setNoGravity(true);
        arrive(player, level, center);
        for (int tick = 1; tick < 100; tick++) {
            helper.runAfterDelay(tick, () -> player.connection.chunkSender.onChunkBatchReceivedByClient(64));
        }
        helper.runAfterDelay(100, () -> {
            channel.outboundMessages().clear();
            // Flag 0 is how DimDoors places dungeon blocks: the player is not told, so only the light can arrive.
            level.setBlock(center, Blocks.GLOWSTONE.defaultBlockState(), 0);
        });
        helper.runAfterDelay(160, () -> {
            int light = lightAt(received(level, channel, new HashSet<>()), center);
            player.connection.disconnect(Component.literal("done"));
            helper.assertTrue(light == 15, "the player has light " + light + " at a glowstone block");
            helper.succeed();
        });
    }

    /** Totals: dark sources, sources received, pockets with a dark source, sources in chunks that never arrived. */
    private static void visit(GameTestHelper helper, ServerPlayer player, EmbeddedChannel channel, int i, int[] totals) {
        if (i == POCKETS) {
            DimDoorsFixes.LOGGER.info("[test] light received by player: {} of {} sources dark, in {} of {} pockets, {} sources not received", totals[0], totals[1], totals[2], POCKETS, totals[3]);
            player.connection.disconnect(Component.literal("done"));
            helper.assertTrue(totals[1] > 0 && totals[3] == 0, totals[3] + " light sources were never sent");
            helper.assertTrue(totals[0] == 0, totals[0] + " of " + totals[1] + " light sources are dark for the player");
            helper.succeed();
            return;
        }
        ServerLevel level = ModDimensions.DUNGEON_POCKET_DIMENSION;
        channel.outboundMessages().clear();
        Pocket<?, ?> pocket = generate(level, 1000 + i);
        BlockPos center = pocket.getBox().getCenter();
        player.setNoGravity(true);
        arrive(player, level, center);
        for (int tick = 1; tick < 100; tick++) {
            helper.runAfterDelay(tick, () -> player.connection.chunkSender.onChunkBatchReceivedByClient(64));
        }
        helper.runAfterDelay(100, () -> {
            Set<Long> chunks = new HashSet<>();
            Map<Long, byte[]> received = received(level, channel, chunks);
            int dark = 0;
            var box = pocket.getBox();
            for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
                var state = level.getBlockState(pos);
                int emission = state.getLightEmission(level, pos);
                boolean ours = state.getBlockHolder().is(key -> key.location().getNamespace().equals("minecraft"));
                if (emission > 1 && ours && !chunks.contains(ChunkPos.asLong(pos))) {
                    totals[3]++;
                } else if (emission > 1 && ours) {
                    totals[1]++;
                    if (lightAt(received, pos) < level.getBrightness(LightLayer.BLOCK, pos)) {
                        dark++;
                    }
                }
            }
            totals[0] += dark;
            totals[2] += dark > 0 ? 1 : 0;
            // Leave, so that every visit starts with a change of dimension, as it does through a door.
            arrive(player, helper.getLevel(), helper.absolutePos(BlockPos.ZERO));
            helper.runAfterDelay(20, () -> visit(helper, player, channel, i + 1, totals));
        });
    }

    /** The simulated client never confirms a teleport, so tell the server where the player is now. */
    private static void arrive(ServerPlayer player, ServerLevel level, BlockPos pos) {
        player.teleportTo(level, pos.getX(), pos.getY(), pos.getZ(), 0, 0);
        level.getChunkSource().move(player);
    }

    /** Replays the light packets the way a client does. */
    private static Map<Long, byte[]> received(ServerLevel level, EmbeddedChannel channel, Set<Long> chunks) {
        Map<Long, byte[]> light = new HashMap<>();
        for (Object message : channel.outboundMessages()) {
            read(level, light, chunks, message);
        }
        return light;
    }

    private static void read(ServerLevel level, Map<Long, byte[]> light, Set<Long> chunks, Object message) {
        if (message instanceof BundlePacket<?> bundle) {
            bundle.subPackets().forEach(packet -> read(level, light, chunks, packet));
        } else if (message instanceof ClientboundLevelChunkWithLightPacket chunk) {
            chunks.add(ChunkPos.asLong(chunk.getX(), chunk.getZ()));
            read(level, light, chunk.getX(), chunk.getZ(), chunk.getLightData());
        } else if (message instanceof ClientboundLightUpdatePacket update) {
            read(level, light, update.getX(), update.getZ(), update.getLightData());
        }
    }

    private static void read(ServerLevel level, Map<Long, byte[]> light, int x, int z, ClientboundLightUpdatePacketData data) {
        var updates = data.getBlockUpdates().iterator();
        for (int i = 0; i < level.getSectionsCount() + 2; i++) {
            long section = SectionPos.asLong(x, level.getMinSection() - 1 + i, z);
            if (data.getBlockYMask().get(i)) {
                light.put(section, updates.next());
            } else if (data.getEmptyBlockYMask().get(i)) {
                light.remove(section);
            }
        }
    }

    private static int lightAt(Map<Long, byte[]> light, BlockPos pos) {
        byte[] section = light.get(SectionPos.asLong(pos));
        return section == null ? 0 : new DataLayer(section).get(pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15);
    }

    private static void run(GameTestHelper helper) {
        ServerLevel level = ModDimensions.DUNGEON_POCKET_DIMENSION;
        List<Pocket<?, ?>> pockets = new ArrayList<>();
        for (int i = 0; i < POCKETS; i++) {
            Pocket<?, ?> pocket = generate(level, i);
            pockets.add(pocket);
            chunks(pocket).forEach(c -> level.getChunkSource().addRegionTicket(TicketType.FORCED, c, 3, c));
        }
        helper.runAfterDelay(400, () -> {
            int dark = 0;
            int sources = 0;
            int badPockets = 0;
            for (Pocket<?, ?> pocket : pockets) {
                int before = dark;
                var box = pocket.getBox();
                for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
                    int emission = level.getBlockState(pos).getLightEmission(level, pos);
                    if (emission > 1) {
                        sources++;
                        if (!lights(level, pos, emission)) {
                            dark++;
                        }
                    }
                }
                if (dark > before) {
                    badPockets++;
                }
            }
            DimDoorsFixes.LOGGER.info("[test] light on the server: {} of {} sources dark, in {} of {} pockets", dark, sources, badPockets, POCKETS);
            helper.assertTrue(sources > 0, "the dungeon has no light sources");
            helper.assertTrue(dark == 0, dark + " of " + sources + " light sources are dark");
            helper.succeed();
        });
    }

    private static boolean lights(ServerLevel level, BlockPos pos, int emission) {
        if (level.getBrightness(LightLayer.BLOCK, pos) < emission) {
            return false;
        }
        for (Direction side : Direction.values()) {
            BlockPos next = pos.relative(side);
            if (level.getBlockState(next).isAir() && level.getBrightness(LightLayer.BLOCK, next) < emission - 1) {
                return false;
            }
        }
        return true;
    }

    private static List<ChunkPos> chunks(Pocket<?, ?> pocket) {
        var box = pocket.getBox();
        return ChunkPos.rangeClosed(new ChunkPos(box.minX() >> 4, box.minZ() >> 4), new ChunkPos(box.maxX() >> 4, box.maxZ() >> 4)).toList();
    }

    static Pocket<?, ?> generate(ServerLevel level, int i) {
        var key = ResourceKey.create(ModRegistryKeys.POCKET_GENERATOR, ResourceLocation.fromNamespaceAndPath("dimdoors", "dungeon/mob_prison"));
        var generator = level.registryAccess().registryOrThrow(ModRegistryKeys.POCKET_GENERATOR).getOrThrow(key);
        var context = new PocketGenerationContext(level, new VirtualLocation(Level.OVERWORLD, 9000 + i * 100, 9000, 5),
                VirtualTarget.NoneTarget.INSTANCE, LinkProperties.builder().groups(0, 1).linksRemaining(1).build(), level.registryAccess());
        return generator.prepareAndPlacePocket(context);
    }

    private LightTests() {
    }
}
