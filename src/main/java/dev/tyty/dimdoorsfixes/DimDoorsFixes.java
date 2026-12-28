package dev.tyty.dimdoorsfixes;

import com.mojang.logging.LogUtils;
import dev.tyty.dimdoorsfixes.mixin.DecayAccessor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import org.slf4j.Logger;

@Mod(DimDoorsFixes.MOD_ID)
public final class DimDoorsFixes {
    public static final String MOD_ID = "dimdoorsfixes";
    public static final Logger LOGGER = LogUtils.getLogger();

    public DimDoorsFixes(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.SERVER, FixesConfig.SPEC);
        if (!FixesMixinPlugin.isSupportedDimDoors()) {
            LOGGER.warn("Dimensional Doors Fixes only supports Dimensional Doors {}. Another version is installed, so every fix is off.",
                    FixesMixinPlugin.SUPPORTED_DIMDOORS);
            return;
        }
        modBus.addListener(DimDoorsFixes::addFixedResources);
        NeoForge.EVENT_BUS.addListener(DimDoorsFixes::onServerStopped);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    /**
     * Upstream issues #521 and #508.
     * <ul>
     *   <li>DimDoors ships vanilla glazed terracotta blockstates with a single variant, which removes their rotation.
     *       Suggested change: delete {@code assets/minecraft/blockstates/*_glazed_terracotta.json}.</li>
     *   <li>{@code recipe/garment_of_reality_helmet.json} outputs boots. Suggested change: fix the result id.</li>
     * </ul>
     * They live in a built-in pack so that they are not applied to other DimDoors versions.
     */
    private static void addFixedResources(AddPackFindersEvent event) {
        event.addPackFinders(id("builtin/dimdoors_6_2_2"), event.getPackType(), Component.translatable("dimdoorsfixes.pack.title"),
                PackSource.BUILT_IN, true, Pack.Position.TOP);
    }

    /**
     * {@code Decay.DECAY_QUEUE} is static and never cleared. In single player, tasks from the world you left keep that
     * whole world in memory and then run against it once the next world ticks.
     * Suggested change: clear the queue when the server stops.
     */
    private static void onServerStopped(ServerStoppedEvent event) {
        if (FixesConfig.on(FixesConfig.CLEAR_DECAY_QUEUE)) {
            DecayAccessor.dimdoorsfixes$getQueue().clear();
        }
    }
}
