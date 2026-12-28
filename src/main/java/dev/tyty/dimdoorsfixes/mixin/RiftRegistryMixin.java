package dev.tyty.dimdoorsfixes.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.tyty.dimdoorsfixes.FixesConfig;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.dimdev.dimdoors.api.util.Location;
import org.dimdev.dimdoors.rift.registry.Rift;
import org.dimdev.dimdoors.rift.registry.RiftRegistry;
import org.jgrapht.graph.DefaultEdge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * {@code removeRift} means to tell linked rifts that their partner is gone, but never does.
 *
 * <p>Cause: {@code incomingEdgesOf} and {@code outgoingEdgesOf} return live views of the graph. By the time the method
 * loops over them, {@code removeVertex} has already emptied them.
 *
 * <p>Suggested change: copy both sets before {@code removeVertex}, as {@code moveRifts} already does. The notifications
 * then reach code that has never run before, so take the {@code removeLink} check below, {@link RiftMixin} and
 * {@link RestoringTargetMixin} with it.
 */
@Mixin(RiftRegistry.class)
abstract class RiftRegistryMixin {
    @Shadow
    protected Map<Location, Rift> locationMap;

    @ModifyExpressionValue(method = "removeRift", at = @At(value = "INVOKE",
            target = "Lorg/jgrapht/graph/DefaultDirectedGraph;incomingEdgesOf(Ljava/lang/Object;)Ljava/util/Set;"))
    private Set<DefaultEdge> dimdoorsfixes$copyIncoming(Set<DefaultEdge> edges) {
        return FixesConfig.on(FixesConfig.NOTIFY_LINKED_RIFTS) ? new HashSet<>(edges) : edges;
    }

    @ModifyExpressionValue(method = "removeRift", at = @At(value = "INVOKE",
            target = "Lorg/jgrapht/graph/DefaultDirectedGraph;outgoingEdgesOf(Ljava/lang/Object;)Ljava/util/Set;"))
    private Set<DefaultEdge> dimdoorsfixes$copyOutgoing(Set<DefaultEdge> edges) {
        return FixesConfig.on(FixesConfig.NOTIFY_LINKED_RIFTS) ? new HashSet<>(edges) : edges;
    }

    /** A notified rift may try to remove its link to the rift that was just deleted. That link is already gone. */
    @Inject(method = "removeLink", at = @At("HEAD"), cancellable = true)
    private void dimdoorsfixes$ignoreMissingRift(Location from, Location to, CallbackInfo ci) {
        if (FixesConfig.on(FixesConfig.NOTIFY_LINKED_RIFTS) && !(this.locationMap.containsKey(from) && this.locationMap.containsKey(to))) {
            ci.cancel();
        }
    }
}
