package dev.tyty.dimdoorsfixes.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.tyty.dimdoorsfixes.FixesConfig;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.world.level.chunk.LevelChunk;
import org.dimdev.dimdoors.world.ModDimensions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Torches in a new dungeon can look lit without lighting anything around them.
 *
 * <p>Cause: a pocket is built in chunks that are already finished, and the player is sent there at once. Nothing makes
 * the chunks wait for their light. With mods that send chunks sooner, such as C2ME, players get half-finished light.
 * The server finishes it a moment later, but vanilla only sends late light to players at the edge of their view, because
 * it expects everyone else's game to work it out.
 *
 * <p>Fix: in pockets, send late light to everyone who can see the chunk.
 *
 * <p>Suggested change in DimDoors: after placing a pocket, resend the light of its chunks once the light engine is done.
 */
@Mixin(ChunkHolder.class)
abstract class ChunkHolderMixin {
    /** The first {@code getPlayers(pos, true)} asks for the players to send light to. True means only those at the edge. */
    @ModifyExpressionValue(method = "broadcastChanges", at = @At(value = "CONSTANT", args = "intValue=1", ordinal = 0))
    private int dimdoorsfixes$sendLateLightToEveryone(int edgeOnly, @Local(argsOnly = true) LevelChunk chunk) {
        return ModDimensions.isPocketDimension(chunk.getLevel()) && FixesConfig.on(FixesConfig.SEND_LATE_LIGHT) ? 0 : edgeOnly;
    }
}
