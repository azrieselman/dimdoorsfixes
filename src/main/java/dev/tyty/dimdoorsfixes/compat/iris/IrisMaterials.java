package dev.tyty.dimdoorsfixes.compat.iris;

import dev.tyty.dimdoorsfixes.client.FixesClientConfig;
import net.irisshaders.iris.api.v0.IrisApi;
import net.irisshaders.iris.shaderpack.materialmap.WorldRenderingSettings;
import net.irisshaders.iris.uniforms.CapturedRenderingState;
import net.irisshaders.iris.vertices.ImmediateState;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.dimdev.dimdoors.block.ModBlocks;

/**
 * Tells Iris which block is being drawn. Iris hands this number to the shader pack, which uses it to pick a material.
 * DimDoors draws whole doors and portals inside one block entity, so without help the pack sees one unknown block.
 */
public final class IrisMaterials {
    private static final int UNKNOWN = -1;

    private IrisMaterials() {
    }

    public static boolean isPackInUse() {
        return IrisApi.getInstance().isShaderPackInUse();
    }

    /** False in menus, where Iris leaves the normal game shaders in place. */
    public static boolean isRenderingLevel() {
        return ImmediateState.isRenderingLevel;
    }

    public static void drawAs(BlockState state, Runnable draw) {
        if (!isPackInUse() || !FixesClientConfig.on(FixesClientConfig.DOOR_MATERIAL)) {
            draw.run();
            return;
        }
        withId(idOf(state), draw);
    }

    /** The pack's own id for the DimDoors portal if it has one, otherwise its id for the end portal. */
    public static void drawAsPortal(Runnable draw) {
        int id = idOf(ModBlocks.DIMENSIONAL_PORTAL.defaultBlockState());
        withId(id != UNKNOWN ? id : idOf(Blocks.END_PORTAL.defaultBlockState()), draw);
    }

    private static void withId(int id, Runnable draw) {
        CapturedRenderingState state = CapturedRenderingState.INSTANCE;
        int previous = state.getCurrentRenderedBlockEntity();
        state.setCurrentBlockEntity(id);
        try {
            draw.run();
        } finally {
            state.setCurrentBlockEntity(previous);
        }
    }

    private static int idOf(BlockState state) {
        var ids = WorldRenderingSettings.INSTANCE.getBlockStateIds();
        return ids == null ? UNKNOWN : ids.getOrDefault(state, UNKNOWN);
    }
}
