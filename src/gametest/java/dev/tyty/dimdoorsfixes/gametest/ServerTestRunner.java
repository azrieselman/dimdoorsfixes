package dev.tyty.dimdoorsfixes.gametest;

import dev.tyty.dimdoorsfixes.DimDoorsFixes;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestRegistry;
import net.minecraft.gametest.framework.GlobalTestReporter;
import net.minecraft.gametest.framework.TestReporter;
import net.minecraft.server.MinecraftServer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/**
 * With -PserverTests, runs every game test on a normal dedicated server and then stops it.
 * The usual gameTestServer run is no use here because it does not create the DimDoors dimensions.
 */
@EventBusSubscriber(modid = DimDoorsFixes.MOD_ID)
final class ServerTestRunner {
    private ServerTestRunner() {
    }

    @SubscribeEvent
    static void onServerStarted(ServerStartedEvent event) {
        if (Boolean.getBoolean("dimdoorsfixes.serverTests")) {
            GlobalTestReporter.replaceWith(new Reporter(event.getServer()));
            event.getServer().getCommands().performPrefixedCommand(event.getServer().createCommandSourceStack(), "test runall");
        }
    }

    private static final class Reporter implements TestReporter {
        private final MinecraftServer server;
        private int passed;
        private int failed;

        Reporter(MinecraftServer server) {
            this.server = server;
        }

        @Override
        public void onTestSuccess(GameTestInfo test) {
            this.passed++;
            DimDoorsFixes.LOGGER.info("[test] PASS {}", test.getTestName());
            this.stopWhenDone();
        }

        @Override
        public void onTestFailed(GameTestInfo test) {
            this.failed++;
            DimDoorsFixes.LOGGER.error("[test] FAIL {}", test.getTestName(), test.getError());
            this.stopWhenDone();
        }

        private void stopWhenDone() {
            if (this.passed + this.failed == GameTestRegistry.getAllTestFunctions().size()) {
                DimDoorsFixes.LOGGER.info("[test] {} passed, {} failed", this.passed, this.failed);
                this.server.halt(false);
            }
        }
    }
}
