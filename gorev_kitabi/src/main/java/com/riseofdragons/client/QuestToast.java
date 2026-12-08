package com.riseofdragons.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.riseofdragons.QuestBook;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * "GOREV TAMAMLANDI" bildirimi: ekranin sol ustunde, soldan kayarak gelir, bekler, sola kayarak gider.
 * Arayuz olcegi ne olursa olsun ayni (kucuk) boyutta cizilir.
 */
public final class QuestToast {
    private static final ResourceLocation BG = Draw.tex("toast");
    private static final int W = 160;
    private static final int H = 44;
    private static final long IN = 260;
    private static final long STAY = 4500;
    private static final long OUT = 260;
    private static final int MAX_VISIBLE = 3;

    private record Entry(String header, String title, String icon, int xp, String chapter, long[] start) {
    }

    private static final List<Entry> QUEUE = new ArrayList<>();

    public static void add(QuestBook.Quest quest) {
        QuestBook.Chapter c = QuestBook.chapterOf(quest.id);
        add("GÖREV TAMAMLANDI", quest.title, quest.icon, quest.xp, c == null ? "" : c.numeral + ". Bölüm");
    }

    public static void add(String header, String title, String icon, int xp, String chapter) {
        QUEUE.add(new Entry(header, title, icon, xp, chapter, new long[]{0}));
    }

    /** 1 doku pikseli = 1.6 ekran pikseli (arayuz olcegi 4'teki eski boyutun %40'i). */
    static float scale() {
        double gui = Minecraft.getInstance().getWindow().getGuiScale();
        return (float) (1.6 / Math.max(1.0, gui));
    }

    /** topY: bildirimlerin baslayacagi yukseklik (envanterde takip panelinin altindan). */
    public static void render(GuiGraphics g, float topY) {
        if (QUEUE.isEmpty()) {
            return;
        }
        long now = System.currentTimeMillis();
        float s = scale();
        int shown = 0;
        float y = topY;
        Iterator<Entry> it = QUEUE.iterator();
        while (it.hasNext() && shown < MAX_VISIBLE) {
            Entry e = it.next();
            if (e.start()[0] == 0) {
                e.start()[0] = now;
            }
            long t = now - e.start()[0];
            if (t > IN + STAY + OUT) {
                it.remove();
                continue;
            }
            float k;
            if (t < IN) {
                k = ease(t / (float) IN);
            } else if (t < IN + STAY) {
                k = 1F;
            } else {
                k = 1F - ease((t - IN - STAY) / (float) OUT);
            }
            float x = 4 - (W * s + 8) * (1F - k);
            draw(g, e, x, y, s);
            y += (H + 3) * s;
            shown++;
        }
    }

    private static float ease(float t) {
        t = Math.max(0, Math.min(1, t));
        return 1F - (1F - t) * (1F - t) * (1F - t);
    }

    private static void draw(GuiGraphics g, Entry e, float x, float y, float s) {
        g.pose().pushPose();
        g.pose().translate(x, y, 800);
        g.pose().scale(s, s, 1);
        RenderSystem.enableBlend();
        g.blit(BG, 0, 0, 0, 0, W, H, W, H);
        Draw.item(g, Draw.stack(e.icon(), 1), 20, 22, 1.0F, false);
        g.drawString(Draw.font(), e.header(), 36, 8, 0x966014, false);
        String t = e.title();
        if (Draw.font().width(t) > 114) {
            while (t.length() > 1 && Draw.font().width(t + "…") > 114) {
                t = t.substring(0, t.length() - 1);
            }
            t = t + "…";
        }
        g.drawString(Draw.font(), t, 36, 18, 0x3A2616, false);
        g.drawString(Draw.font(), "+" + e.xp() + " XP", 36, 28, 0x428C24, false);
        if (!e.chapter().isEmpty()) {
            g.drawString(Draw.font(), e.chapter(), 150 - Draw.font().width(e.chapter()), 28, 0x785836, false);
        }
        g.pose().popPose();
    }

    private QuestToast() {
    }
}
