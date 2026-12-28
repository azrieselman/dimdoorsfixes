package dev.tyty.dimdoorsfixes.compat.iris;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.irisshaders.iris.shaderpack.DimensionId;
import net.irisshaders.iris.shaderpack.materialmap.NamespacedId;
import org.junit.jupiter.api.Test;

class ShaderDimensionsTest {
    private static final NamespacedId POCKET = new NamespacedId("dimdoors", "public_pockets");
    private static final NamespacedId VOID = new NamespacedId("irons_spellbooks", "pocket_dimension");
    private static final List<String> ALIASES = List.of("irons_spellbooks:pocket_dimension", "minecraft:the_end");

    /** Behaves like Euphoria Patcher's map: lookups fall back to the pack's "*" entry, and the key set is always empty. */
    private static Map<NamespacedId, String> wildcardMap(Map<NamespacedId, String> entries) {
        return new HashMap<>(entries) {
            @Override
            public String get(Object key) {
                return getOrDefault(key, "world0");
            }

            @Override
            public boolean containsKey(Object key) {
                return true;
            }

            @Override
            public Set<NamespacedId> keySet() {
                return Set.of();
            }
        };
    }

    @Test
    void usesFirstAliasThePackDeclares() {
        var folders = Map.of(VOID, "world_void", DimensionId.END, "world1");
        assertEquals(VOID, ShaderDimensions.choose(POCKET, folders, ALIASES));
        assertEquals(VOID, ShaderDimensions.choose(POCKET, wildcardMap(folders), ALIASES));
    }

    @Test
    void skipsAliasesThatOnlyMatchTheCatchAll() {
        var folders = Map.of(DimensionId.END, "world1");
        assertSame(DimensionId.END, ShaderDimensions.choose(POCKET, folders, ALIASES));
        assertSame(DimensionId.END, ShaderDimensions.choose(POCKET, wildcardMap(folders), ALIASES));
    }

    @Test
    void packsOwnPocketSettingsWin() {
        var folders = Map.of(POCKET, "world_pocket", VOID, "world_void");
        assertSame(POCKET, ShaderDimensions.choose(POCKET, folders, ALIASES));
        assertSame(POCKET, ShaderDimensions.choose(POCKET, wildcardMap(folders), ALIASES));
    }

    @Test
    void noChangeWhenNothingMatches() {
        assertSame(POCKET, ShaderDimensions.choose(POCKET, Map.of(), ALIASES));
        assertSame(POCKET, ShaderDimensions.choose(POCKET, wildcardMap(Map.of()), ALIASES));
    }
}
