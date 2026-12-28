package dev.tyty.dimdoorsfixes.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.tyty.dimdoorsfixes.FixesConfig;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.dimdev.dimdoors.rift.targets.EscapeTarget;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Upstream issue #526: with {@code tryPlayerBedSpawn} on, a player who never set a spawn point cannot leave Limbo.
 *
 * <p>Cause: {@code getRespawnDimension()} always returns a dimension, so the "no bed" fallback never runs, but
 * {@code getRespawnPosition()} is null.
 *
 * <p>Suggested change: only use the bed branch when {@code player.getRespawnPosition() != null}.
 */
@Mixin(EscapeTarget.class)
abstract class EscapeTargetMixin {
    @ModifyExpressionValue(method = "receiveEntity", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
            target = "Lorg/dimdev/dimdoors/ModConfig$Limbo;tryPlayerBedSpawn:Z"))
    private boolean dimdoorsfixes$onlyWithSpawnPoint(boolean tryBed, @Local(argsOnly = true) Entity entity) {
        if (tryBed && FixesConfig.on(FixesConfig.LIMBO_WITHOUT_BED) && entity instanceof ServerPlayer player) {
            return player.getRespawnPosition() != null;
        }
        return tryBed;
    }
}
