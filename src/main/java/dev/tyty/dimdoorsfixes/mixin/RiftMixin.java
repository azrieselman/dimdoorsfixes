package dev.tyty.dimdoorsfixes.mixin;

import org.dimdev.dimdoors.api.util.Location;
import org.dimdev.dimdoors.block.entity.RiftBlockEntity;
import org.dimdev.dimdoors.rift.registry.RegistryVertex;
import org.dimdev.dimdoors.rift.registry.Rift;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * {@code sourceGone} assumes the rift still has a block entity, unlike its sibling {@code targetGone}, and crashes if not.
 *
 * <p>Suggested change: use the same {@code instanceof RiftBlockEntity} check as {@code targetGone}.
 */
@Mixin(Rift.class)
abstract class RiftMixin {
    @Shadow
    private Location location;

    @Inject(method = "sourceGone", at = @At("HEAD"), cancellable = true)
    private void dimdoorsfixes$skipMissingBlockEntity(RegistryVertex source, CallbackInfo ci) {
        if (this.location.getWorld() == null || !(this.location.getBlockEntity() instanceof RiftBlockEntity)) {
            ci.cancel();
        }
    }
}
