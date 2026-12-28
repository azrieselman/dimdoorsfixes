package dev.tyty.dimdoorsfixes;

import java.util.List;
import java.util.Set;
import net.neoforged.fml.loading.LoadingModList;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * Decides which mixins apply. Nothing applies unless DimDoors is exactly {@link #SUPPORTED_DIMDOORS}, and the
 * mixins for optional mods apply only when that mod is installed.
 */
public final class FixesMixinPlugin implements IMixinConfigPlugin {
    public static final String SUPPORTED_DIMDOORS = "6.2.2";

    private static final String PACKAGE = "dev.tyty.dimdoorsfixes.mixin.";

    public static boolean isSupportedDimDoors() {
        var file = LoadingModList.get().getModFileById("dimdoors");
        return file != null && file.getMods().stream()
                .anyMatch(mod -> mod.getModId().equals("dimdoors") && mod.getVersion().toString().equals(SUPPORTED_DIMDOORS));
    }

    private static boolean isInstalled(String modId) {
        return LoadingModList.get().getModFileById(modId) != null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (!isSupportedDimDoors()) {
            return false;
        }
        String name = mixinClassName.substring(PACKAGE.length());
        if (name.startsWith("iris.create.")) {
            return isInstalled("iris") && isInstalled("create");
        }
        if (name.startsWith("iris.dh.")) {
            return isInstalled("iris") && isInstalled("distanthorizons");
        }
        if (name.startsWith("iris.")) {
            return isInstalled("iris");
        }
        if (name.startsWith("prefab.")) {
            return isInstalled("prefab");
        }
        if (name.startsWith("rpg.")) {
            return isInstalled("rpgprefabhouses");
        }
        return true;
    }

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}
