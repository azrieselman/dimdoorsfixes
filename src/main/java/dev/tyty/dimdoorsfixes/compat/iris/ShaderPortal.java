package dev.tyty.dimdoorsfixes.compat.iris;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.irisshaders.iris.uniforms.SystemTimeUniforms;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.TheEndPortalRenderer;

/**
 * Draws the portal surface the way Iris itself draws end portals: as an ordinary solid surface with the end portal
 * texture. DimDoors' own portal shader cannot run inside a shader pack, because it does not write what the pack expects.
 */
public final class ShaderPortal {
    private ShaderPortal() {
    }

    public static void draw(ModelPart model, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        VertexConsumer buffer = buffers.getBuffer(RenderType.entitySolid(TheEndPortalRenderer.END_PORTAL_LOCATION));
        float progress = SystemTimeUniforms.TIMER.getFrameTimeCounter() * 0.01F % 1.0F;
        IrisMaterials.drawAsPortal(() -> model.render(pose, new PortalVertices(buffer, progress), light, overlay));
    }

    /** Keeps the model's positions, normals and light, but uses the same colour and texture coordinates as Iris' end portal. */
    private static final class PortalVertices implements VertexConsumer {
        private static final float SIZE = 0.2F;

        private final VertexConsumer out;
        private final float progress;
        private int vertex;

        PortalVertices(VertexConsumer out, float progress) {
            this.out = out;
            this.progress = progress;
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            this.out.addVertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            this.out.setColor(0.075F, 0.15F, 0.2F, 1.0F);
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            int corner = this.vertex++ & 3;
            this.out.setUv((corner >= 2 ? SIZE : 0) + this.progress, (corner == 1 || corner == 2 ? SIZE : 0) + this.progress);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            this.out.setUv1(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            this.out.setUv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            this.out.setNormal(x, y, z);
            return this;
        }
    }
}
