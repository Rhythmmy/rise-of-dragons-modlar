package net.magister.liberanimalium.render;

import net.magister.liberanimalium.anim.core.rig.Bone;
import net.minecraft.world.entity.Entity;

public interface FaunaLayer<T extends Entity> {
    default void preRender(RenderContext<T> context) {
    }

    default void render(RenderContext<T> context) {
    }

    default void renderForBone(RenderContext<T> context, Bone bone) {
    }
}
