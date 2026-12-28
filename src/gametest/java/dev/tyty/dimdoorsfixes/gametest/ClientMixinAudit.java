package dev.tyty.dimdoorsfixes.gametest;

import dev.tyty.dimdoorsfixes.DimDoorsFixes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;
import org.spongepowered.asm.mixin.MixinEnvironment;

/** With -Paudit, the client applies every mixin at the title screen, logs the result and closes. */
@EventBusSubscriber(modid = DimDoorsFixes.MOD_ID, value = Dist.CLIENT)
final class ClientMixinAudit {
    private ClientMixinAudit() {
    }

    @SubscribeEvent
    static void onTitleScreen(ScreenEvent.Init.Post event) {
        if (event.getScreen() instanceof TitleScreen && Boolean.getBoolean("dimdoorsfixes.audit")) {
            MixinEnvironment.getCurrentEnvironment().audit();
            DimDoorsFixes.LOGGER.info("[test] client mixin audit finished");
            Minecraft.getInstance().stop();
        }
    }
}
