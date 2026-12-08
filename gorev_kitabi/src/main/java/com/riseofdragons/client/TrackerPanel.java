package com.riseofdragons.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.riseofdragons.ClientState;
import com.riseofdragons.QuestBook;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

/** Envanter acikken sol ustte takip edilen gorevler (en fazla 3). Oyun ekraninda gorunmez. */
public final class TrackerPanel {
    private static final ResourceLocation[] BG = {Draw.tex("tracker_1"), Draw.tex("tracker_2"), Draw.tex("tracker_3")};
    private static final int W = 156;
    private static final int INK = 0x3A2616;
    private static final int MUTE = 0x785836;
    private static final int COUNT = 0x428424;

    public static boolean shows(Screen screen) {
        return screen instanceof InventoryScreen || screen instanceof CreativeModeInventoryScreen;
    }

    /** Paneli cizer, altinin yuksekligini dondurur (bildirimler onun altindan baslar). */
    public static float render(GuiGraphics g, Screen screen) {
        List<QuestBook.Quest> rows = new ArrayList<>();
        for (String id : ClientConfig.pinned) {
            QuestBook.Quest q = QuestBook.get(id);
            if (q != null && !ClientState.done(id)) {
                rows.add(q);
            }
        }
        if (rows.isEmpty()) {
            return 4;
        }
        int n = Math.min(3, rows.size());
        int h = 24 + n * 30 + 6;
        // arayuz olceginden bagimsiz kucuk boy (bildirimle ayni)
        float s = QuestToast.scale();
        RenderSystem.enableBlend();
        g.pose().pushPose();
        g.pose().translate(4, 4, 400);
        g.pose().scale(s, s, 1);
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        g.blit(BG[n - 1], 0, 0, W, h, 0, 0, W, h, W, h);
        String head = "Takip Edilen Görevler";
        g.drawString(Draw.font(), head, (W - Draw.font().width(head)) / 2, 9, 0xF4E2BE, false);
        int y = 23;
        for (int i = 0; i < n; i++) {
            QuestBook.Quest q = rows.get(i);
            Draw.item(g, Draw.stack(q.icon, 1), 20, y + 11, 1F, false);
            String title = trim(q.title, 110);
            g.drawString(Draw.font(), title, 34, y, INK, false);
            String goal = trim(q.goal, 110);
            g.drawString(Draw.font(), goal, 34, y + 9, MUTE, false);
            int need = Math.max(1, q.task.count);
            int have = Math.min(need, ClientState.count(q.id));
            String cnt = have + "/" + need;
            int cw = Draw.font().width(cnt);
            int bw = W - 34 - 12 - cw - 5;
            int fw = Math.round((bw - 2) * (have / (float) need));
            g.fill(34, y + 20, 34 + bw, y + 24, 0xFF28180C);
            g.fill(35, y + 21, 34 + bw - 1, y + 23, 0xFF5A422A);
            if (fw > 0) {
                g.fill(35, y + 21, 35 + fw, y + 23, 0xFF60AA34);
                g.fill(35, y + 21, 35 + fw, y + 22, 0xFF96DC5A);
            }
            g.drawString(Draw.font(), cnt, W - 11 - cw, y + 18, COUNT, false);
            y += 30;
        }
        g.pose().popPose();
        return 4 + h * s + 4;
    }

    private static String trim(String s, int max) {
        if (Draw.font().width(s) <= max) {
            return s;
        }
        String t = s;
        while (t.length() > 1 && Draw.font().width(t + "…") > max) {
            t = t.substring(0, t.length() - 1);
        }
        return t + "…";
    }

    private TrackerPanel() {
    }
}
