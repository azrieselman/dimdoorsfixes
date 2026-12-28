package dev.tyty.dimdoorsfixes.compat.iris;

import dev.tyty.dimdoorsfixes.client.FixesClientConfig;
import java.util.List;
import java.util.Map;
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

    /** A dimension no pack lists. Looking it up gives the pack's setting for unknown dimensions. */
    private static final NamespacedId UNLISTED = new NamespacedId("dimdoorsfixes", "unlisted");

    // Iris compares dimensions with ==, and asks several times per frame, so the answer has to be the same object.
    private static ShaderPack cachedPack;
    private static NamespacedId cachedFrom;
    private static NamespacedId cachedTo;

    private ShaderDimensions() {
    }

    public static NamespacedId resolve(NamespacedId dimension, ShaderPack pack) {
        if (dimension == null || !isDimDoors(dimension.getNamespace(), dimension.getName())
                || !FixesClientConfig.on(FixesClientConfig.MAP_POCKET_DIMENSIONS)) {
            return dimension;
        }
        if (pack != cachedPack || !dimension.equals(cachedFrom)) {
            cachedPack = pack;
            cachedFrom = dimension;
            cachedTo = choose(dimension, pack.getDimensionMap(), FixesClientConfig.pocketShaderDimensions());
        }
        return cachedTo;
    }

    static boolean isDimDoors(String namespace, String name) {
        return namespace.equals("dimdoors") && DIMDOORS.contains(name);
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

    /**
     * A pack that declares the dimension itself always wins. Otherwise the first alias it declares, or no change.
     *
     * <p>Only {@code get} is safe here. Euphoria Patcher swaps in its own map, which supports wildcards but always reports
     * an empty key set. That map answers every lookup through the pack's {@code *} entry, so a dimension counts as declared
     * only if its folder differs from the one unknown dimensions get.
     */
    static NamespacedId choose(NamespacedId dimension, Map<NamespacedId, String> folders, List<? extends String> aliases) {
        String fallback = folders.get(UNLISTED);
        if (isDeclared(dimension, folders, fallback)) {
            return dimension;
        }
        for (String alias : aliases) {
            NamespacedId id = new NamespacedId(alias);
            if (isDeclared(id, folders, fallback)) {
                // Iris checks for the End by identity, so hand back its own constant.
                return id.equals(DimensionId.END) ? DimensionId.END : id;
            }
        }
        return dimension;
    }

    private static boolean isDeclared(NamespacedId id, Map<NamespacedId, String> folders, String fallback) {
        String folder = folders.get(id);
        return folder != null && !folder.equals(fallback);
    }
}
