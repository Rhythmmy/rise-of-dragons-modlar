package net.magister.liberanimalium.render;

import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.Entity;

public abstract class SkeletonRenderer<T extends Entity> extends EntityRenderer<T> {
    protected SkeletonRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    public void reRender(RenderContext<T> context) {
    }
}
