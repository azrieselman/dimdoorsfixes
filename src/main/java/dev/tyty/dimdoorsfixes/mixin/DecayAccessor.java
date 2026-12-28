package dev.tyty.dimdoorsfixes.mixin;

import java.util.Map;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.dimdev.dimdoors.world.decay.Decay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** See {@code DimDoorsFixes.onServerStopped}. */
@Mixin(Decay.class)
public interface DecayAccessor {
    @Accessor("DECAY_QUEUE")
    static Map<ResourceKey<Level>, ?> dimdoorsfixes$getQueue() {
        throw new AssertionError();
    }
}
