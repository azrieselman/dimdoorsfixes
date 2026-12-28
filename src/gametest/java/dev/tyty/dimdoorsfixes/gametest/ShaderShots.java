package dev.tyty.dimdoorsfixes.gametest;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.tyty.dimdoorsfixes.DimDoorsFixes;
import dev.tyty.dimdoorsfixes.client.FixesClientConfig;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import net.irisshaders.iris.Iris;
import net.irisshaders.iris.api.v0.IrisApi;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.dimdev.dimdoors.block.entity.EntranceRiftBlockEntity;
import org.dimdev.dimdoors.item.door.DimensionalDoorBlockItem;
import org.dimdev.dimdoors.world.ModDimensions;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL30C;

/**
 * With -PwithIris -Pshots=vanilla,before,after, the client makes a new flat world and photographs doors, a dungeon and Limbo without
 * shaders, with shaders but none of our visual fixes, and with both. Pictures go to run-client/screenshots.
 */
@EventBusSubscriber(modid = DimDoorsFixes.MOD_ID, value = Dist.CLIENT)
final class ShaderShots {
    private static final Queue<Step> STEPS = new ArrayDeque<>();
    private static boolean started;
    private static int wait;
    private static final BlockPos STAGE = new BlockPos(200_100, 60, 200_100);
    private static final List<View> dungeons = new ArrayList<>();
    private static View limbo;
    // -Pterrain uses a normal world with the stage high above it, so Distant Horizons has real terrain to draw.
    private static final boolean TERRAIN = System.getProperty("dimdoorsfixes.terrain") != null;

    private record Step(int ticksBefore, Runnable run) {
    }

    private record View(ServerLevel level, double x, double y, double z, float yaw) {
    }

    private ShaderShots() {
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        if (System.getProperty("dimdoorsfixes.shots") == null) {
            return;
        }
        var mc = Minecraft.getInstance();
        if (!started) {
            if (mc.screen instanceof TitleScreen && mc.getOverlay() == null) {
                started = true;
                createWorld(mc);
            }
            return;
        }
        if (mc.player == null || mc.level == null) {
            return;
        }
        if (STEPS.isEmpty()) {
            plan(mc);
        }
        if (wait > 0) {
            wait--;
            return;
        }
        STEPS.poll().run().run();
        if (!STEPS.isEmpty()) {
            wait = STEPS.peek().ticksBefore();
        }
    }

    private static void createWorld(Minecraft mc) {
        var settings = new LevelSettings("shots", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, new GameRules(),
                WorldDataConfiguration.DEFAULT);
        mc.createWorldOpenFlows().createFreshLevel("shots-" + System.currentTimeMillis(), settings, new WorldOptions(1, false, false),
                registries -> registries.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(TERRAIN ? WorldPresets.NORMAL : WorldPresets.FLAT).value()
                        .createWorldDimensions(), mc.screen);
    }

    private static void plan(Minecraft mc) {
        var player = mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();
        var overworld = mc.getSingleplayerServer().getLevel(Level.OVERWORLD);
        int y = TERRAIN ? 130 : overworld.getMinBuildHeight() + 4;
        BlockPos gold = new BlockPos(100, y, 100);
        mc.options.hideGui = true;
        mc.options.pauseOnLostFocus = false;

        server(40, () -> {
            for (String command : List.of("time set 6000", "weather clear", "gamerule doDaylightCycle false", "gamerule doMobSpawning false")) {
                player.server.getCommands().performPrefixedCommand(player.createCommandSourceStack().withPermission(4), command);
            }
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
            player.teleportTo(overworld, 101.5, y, 95.5, 0, 5);
        });
        server(40, () -> {
            stage(overworld, gold);
            stage(ModDimensions.PUBLIC_POCKET_DIMENSION, STAGE);
            stage(ModDimensions.PERSONAL_POCKET_DIMENSION, STAGE);
            BlockPos.MutableBlockPos top = new BlockPos.MutableBlockPos(8, 250, 8);
            while (top.getY() > 1 && ModDimensions.LIMBO_DIMENSION.getBlockState(top).isAir()) {
                top.move(0, -1, 0);
            }
            limbo = new View(ModDimensions.LIMBO_DIMENSION, 8.5, top.getY() + 6, 8.5, 0);
        });
        for (int i = 0; i < (TERRAIN ? 0 : 3); i++) {
            BlockPos door = gold.offset(40 + i * 10, 0, 0);
            server(20, () -> player.teleportTo(overworld, door.getX() + 0.5, y, door.getZ() - 3, 0, 5));
            server(40, () -> placeLinkedDoor(overworld, door, "dimdoors_gold").teleport(player));
            server(60, () -> {
                dungeons.add(new View(player.serverLevel(), player.getX(), player.getY(), player.getZ(), player.getYRot()));
                DimDoorsFixes.LOGGER.info("[shots] dungeon view {}", dungeons.getLast());
            });
        }
        if (TERRAIN) {
            step(1800, () -> DimDoorsFixes.LOGGER.info("[shots] gave Distant Horizons time to draw"));
        }
        for (String mode : System.getProperty("dimdoorsfixes.shots").split(",")) {
            step(20, () -> {
                boolean fixes = mode.startsWith("after");
                // "after-end" shows pockets with the pack's End settings instead of the default choice.
                ModConfigSpec.ConfigValue<List<String>> dimensions = FixesClientConfig.SPEC.getValues().get("shaders.pocketShaderDimensions");
                dimensions.set(mode.equals("after-end") ? List.of("minecraft:the_end") : dimensions.getDefault());
                for (var value : List.of(FixesClientConfig.PORTAL_MATERIAL, FixesClientConfig.DOOR_MATERIAL,
                        FixesClientConfig.RIFT_NORMALS, FixesClientConfig.POCKET_SKY_SHADER)) {
                    value.set(fixes);
                }
                // Adding "-old-depth" leaves the Distant Horizons fix off, and "-no-map" leaves the dimension fix off.
                FixesClientConfig.CLEAR_DISTANT_DEPTH.set(fixes && !mode.contains("-old-depth"));
                FixesClientConfig.MAP_POCKET_DIMENSIONS.set(fixes && !mode.contains("-no-map"));
                // "after-30" sets the pocket brightness to 0.30.
                ModConfigSpec.DoubleValue brightness = FixesClientConfig.SPEC.getValues().get("shaders.pocketBrightness");
                brightness.set(mode.matches("after-\\d+") ? Integer.parseInt(mode.substring(6)) / 100.0 : brightness.getDefault());
                IrisApi.getInstance().getConfig().setShadersEnabledAndApply(!mode.equals("vanilla"));
            });
            view(player, () -> new View(overworld, 101.5, y, 96.5, 0), mode + "-doors-day");
            server(1, () -> overworld.setDayTime(18000));
            step(80, () -> shoot(mc, mode + "-doors-night"));
            server(1, () -> overworld.setDayTime(6000));
            view(player, () -> new View(ModDimensions.PUBLIC_POCKET_DIMENSION, STAGE.getX() + 1.5, STAGE.getY(), STAGE.getZ() - 4.5, 0), mode + "-pocket");
            view(player, () -> new View(overworld, 101.5, y, 96.5, 0), mode + "-doors-again");
            view(player, () -> new View(ModDimensions.PERSONAL_POCKET_DIMENSION, STAGE.getX() + 1.5, STAGE.getY(), STAGE.getZ() - 4.5, 0), mode + "-private");
            // From the edge of the floor, facing away from it. Leftover distant terrain can only show where nothing covers it.
            view(player, () -> new View(ModDimensions.PERSONAL_POCKET_DIMENSION, STAGE.getX() + 1.5, STAGE.getY(), STAGE.getZ() - 6.5, 180), mode + "-private-void");
            for (int i = 0; i < dungeons.size(); i++) {
                int index = i;
                view(player, () -> dungeons.get(index), mode + "-dungeon" + index);
            }
            view(player, () -> limbo, mode + "-limbo");
        }
        step(40, mc::stop);
        wait = 40;
    }

    /** A stone floor and back wall with two doors, a rift, an end portal and a torch, open to the sky. */
    private static void stage(ServerLevel level, BlockPos gold) {
        for (BlockPos pos : BlockPos.betweenClosed(gold.offset(-5, -1, -7), gold.offset(7, -1, 2))) {
            level.setBlockAndUpdate(pos, Blocks.STONE_BRICKS.defaultBlockState());
        }
        for (BlockPos pos : BlockPos.betweenClosed(gold.offset(-3, 0, 1), gold.offset(3, 2, 1))) {
            level.setBlockAndUpdate(pos, Blocks.OAK_PLANKS.defaultBlockState());
        }
        placeLinkedDoor(level, gold, "dimdoors_gold");
        placeLinkedDoor(level, gold.east(2), "minecraft_iron");
        level.setBlockAndUpdate(gold.offset(4, 0, -1), Blocks.END_PORTAL.defaultBlockState());
        level.setBlockAndUpdate(gold.offset(1, 0, 0), Blocks.TORCH.defaultBlockState());
        level.setBlockAndUpdate(gold.offset(-2, 1, -1), BuiltInRegistries.BLOCK.get(
                ResourceLocation.fromNamespaceAndPath("dimdoors", "detached_rift")).defaultBlockState());
    }

    private static EntranceRiftBlockEntity placeLinkedDoor(ServerLevel level, BlockPos pos, String kind) {
        var rift = FixesGameTests.placeDoor(level, pos, kind);
        ((DimensionalDoorBlockItem) BuiltInRegistries.ITEM.get(
                ResourceLocation.fromNamespaceAndPath("dimdoors", "item_ag_dim_" + kind + "_door"))).setupRift(rift);
        rift.register();
        return rift;
    }

    private static void view(ServerPlayer player, java.util.function.Supplier<View> view, String name) {
        server(1, () -> {
            View v = view.get();
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
            player.teleportTo(v.level, v.x, v.y, v.z, v.yaw, 5);
        });
        step(140, () -> shoot(Minecraft.getInstance(), name));
    }

    private static void shoot(Minecraft mc, String name) {
        DimDoorsFixes.LOGGER.info("[shots] {} in {} pack {}", name, mc.level.dimension().location(),
                IrisApi.getInstance().isShaderPackInUse());
        if (ModList.get().isLoaded("distanthorizons") && IrisApi.getInstance().isShaderPackInUse()) {
            var distant = Iris.getPipelineManager().getPipelineNullable().getDHCompat();
            logDepth("before translucents", distant.getDepthTexNoTranslucent());
            logDepth("all", distant.getDepthTex());
        }
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), message -> { });
    }

    /** Logs how much of a Distant Horizons depth texture claims to hold terrain. Packs count anything between 0 and 1. */
    private static void logDepth(String name, int texture) {
        if (texture == 0) {
            DimDoorsFixes.LOGGER.info("[shots]   distant depth, {}: no texture", name);
            return;
        }
        RenderSystem.bindTexture(texture);
        int width = GL11C.glGetTexLevelParameteri(GL11C.GL_TEXTURE_2D, 0, GL11C.GL_TEXTURE_WIDTH);
        int height = GL11C.glGetTexLevelParameteri(GL11C.GL_TEXTURE_2D, 0, GL11C.GL_TEXTURE_HEIGHT);
        boolean depth = GL11C.glGetTexLevelParameteri(GL11C.GL_TEXTURE_2D, 0, GL30C.GL_TEXTURE_DEPTH_SIZE) > 0;
        float[] pixels = new float[width * height];
        GL11C.glGetTexImage(GL11C.GL_TEXTURE_2D, 0, depth ? GL11C.GL_DEPTH_COMPONENT : GL11C.GL_RED, GL11C.GL_FLOAT, pixels);
        int terrain = 0;
        int zero = 0;
        for (float pixel : pixels) {
            if (pixel > 0 && pixel < 1) {
                terrain++;
            } else if (pixel == 0) {
                zero++;
            }
        }
        DimDoorsFixes.LOGGER.info("[shots]   distant depth, {}: {}% terrain, {}% zero, texture {} ({}x{})", name,
                100 * terrain / pixels.length, 100 * zero / pixels.length, texture, width, height);
    }

    private static void step(int ticksBefore, Runnable run) {
        STEPS.add(new Step(ticksBefore, run));
    }

    private static void server(int ticksBefore, Runnable run) {
        step(ticksBefore, () -> Minecraft.getInstance().getSingleplayerServer().execute(run));
    }
}