package com.riseofdragons.client;

import com.riseofdragons.QuestBook;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.resources.ResourceLocation;

/** Sagdan kayarak gelen "GOREV TAMAMLANDI" kutusu (kitap derisi ve parsomen). */
public class QuestToast implements Toast {
    private static final ResourceLocation BG = Draw.tex("toast");
    private final String header;
    private final String title;
    private final String icon;
    private final int xp;
    private final String chapter;

    public QuestToast(QuestBook.Quest quest) {
        this("GÖREV TAMAMLANDI", quest.title, quest.icon, quest.xp, chapterLabel(quest));
    }

    public QuestToast(String header, String title, String icon, int xp, String chapter) {
        this.header = header;
        this.title = title;
        this.icon = icon;
        this.xp = xp;
        this.chapter = chapter;
    }

    private static String chapterLabel(QuestBook.Quest quest) {
        QuestBook.Chapter c = QuestBook.chapterOf(quest.id);
        return c == null ? "" : c.numeral + ". Bölüm";
    }

    @Override
    public int width() {
        return 160;
    }

    @Override
    public int height() {
        return 44;
    }

    @Override
    public Visibility render(GuiGraphics g, ToastComponent component, long time) {
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        g.blit(BG, 0, 0, 0, 0, 160, 44, 160, 44);
        Draw.item(g, Draw.stack(icon, 1), 20, 22, 1.0F, false);
        g.drawString(Draw.font(), header, 36, 8, 0x966014, false);
        String t = title;
        while (t.length() > 1 && Draw.font().width(t) > 114) {
            t = t.substring(0, t.length() - 1);
        }
        if (!t.equals(title)) {
            t = t.substring(0, Math.max(1, t.length() - 1)) + "…";
        }
        g.drawString(Draw.font(), t, 36, 18, 0x3A2616, false);
        g.drawString(Draw.font(), "+" + xp + " XP", 36, 28, 0x428C24, false);
        if (!chapter.isEmpty()) {
            g.drawString(Draw.font(), chapter, 150 - Draw.font().width(chapter), 28, 0x785836, false);
        }
        return time >= 5000L ? Visibility.HIDE : Visibility.SHOW;
    }
}
