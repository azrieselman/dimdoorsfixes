package dev.tyty.dimdoorsfixes.compat.iris;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.TextureUtil;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.tyty.dimdoorsfixes.client.FixesClientConfig;
import java.lang.ref.WeakReference;
import java.nio.ByteBuffer;
import net.irisshaders.iris.uniforms.SystemTimeUniforms;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL12C;
import org.lwjgl.opengl.GL30C;
import org.lwjgl.system.MemoryUtil;

/** Supplies an empty Distant Horizons depth picture for pockets where Distant Horizons draws nothing. */
public final class DistantDepth {
    private static WeakReference<ClientLevel> drawnLevel = new WeakReference<>(null);
    private static int drawnFrame;
    private static int texture;
    private static int width;
    private static int height;

    private DistantDepth() {
    }

    /** Distant Horizons is about to draw into its depth texture, so the texture is current for this frame. */
    public static void markDrawn() {
        ClientLevel level = Minecraft.getInstance().level;
        if (drawnLevel.get() != level) {
            drawnLevel = new WeakReference<>(level);
        }
        drawnFrame = SystemTimeUniforms.COUNTER.getAsInt();
    }

    /** The given texture, or an empty one if it does not belong to the pocket the player is in. */
    public static int currentOrEmpty(int depthTexture) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || isCurrent(level) || !FixesClientConfig.on(FixesClientConfig.CLEAR_DISTANT_DEPTH)) {
            return depthTexture;
        }
        var id = level.dimension().location();
        return ShaderDimensions.isDimDoors(id.getNamespace(), id.getPath()) ? empty() : depthTexture;
    }

    /** The previous frame also counts, because a pack may read the texture before Distant Horizons draws this frame. */
    private static boolean isCurrent(ClientLevel level) {
        int age = SystemTimeUniforms.COUNTER.getAsInt() - drawnFrame;
        return level == drawnLevel.get() && (age == 0 || age == 1);
    }

    /** A screen-sized texture that reads 1 (nothing there) everywhere. Packs read it by pixel, so its size must match. */
    private static int empty() {
        RenderTarget screen = Minecraft.getInstance().getMainRenderTarget();
        if (texture != 0 && width == screen.width && height == screen.height) {
            return texture;
        }
        if (texture == 0) {
            texture = TextureUtil.generateTextureId();
        }
        width = screen.width;
        height = screen.height;

        // This runs while Iris is binding textures, so put everything back afterwards.
        int bound = GL11C.glGetInteger(GL11C.GL_TEXTURE_BINDING_2D);
        int alignment = GL11C.glGetInteger(GL11C.GL_UNPACK_ALIGNMENT);
        int rowLength = GL11C.glGetInteger(GL11C.GL_UNPACK_ROW_LENGTH);
        int skipRows = GL11C.glGetInteger(GL11C.GL_UNPACK_SKIP_ROWS);
        int skipPixels = GL11C.glGetInteger(GL11C.GL_UNPACK_SKIP_PIXELS);
        ByteBuffer pixels = MemoryUtil.memAlloc(width * height);
        try {
            MemoryUtil.memSet(pixels, 0xFF);
            RenderSystem.bindTexture(texture);
            RenderSystem.pixelStore(GL11C.GL_UNPACK_ALIGNMENT, 1);
            RenderSystem.pixelStore(GL11C.GL_UNPACK_ROW_LENGTH, 0);
            RenderSystem.pixelStore(GL11C.GL_UNPACK_SKIP_ROWS, 0);
            RenderSystem.pixelStore(GL11C.GL_UNPACK_SKIP_PIXELS, 0);
            RenderSystem.texParameter(GL11C.GL_TEXTURE_2D, GL11C.GL_TEXTURE_MIN_FILTER, GL11C.GL_NEAREST);
            RenderSystem.texParameter(GL11C.GL_TEXTURE_2D, GL11C.GL_TEXTURE_MAG_FILTER, GL11C.GL_NEAREST);
            RenderSystem.texParameter(GL11C.GL_TEXTURE_2D, GL11C.GL_TEXTURE_WRAP_S, GL12C.GL_CLAMP_TO_EDGE);
            RenderSystem.texParameter(GL11C.GL_TEXTURE_2D, GL11C.GL_TEXTURE_WRAP_T, GL12C.GL_CLAMP_TO_EDGE);
            GL11C.glTexImage2D(GL11C.GL_TEXTURE_2D, 0, GL30C.GL_R8, width, height, 0, GL11C.GL_RED, GL11C.GL_UNSIGNED_BYTE, pixels);
        } finally {
            MemoryUtil.memFree(pixels);
            RenderSystem.pixelStore(GL11C.GL_UNPACK_ALIGNMENT, alignment);
            RenderSystem.pixelStore(GL11C.GL_UNPACK_ROW_LENGTH, rowLength);
            RenderSystem.pixelStore(GL11C.GL_UNPACK_SKIP_ROWS, skipRows);
            RenderSystem.pixelStore(GL11C.GL_UNPACK_SKIP_PIXELS, skipPixels);
            RenderSystem.bindTexture(bound);
        }
        return texture;
    }
}
