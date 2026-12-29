package dev.tyty.dimdoorsfixes.gametest;

import dev.tyty.dimdoorsfixes.DimDoorsFixes;
import dev.tyty.dimdoorsfixes.FixesConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.dimdev.dimdoors.world.ModDimensions;
import org.dimdev.dimdoors.world.pocket.type.Pocket;

/** With -PlightCheck=N, a real client visits N new dungeons and compares the light it has with the server's, then closes. */
@EventBusSubscriber(modid = DimDoorsFixes.MOD_ID, value = Dist.CLIENT)
final class ClientLightCheck {
    private static final int VISITS = Integer.getInteger("dimdoorsfixes.lightCheck", 0);
    private static boolean started;
    private static int ticks;
    private static int visit;
    private static int badVisits;
    private static volatile Pocket<?, ?> pocket;

    private ClientLightCheck() {
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        if (VISITS == 0) {
            return;
        }
        var mc = Minecraft.getInstance();
        if (!started) {
            if (mc.screen instanceof TitleScreen && mc.getOverlay() == null) {
                started = true;
                mc.options.pauseOnLostFocus = false;
                mc.options.hideGui = true;
                var settings = new LevelSettings("light", GameType.SPECTATOR, false, Difficulty.PEACEFUL, true, new GameRules(), WorldDataConfiguration.DEFAULT);
                mc.createWorldOpenFlows().createFreshLevel("light-" + System.currentTimeMillis(), settings, new WorldOptions(1, false, false),
                        registries -> registries.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), mc.screen);
            }
            return;
        }
        if (mc.player == null || mc.level == null) {
            return;
        }
        var server = mc.getSingleplayerServer();
        var player = server.getPlayerList().getPlayers().getFirst();
        if (ticks++ == 0) {
            FixesConfig.SEND_LATE_LIGHT.set(!"false".equals(System.getProperty("dimdoorsfixes.lightFix")));
        }
        if (ticks == 40) {
            pocket = null;
            server.execute(() -> {
                ServerLevel level = ModDimensions.DUNGEON_POCKET_DIMENSION;
                var made = LightTests.generate(level, 5000 + visit);
                BlockPos center = made.getBox().getCenter();
                player.teleportTo(level, center.getX(), center.getY(), center.getZ(), 0, 0);
                pocket = made;
            });
        } else if (ticks == 160 && compare(mc)) {
            DimDoorsFixes.LOGGER.info("[test]   wrong light, looking again in 15 seconds");
        } else if (ticks == 160 || ticks == 460) {
            if (ticks == 460 && compare(mc)) {
                badVisits++;
            }
            server.execute(() -> player.teleportTo(server.getLevel(Level.OVERWORLD), 0, 100, 0, 0, 0));
            visit++;
            ticks = 0;
            if (visit == VISITS) {
                DimDoorsFixes.LOGGER.info("[test] client light: {} of {} visits still had wrong light after 15 seconds", badVisits, VISITS);
                mc.stop();
            }
        }
    }

    /** True if the player sees different light than the server has. */
    private static boolean compare(Minecraft mc) {
        ServerLevel level = ModDimensions.DUNGEON_POCKET_DIMENSION;
        int sources = 0;
        int dark = 0;
        int different = 0;
        int missing = 0;
        int air = 0;
        int worst = 0;
        var where = new java.util.TreeMap<String, Integer>();
        var box = pocket.getBox();
        for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            var state = level.getBlockState(pos);
            if (!mc.level.getBlockState(pos).equals(state)) {
                missing++;
            }
            int want = level.getBrightness(LightLayer.BLOCK, pos);
            int have = mc.level.getBrightness(LightLayer.BLOCK, pos);
            if (want != have) {
                different++;
                var chunk = new net.minecraft.world.level.ChunkPos(pos);
                String key = net.minecraft.core.SectionPos.of(pos).toShortString() + (want > have ? " darker" : " brighter") + (state.isAir() ? " air" : " " + net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()));
                where.merge(key, 1, Integer::sum);
                if (state.isAir()) {
                    air++;
                    worst = Math.max(worst, want - have);
                }
            }
            if (state.getLightEmission(level, pos) > 1 && state.getBlockHolder().is(key -> key.location().getNamespace().equals("minecraft"))) {
                sources++;
                dark += have < state.getLightEmission(level, pos) ? 1 : 0;
            }
        }
        DimDoorsFixes.LOGGER.info("[test] client visit {} in {}: {} of {} sources dark, {} positions differ from the server, {} blocks differ",
                visit, mc.level.dimension().location(), dark, sources, different, missing);
        DimDoorsFixes.LOGGER.info("[test]   box {} air {} worst {} {}", box, air, worst, where);
        return different > 0;
    }
}
