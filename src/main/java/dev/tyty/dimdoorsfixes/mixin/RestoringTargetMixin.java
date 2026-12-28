package dev.tyty.dimdoorsfixes.mixin;

import dev.tyty.dimdoorsfixes.FixesConfig;
import org.dimdev.dimdoors.api.util.Location;
import org.dimdev.dimdoors.rift.targets.RestoringTarget;
import org.dimdev.dimdoors.rift.targets.VirtualTarget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A restoring target should make a new link once its old one is gone, but it keeps the dead link and stays broken.
 *
 * <p>Suggested change: in {@code shouldInvalidate}, call {@code setTarget(NoneTarget.INSTANCE)} after {@code unregister()}.
 */
@Mixin(RestoringTarget.class)
abstract class RestoringTargetMixin {
    @Shadow
    protected abstract void setTarget(VirtualTarget<?> target);

    @Inject(method = "shouldInvalidate", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lorg/dimdev/dimdoors/rift/targets/VirtualTarget;unregister()V"))
    private void dimdoorsfixes$dropDeadLink(Location deletedRift, CallbackInfoReturnable<Boolean> cir) {
        if (FixesConfig.on(FixesConfig.NOTIFY_LINKED_RIFTS)) {
            this.setTarget(VirtualTarget.NoneTarget.INSTANCE);
        }
    }
}
