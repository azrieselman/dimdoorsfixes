package dev.tyty.dimdoorsfixes.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.tyty.dimdoorsfixes.DungeonDoors;
import net.minecraft.resources.ResourceKey;
import org.dimdev.dimdoors.pockets.virtual.VirtualPocket;
import org.dimdev.dimdoors.rift.targets.DungeonTarget;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The second half of the gold door fix: covers gold doors that were placed, but not opened, before the fix. */
@Mixin(DungeonTarget.class)
abstract class DungeonTargetMixin {
    @ModifyExpressionValue(method = "generatePocket", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
            target = "Lorg/dimdev/dimdoors/rift/targets/DungeonTarget;dungeonGroup:Lnet/minecraft/resources/ResourceKey;"))
    private ResourceKey<VirtualPocket> dimdoorsfixes$useDungeonPool(ResourceKey<VirtualPocket> group) {
        return DungeonDoors.replaceGoldGroup(group);
    }
}
