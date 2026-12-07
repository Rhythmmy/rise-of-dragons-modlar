package com.riseofdragons.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/** Ortak cizim yardimcilari (Minecraft fontu, dokular, esyalar). */
public final class Draw {
    public static ResourceLocation tex(String name) {
        return ResourceLocation.fromNamespaceAndPath("riseofdragons", "textures/gui/" + name + ".png");
    }

    public static Font font() {
        return Minecraft.getInstance().font;
    }

    public static ItemStack stack(String id, int count) {
        ResourceLocation rl = id == null ? null : ResourceLocation.tryParse(id);
        if (rl == null) {
            return new ItemStack(Items.BOOK, count);
        }
        return BuiltInRegistries.ITEM.getOptional(rl)
                .map(item -> new ItemStack(item, count))
                .filter(s -> !s.isEmpty())
                .orElseGet(() -> new ItemStack(Items.BOOK, count));
    }

    /** Bu kimlikte bir esya kayitli mi? */
    public static boolean exists(String id) {
        ResourceLocation rl = id == null ? null : ResourceLocation.tryParse(id);
        return rl != null && BuiltInRegistries.ITEM.containsKey(rl);
    }

    public static void text(GuiGraphics g, String value, float x, float y, float size, int color, boolean shadow,
                            int align) {
        Font f = font();
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(size, size, 1);
        int w = f.width(value);
        int ox = align == 0 ? 0 : (align == 1 ? -w / 2 : -w);
        g.drawString(f, value, ox, 0, color, shadow);
        g.pose().popPose();
    }

    public static float fit(String value, float maxSize, float maxWidth) {
        return Math.min(maxSize, maxWidth / Math.max(1, font().width(value)));
    }

    /** Metni kutuya sigana kadar kucultur; satir sayisini doner. */
    public static int paragraph(GuiGraphics g, String value, float x, float y, float w, float h, float size, int color,
                                boolean shadow) {
        Font f = font();
        float s = size;
        List<FormattedCharSequence> lines = f.split(Component.literal(value), (int) (w / s));
        while (lines.size() * 10.5F * s > h && s > 0.9F) {
            s -= 0.05F;
            lines = f.split(Component.literal(value), (int) (w / s));
        }
        for (int i = 0; i < lines.size(); i++) {
            g.pose().pushPose();
            g.pose().translate(x, y + i * 10.5F * s, 0);
            g.pose().scale(s, s, 1);
            g.drawString(f, lines.get(i), 0, 0, color, shadow);
            g.pose().popPose();
        }
        return lines.size();
    }

    public static void item(GuiGraphics g, ItemStack value, float cx, float cy, float size, boolean decorations) {
        g.pose().pushPose();
        g.pose().translate(cx - 8 * size, cy - 8 * size, 0);
        g.pose().scale(size, size, size);
        g.renderItem(value, 0, 0);
        if (decorations) {
            g.renderItemDecorations(font(), value, 0, 0);
        }
        g.pose().popPose();
    }

    /** Kenarlari bozulmadan gerilen panel (9 parca). */
    public static void nine(GuiGraphics g, ResourceLocation t, int tw, int th, int b, float x, float y, float w,
                            float h, float k) {
        // k: doku pikseli -> cizim birimi orani
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(k, k, 1);
        int W = Math.round(w / k);
        int H = Math.round(h / k);
        int cw = W - 2 * b;
        int ch = H - 2 * b;
        int iw = tw - 2 * b;
        int ih = th - 2 * b;
        g.blit(t, 0, 0, b, b, 0, 0, b, b, tw, th);
        g.blit(t, W - b, 0, b, b, tw - b, 0, b, b, tw, th);
        g.blit(t, 0, H - b, b, b, 0, th - b, b, b, tw, th);
        g.blit(t, W - b, H - b, b, b, tw - b, th - b, b, b, tw, th);
        if (cw > 0) {
            g.blit(t, b, 0, cw, b, b, 0, iw, b, tw, th);
            g.blit(t, b, H - b, cw, b, b, th - b, iw, b, tw, th);
        }
        if (ch > 0) {
            g.blit(t, 0, b, b, ch, 0, b, b, ih, tw, th);
            g.blit(t, W - b, b, b, ch, tw - b, b, b, ih, tw, th);
        }
        if (cw > 0 && ch > 0) {
            g.blit(t, b, b, cw, ch, b, b, iw, ih, tw, th);
        }
        g.pose().popPose();
    }

    public static void color(float r, float gg, float b, float a) {
        RenderSystem.setShaderColor(r, gg, b, a);
    }

    private Draw() {
    }
}
