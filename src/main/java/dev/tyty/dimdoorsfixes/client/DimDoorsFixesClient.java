package dev.tyty.dimdoorsfixes.client;

import dev.tyty.dimdoorsfixes.DimDoorsFixes;
import dev.tyty.dimdoorsfixes.FixesMixinPlugin;
import dev.tyty.dimdoorsfixes.compat.iris.DistantDrawListener;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@Mod(value = DimDoorsFixes.MOD_ID, dist = Dist.CLIENT)
public final class DimDoorsFixesClient {
    public DimDoorsFixesClient(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, FixesClientConfig.SPEC);
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modBus.addListener(DimDoorsFixesClient::setUp);
    }

    private static void setUp(FMLClientSetupEvent event) {
        if (FixesMixinPlugin.isSupportedDimDoors() && ModList.get().isLoaded("iris") && ModList.get().isLoaded("distanthorizons")) {
            DistantDrawListener.register();
        }
    }
}
