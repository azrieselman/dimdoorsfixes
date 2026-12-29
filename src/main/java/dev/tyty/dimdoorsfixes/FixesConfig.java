package dev.tyty.dimdoorsfixes;

import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Gameplay settings. Stored per world and synced to clients. Every fix has its own switch. */
public final class FixesConfig {
    public static final ModConfigSpec SPEC;

    private static final ModConfigSpec.ConfigValue<List<? extends String>> DUNGEON_DOORS;
    public static final ModConfigSpec.BooleanValue RECOVER_PRIVATE_POCKETS;
    public static final ModConfigSpec.BooleanValue LIMBO_WITHOUT_BED;
    public static final ModConfigSpec.BooleanValue SEND_LATE_LIGHT;
    public static final ModConfigSpec.BooleanValue NOTIFY_LINKED_RIFTS;
    public static final ModConfigSpec.BooleanValue CLEAR_DECAY_QUEUE;
    public static final ModConfigSpec.BooleanValue EXACT_LINK_WEIGHTS;
    public static final ModConfigSpec.BooleanValue FULL_RANDOM_DIRECTION;
    public static final ModConfigSpec.BooleanValue PROTECT_POCKETS;
    public static final ModConfigSpec.BooleanValue IGNORE_POCKET_ROOF;

    static {
        var b = new ModConfigSpec.Builder();

        b.push("doors");
        DUNGEON_DOORS = b
                .comment("Doors that open a dungeon when turned into a dimensional door.",
                        "Use the id of the normal door item, for example \"dimdoors:gold_door\" or \"minecraft:iron_door\".",
                        "Doors that are not listed keep their Dimensional Doors behaviour.")
                .defineListAllowEmpty("dungeonDoors", List.of(DungeonDoors.GOLD_DOOR.toString()), () -> "minecraft:iron_door",
                        o -> o instanceof String s && ResourceLocation.tryParse(s) != null);
        b.pop();

        b.push("pockets");
        RECOVER_PRIVATE_POCKETS = b
                .comment("When the entrance of a private pocket is missing, find or place another one in the same pocket.")
                .define("recoverPrivatePockets", true);
        LIMBO_WITHOUT_BED = b
                .comment("Let players with no bed or respawn anchor leave Limbo when \"tryPlayerBedSpawn\" is on.")
                .define("limboWithoutBed", true);
        SEND_LATE_LIGHT = b
                .comment("Send light that is finished after a player has arrived in a pocket, so torches light up new dungeons.",
                        "Needed with mods that send chunks early, such as C2ME.")
                .define("sendLateLight", true);
        b.pop();

        b.push("rifts");
        NOTIFY_LINKED_RIFTS = b
                .comment("Tell linked rifts when a rift is removed, so they stop pointing at an empty spot.")
                .define("notifyLinkedRifts", true);
        CLEAR_DECAY_QUEUE = b
                .comment("Forget pending decay when a world closes, so it cannot leak into the next world.")
                .define("clearDecayQueue", true);
        EXACT_LINK_WEIGHTS = b
                .comment("Experimental. Stop rounding link weights down. Doors will connect to existing rifts more often",
                        "and create new dungeons less often.")
                .define("exactLinkWeights", false);
        FULL_RANDOM_DIRECTION = b
                .comment("Experimental. Let dungeon links go up as well as down. Many doors will lead back to the overworld.")
                .define("fullRandomDirection", false);
        b.pop();

        b.push("structures");
        PROTECT_POCKETS = b
                .comment("Refuse Prefab and RPG Prefab Houses placements that would overwrite dimensional doors or pocket walls,",
                        "or reach outside the pocket.")
                .define("protectPockets", true);
        IGNORE_POCKET_ROOF = b
                .comment("Stop RPG Prefab Houses from treating the pocket roof as the ground.")
                .define("ignorePocketRoof", true);
        b.pop();

        SPEC = b.build();
    }

    private FixesConfig() {
    }

    /** Safe before the config is loaded, for example on the title screen. */
    public static boolean on(ModConfigSpec.BooleanValue value) {
        return SPEC.isLoaded() ? value.get() : value.getDefault();
    }

    public static boolean isDungeonDoor(ResourceLocation doorItem) {
        List<? extends String> ids = SPEC.isLoaded() ? DUNGEON_DOORS.get() : DUNGEON_DOORS.getDefault();
        return ids.stream().anyMatch(id -> doorItem.equals(ResourceLocation.tryParse(id)));
    }
}
