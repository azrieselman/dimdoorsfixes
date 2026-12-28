package dev.tyty.dimdoorsfixes.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.tyty.dimdoorsfixes.FixesConfig;
import dev.tyty.dimdoorsfixes.PrivatePocketRecovery;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import org.dimdev.dimdoors.api.util.EntityUtils;
import org.dimdev.dimdoors.api.util.Location;
import org.dimdev.dimdoors.rift.targets.PrivatePocketTarget;
import org.dimdev.dimdoors.world.pocket.VirtualLocation;
import org.dimdev.dimdoors.world.pocket.type.PrivatePocket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * "Could not enter private pocket ... because no valid entrance is registered."
 *
 * <p>Suggested change: unregister rifts when their block entity is removed for good, and fall back to
 * something like {@link PrivatePocketRecovery} before giving up or creating a new pocket.
 */
@Mixin(PrivatePocketTarget.class)
abstract class PrivatePocketTargetMixin {
    /** The registered entrance no longer exists in the world. */
    @ModifyVariable(method = "processEntity", at = @At("HEAD"), argsOnly = true)
    private Location dimdoorsfixes$replaceDeadEntrance(Location entrance, @Local(argsOnly = true) PrivatePocket pocket) {
        if (!FixesConfig.on(FixesConfig.RECOVER_PRIVATE_POCKETS) || PrivatePocketRecovery.isUsable(entrance)) {
            return entrance;
        }
        Location recovered = PrivatePocketRecovery.recover(pocket);
        return recovered != null ? recovered : entrance;
    }

    /**
     * "All entrances are gone, creating a new private pocket!" This replaces the player's home with an empty one.
     * Recover the existing pocket instead, and if that is impossible, leave it alone and say so.
     */
    @WrapOperation(method = "receiveEntity", at = @At(value = "INVOKE", ordinal = 1,
            target = "Lorg/dimdev/dimdoors/rift/targets/PrivatePocketTarget;generatePrivatePocket(Ljava/util/UUID;Lorg/dimdev/dimdoors/world/pocket/VirtualLocation;)Lorg/dimdev/dimdoors/world/pocket/type/PrivatePocket;"))
    private PrivatePocket dimdoorsfixes$keepExistingPocket(PrivatePocketTarget self, UUID owner, VirtualLocation location,
            Operation<PrivatePocket> original, @Local PrivatePocket pocket, @Local(argsOnly = true) Entity entity) {
        if (!FixesConfig.on(FixesConfig.RECOVER_PRIVATE_POCKETS)) {
            return original.call(self, owner, location);
        }
        if (PrivatePocketRecovery.recover(pocket) != null) {
            return pocket;
        }
        if (PrivatePocketRecovery.isEmpty(pocket)) {
            return original.call(self, owner, location);
        }
        EntityUtils.chat(entity, Component.translatable("dimdoorsfixes.private_pocket.no_room"));
        return null;
    }
}
