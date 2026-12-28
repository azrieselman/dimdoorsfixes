package dev.tyty.dimdoorsfixes;

import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import org.dimdev.dimdoors.block.entity.EntranceRiftBlockEntity;
import org.dimdev.dimdoors.pockets.PocketGenerator;
import org.dimdev.dimdoors.pockets.virtual.VirtualPocket;
import org.dimdev.dimdoors.rift.registry.LinkProperties;
import org.dimdev.dimdoors.rift.targets.DungeonTarget;

/** Makes the configured doors open dungeons (upstream issue #459). */
public final class DungeonDoors {
    public static final ResourceLocation GOLD_DOOR = ResourceLocation.fromNamespaceAndPath("dimdoors", "gold_door");
    private static final ResourceLocation GOLD_GROUP = ResourceLocation.fromNamespaceAndPath("dimdoors", "gold");

    private DungeonDoors() {
    }

    /** Points a freshly placed door at the normal dungeon pool. The numbers match the ones DimDoors uses for its dungeon doors. */
    public static boolean setUp(Item originalDoor, EntranceRiftBlockEntity rift) {
        if (!FixesConfig.isDungeonDoor(BuiltInRegistries.ITEM.getKey(originalDoor))) {
            return false;
        }
        rift.setDestination(DungeonTarget.builder()
                .acceptedGroups(Set.of(0))
                .coordFactor(1)
                .negativeDepthFactor(160)
                .positiveDepthFactor(10000)
                .newRiftWeight(1)
                .weightMaximum(100)
                .noLink(false)
                .noLinkBack(false)
                .dungeonGroup(PocketGenerator.ALL_DUNGEONS)
                .build());
        rift.setProperties(LinkProperties.builder().groups(0, 1).linksRemaining(1).build());
        return true;
    }

    /** Gold doors placed before this mod was installed still ask for the broken "gold" group. */
    public static ResourceKey<VirtualPocket> replaceGoldGroup(ResourceKey<VirtualPocket> group) {
        boolean broken = group != null && group.location().equals(GOLD_GROUP);
        return broken && FixesConfig.isDungeonDoor(GOLD_DOOR) ? PocketGenerator.ALL_DUNGEONS : group;
    }
}
