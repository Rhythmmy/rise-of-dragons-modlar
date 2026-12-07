package net.magister.liberanimalium.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.Entity;

public class RenderContext<T extends Entity> {
    public SkeletonRenderer<T> renderer() { return null; }
    public T animatable() { return null; }
    public MultiBufferSource multiBufferSource() { return null; }
    public int packedLight() { return 0; }
    public void setPackedLight(int light) { }
    public int packedOverlay() { return 0; }
    public float partialTick() { return 0; }
    public PoseStack poseStack() { return null; }
    public float red() { return 1; }
    public float green() { return 1; }
    public float blue() { return 1; }
    public float alpha() { return 1; }
    public void setColor(float r, float g, float b, float a) { }
    public RenderType renderType() { return null; }
    public void setRenderType(RenderType type) { }
    public VertexConsumer vertexConsumer() { return null; }
    public void setVertexConsumer(VertexConsumer consumer) { }
}
