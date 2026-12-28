package dev.tyty.dimdoorsfixes.client;

import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Visual settings. Each player has their own. */
public final class FixesClientConfig {
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.BooleanValue PORTAL_MATERIAL;
    public static final ModConfigSpec.BooleanValue DOOR_MATERIAL;
    public static final ModConfigSpec.BooleanValue MAP_POCKET_DIMENSIONS;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> POCKET_SHADER_DIMENSIONS;
    private static final ModConfigSpec.DoubleValue POCKET_BRIGHTNESS;
    public static final ModConfigSpec.BooleanValue CLEAR_DISTANT_DEPTH;
    public static final ModConfigSpec.BooleanValue RIFT_NORMALS;
    public static final ModConfigSpec.BooleanValue STEADY_RIFT_SPIN;
    public static final ModConfigSpec.BooleanValue POCKET_SKY_SHADER;

    static {
        var b = new ModConfigSpec.Builder();

        b.push("shaders");
        PORTAL_MATERIAL = b
                .comment("Draw the portal surface so the shader pack can recognise it. The pack's own entry for",
                        "dimdoors:dimensional_portal is used if it has one, otherwise its end portal effect.")
                .define("portalMaterial", true);
        DOOR_MATERIAL = b
                .comment("Tell the shader pack which door block is being drawn, so it is lit like a normal door.")
                .define("doorMaterial", true);
        MAP_POCKET_DIMENSIONS = b
                .comment("When the shader pack does not know the Dimensional Doors dimensions, use one it does know.")
                .define("mapPocketDimensions", true);
        POCKET_SHADER_DIMENSIONS = b
                .comment("Dimensions to try, in order. The first one the shader pack has settings for is used.",
                        "Reload the shader pack after changing this.")
                .defineListAllowEmpty("pocketShaderDimensions", List.of("irons_spellbooks:pocket_dimension", "minecraft:the_end"),
                        () -> "minecraft:the_end", o -> o instanceof String s && ResourceLocation.tryParse(s) != null);
        POCKET_BRIGHTNESS = b
                .comment("Extra light inside pockets, from 0 (none) to 1 (full night vision). Dungeons are almost black without it.",
                        "Not used in Limbo, or when the shader pack has its own settings for the pocket.")
                .defineInRange("pocketBrightness", 0.35, 0, 1);
        CLEAR_DISTANT_DEPTH = b
                .comment("Hide leftover distant terrain in pockets that Distant Horizons is set to ignore.")
                .define("clearDistantDepth", true);
        b.pop();

        b.push("visuals");
        RIFT_NORMALS = b
                .comment("Give rift cracks a valid surface direction, so lighting on them is defined.")
                .define("riftNormals", true);
        STEADY_RIFT_SPIN = b
                .comment("Spin the rift core at the same speed at any frame rate.")
                .define("steadyRiftSpin", true);
        POCKET_SKY_SHADER = b
                .comment("Select the sky shader explicitly when drawing an overworld-style pocket sky.")
                .define("pocketSkyShader", true);
        b.pop();

        SPEC = b.build();
    }

    private FixesClientConfig() {
    }

    public static boolean on(ModConfigSpec.BooleanValue value) {
        return SPEC.isLoaded() ? value.get() : value.getDefault();
    }

    public static float pocketBrightness() {
        return (SPEC.isLoaded() ? POCKET_BRIGHTNESS.get() : POCKET_BRIGHTNESS.getDefault()).floatValue();
    }

    public static List<? extends String> pocketShaderDimensions() {
        return SPEC.isLoaded() ? POCKET_SHADER_DIMENSIONS.get() : POCKET_SHADER_DIMENSIONS.getDefault();
    }
}
