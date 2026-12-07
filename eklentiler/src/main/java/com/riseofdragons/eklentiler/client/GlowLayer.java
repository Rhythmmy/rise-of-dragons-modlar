package com.riseofdragons.eklentiler.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.riseofdragons.eklentiler.EklentiConfig;
import net.magister.liberanimalium.chassis.FaunaBase;
import net.magister.liberanimalium.render.FaunaLayer;
import net.magister.liberanimalium.render.RenderContext;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

/**
 * Gece parlamasi katmani. FAUNA'nin kendi agiz parlamasi katmaniyla ayni yolu kullanir:
 * ejderha modeli, yalnizca parlayan pikselleri olan bir dokuyla "emissive" olarak bir kez daha cizilir.
 */
public final class GlowLayer<T extends Entity> implements FaunaLayer<T> {
    private static final int FULL_BRIGHT = 15728880;

    @Override
    public void render(RenderContext<T> context) {
        if (!EklentiConfig.glow()) {
            return;
        }
        T entity = context.animatable();
        if (!(entity instanceof FaunaBase dragon) || dragon.isInvisible() || !isBookOfDragons(dragon)) {
            return;
        }
        float partial = context.partialTick();
        long now = dragon.level().getGameTime();
        float night = GlowCache.night(dragon, now + partial);
        if (night < 0.02F) {
            return;
        }
        GlowCache.GlowData glow = GlowCache.get(dragon, now);
        if (glow == null) {
            return;
        }
        boolean rage = EklentiConfig.rageGlow() && GlowCache.rage(dragon, now);
        float seconds = (now + partial) / 20.0F;
        float brightness = EklentiConfig.glowBrightness();
        if (glow.pattern != null) {
            float alpha = glow.strength * night * brightness * GlowCache.pulse(glow, seconds, rage) * (rage ? 1.35F : 1.0F);
            draw(context, glow.pattern, Math.min(1.0F, alpha));
        }
        if (glow.eyes != null && EklentiConfig.glowEyes()) {
            draw(context, glow.eyes, Math.min(1.0F, 0.85F * night * brightness * (rage ? 1.2F : 1.0F)));
        }
    }

    private static void draw(RenderContext<?> context, ResourceLocation texture, float alpha) {
        if (alpha <= 0.01F) {
            return;
        }
        RenderType oldType = context.renderType();
        VertexConsumer oldConsumer = context.vertexConsumer();
        int oldLight = context.packedLight();
        float r = context.red();
        float g = context.green();
        float b = context.blue();
        float a = context.alpha();
        RenderType glowType = RenderType.entityTranslucentEmissive(texture);
        try {
            context.setColor(1.0F, 1.0F, 1.0F, alpha);
            context.setRenderType(glowType);
            context.setVertexConsumer(context.multiBufferSource().getBuffer(glowType));
            context.setPackedLight(FULL_BRIGHT);
            reRender(context);
        } finally {
            context.setRenderType(oldType);
            context.setVertexConsumer(oldConsumer);
            context.setPackedLight(oldLight);
            context.setColor(r, g, b, a);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void reRender(RenderContext context) {
        context.renderer().reRender(context);
    }

    static boolean isBookOfDragons(FaunaBase dragon) {
        return "bookofdragons".equals(BuiltInRegistries.ENTITY_TYPE.getKey(dragon.getType()).getNamespace());
    }
}
