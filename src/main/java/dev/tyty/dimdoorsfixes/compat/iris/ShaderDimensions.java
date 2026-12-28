package dev.tyty.dimdoorsfixes.compat.iris;

import dev.tyty.dimdoorsfixes.client.FixesClientConfig;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import net.irisshaders.iris.Iris;
import net.irisshaders.iris.shaderpack.DimensionId;
import net.irisshaders.iris.shaderpack.ShaderPack;
import net.irisshaders.iris.shaderpack.materialmap.NamespacedId;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import org.dimdev.dimdoors.world.ModDimensions;

/** Picks the dimension settings a shader pack should use inside DimDoors dimensions. */
public final class ShaderDimensions {
    private static final Set<String> DIMDOORS = Set.of("limbo", "personal_pockets", "public_pockets", "dungeon_pockets");

    // Iris compares dimensions with ==, and asks several times per frame, so the answer has to be the same object.
    private static ShaderPack cachedPack;
    private static NamespacedId cachedFrom;
    private static NamespacedId cachedTo;

    private ShaderDimensions() {
    }

    public static NamespacedId resolve(NamespacedId dimension, ShaderPack pack) {
        if (dimension == null || !dimension.getNamespace().equals("dimdoors") || !DIMDOORS.contains(dimension.getName())
                || !FixesClientConfig.on(FixesClientConfig.MAP_POCKET_DIMENSIONS)) {
            return dimension;
        }
        if (pack != cachedPack || !dimension.equals(cachedFrom)) {
            cachedPack = pack;
            cachedFrom = dimension;
            cachedTo = choose(dimension, pack.getDimensionMap().keySet(), FixesClientConfig.pocketShaderDimensions());
        }
        return cachedTo;
    }

    /** How much night vision to report, or 0 outside pockets and where the pack has its own settings for the pocket. */
    public static float pocketBrightness() {
        ClientLevel level = Minecraft.getInstance().level;
        ShaderPack pack = Iris.getCurrentPack().orElse(null);
        if (level == null || pack == null || !ModDimensions.isPocketDimension(level.dimension())) {
            return 0;
        }
        var id = level.dimension().location();
        var dimension = new NamespacedId(id.getNamespace(), id.getPath());
        return resolve(dimension, pack).equals(dimension) ? 0 : FixesClientConfig.pocketBrightness();
    }

    /** A pack that declares the dimension itself always wins. Otherwise the first alias it declares, or no change. */
    static NamespacedId choose(NamespacedId dimension, Collection<NamespacedId> declared, List<? extends String> aliases) {
        if (declared.contains(dimension)) {
            return dimension;
        }
        for (String alias : aliases) {
            NamespacedId id = new NamespacedId(alias);
            if (declared.contains(id)) {
                // Iris checks for the End by identity, so hand back its own constant.
                return id.equals(DimensionId.END) ? DimensionId.END : id;
            }
        }
        return dimension;
    }
}
