package dev.tyty.dimdoorsfixes.client;

import dev.tyty.dimdoorsfixes.DimDoorsFixes;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@Mod(value = DimDoorsFixes.MOD_ID, dist = Dist.CLIENT)
public final class DimDoorsFixesClient {
    public DimDoorsFixesClient(ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, FixesClientConfig.SPEC);
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }
}
