package com.riseofdragons.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import com.riseofdragons.ClientState;
import com.riseofdragons.QuestBook;
import com.riseofdragons.client.jei.JeiBridge;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4fStack;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * Uc panelli gorev kitabi. Her sey tasarim gorselinin (1658x949) koordinatlarinda cizilir.
 * Yan paneller iceri dogru egiktir (gercek perspektif); kitap esyayla acilinca kapaklar donerek acilir.
 */
public class QuestScreen extends Screen {
    // ---------------------------------------------------------------- geometri (tasarim pikseli)
    private static final float FIT_CX = 829;
    private static final float FIT_CY = 489;
    private static final float FIT_W = 1560;
    private static final float FIT_H = 886;

    private static final float BX0 = 62;
    private static final float SL = 518;
    private static final float SR = 1140;
    private static final float BX1 = 1596;
    private static final float BY0 = 78;
    private static final float BY1 = 899;
    private static final float PH = BY1 - BY0;
    private static final float PW = 456;
    private static final float DW = 311;
    private static final float TH0 = 17.2F;
    private static final float K = (float) (0.03 / Math.sin(Math.toRadians(TH0)));
    private static final float COS0 = (float) Math.cos(Math.toRadians(TH0));

    private static final int CX = 829;
    private static final int VX0 = 548;
    private static final int VX1 = 1112;
    private static final int VY0 = 405;
    private static final int VY1 = 868;

    // ---------------------------------------------------------------- dokular
    private static final ResourceLocation CENTER = Draw.tex("book_center");
    private static final ResourceLocation LEFT = Draw.tex("book_left");
    private static final ResourceLocation RIGHT = Draw.tex("book_right");
    private static final ResourceLocation DOOR_L = Draw.tex("door_left");
    private static final ResourceLocation DOOR_R = Draw.tex("door_right");
    private static final ResourceLocation GLINT = Draw.tex("glint");
    private static final ResourceLocation GLOW = Draw.tex("glow");
    private static final ResourceLocation CHAPTERS = Draw.tex("chapters");
    private static final ResourceLocation BAND = Draw.tex("band");
    private static final ResourceLocation SECTION = Draw.tex("section");
    private static final ResourceLocation NODE_GRAY = Draw.tex("node_gray");
    private static final ResourceLocation NODE_GOLD = Draw.tex("node_gold");
    private static final ResourceLocation NODE_GREEN = Draw.tex("node_green");
    private static final ResourceLocation CHECK = Draw.tex("check");
    private static final ResourceLocation PIPE = Draw.tex("pipe");
    private static final ResourceLocation COLLAR = Draw.tex("collar");
    private static final ResourceLocation FADE_TOP = Draw.tex("fade_top");
    private static final ResourceLocation FADE_BOT = Draw.tex("fade_bot");
    private static final ResourceLocation TITLE_FRAME = Draw.tex("title_frame");
    private static final ResourceLocation SCENE = Draw.tex("scene");
    private static final ResourceLocation BTN_HINT = Draw.tex("btn_hint");
    private static final ResourceLocation BTN_TRACK = Draw.tex("btn_track");
    private static final ResourceLocation PLAQUE_GOALS = Draw.tex("plaque_goals");
    private static final ResourceLocation PLAQUE_REWARDS = Draw.tex("plaque_rewards");
    private static final ResourceLocation QBOX = Draw.tex("qbox");
    private static final ResourceLocation SLOT = Draw.tex("slot");
    private static final ResourceLocation BAR = Draw.tex("bar");
    private static final ResourceLocation DIVIDER = Draw.tex("divider");
    private static final ResourceLocation XPBOX = Draw.tex("xpbox");

    // ---------------------------------------------------------------- renkler
    private static final int INK = 0x3A2614;
    private static final int INK_SOFT = 0x6E4C2A;
    private static final int CREAM = 0xF4E6CA;
    private static final int GOLD = 0xF0C878;
    private static final int GREEN = 0x3C8C14;
    private static final int XP_GREEN = 0x86F02E;

    // ---------------------------------------------------------------- animasyon
    private enum Phase { OPENING, OPEN, CLOSING }

    private static final long T_FADE = 220;
    private static final long T_GLINT = 520;
    private static final long T_DOOR = 700;
    private static final long T_LAG = 100;
    private static final long T_CLOSE_DOOR = 440;
    private static final long T_CLOSE_LAG = 70;
    private static final long T_CLOSE_FADE = 170;

    private final boolean animated;
    private boolean closeNow;
    private Phase phase;
    private long phaseStart;
    private boolean clicked;
    private boolean soundPlayed;

    // ---------------------------------------------------------------- durum
    private static int chapterIndex = 0;
    private static final float[] SCROLLS = new float[16];
    private static final String[] SELECTED = new String[16];

    private TreeLayout layout;
    private float scroll;
    private float baseK;
    private float k;
    private float ox;
    private float oy;
    private Persp left;
    private Persp right;
    private boolean draggingContent;
    private boolean draggingThumb;
    private double dragStartY;
    private float dragStartScroll;
    private boolean dragMoved;
    private QuestBook.Quest hovered;
    private boolean hintShown;
    private String hintFor;

    /** animated: esyayla acildiysa kapaklar donerek acilir; tusla acildiysa aninda acik gelir. */
    public QuestScreen(boolean animated) {
        super(Component.literal("Görev Kitabı"));
        this.animated = animated;
        this.phase = animated ? Phase.OPENING : Phase.OPEN;
        this.phaseStart = System.currentTimeMillis();
    }

    @Override
    protected void init() {
        baseK = Math.min(width * 0.98F / FIT_W, height * 0.98F / FIT_H);
        if (chapterIndex >= QuestBook.chapters.size()) {
            chapterIndex = 0;
        }
        if (layout == null) {
            loadChapter(chapterIndex);
        }
        if (!soundPlayed) {
            soundPlayed = true;
            play(SoundEvents.BOOK_PUT, 1.0F, 1.0F);
        }
    }

    // ---------------------------------------------------------------- bolum / secim

    private void selectChapter(int index) {
        SCROLLS[chapterIndex % 16] = scroll;
        loadChapter(index);
    }

    private void loadChapter(int index) {
        chapterIndex = index;
        layout = TreeLayout.build(QuestBook.chapters.get(index), CX);
        scroll = SCROLLS[index % 16];
        clampScroll();
        if (SELECTED[index % 16] == null || QuestBook.get(SELECTED[index % 16]) == null) {
            String pick = null;
            for (TreeLayout.Node n : layout.nodes) {
                if (!ClientState.done(n.quest().id)) {
                    pick = n.quest().id;
                    break;
                }
            }
            if (pick == null && !layout.nodes.isEmpty()) {
                pick = layout.nodes.get(0).quest().id;
            }
            SELECTED[index % 16] = pick;
            if (pick != null) {
                scrollTo(pick);
            }
        }
    }

    private void scrollTo(String id) {
        for (TreeLayout.Node n : layout.nodes) {
            if (n.quest().id.equals(id)) {
                float vh = VY1 - VY0;
                if (n.y() - scroll < 60 || n.y() - scroll > vh - 60) {
                    scroll = n.y() - vh / 2F;
                    clampScroll();
                }
                return;
            }
        }
    }

    private QuestBook.Quest selected() {
        String id = SELECTED[chapterIndex % 16];
        return id == null ? null : QuestBook.get(id);
    }

    private float maxScroll() {
        return Math.max(0, layout.height - (VY1 - VY0));
    }

    private void clampScroll() {
        scroll = Math.max(0, Math.min(maxScroll(), scroll));
    }

    private static int[] chapterCount(QuestBook.Chapter c) {
        int done = 0;
        int all = 0;
        for (QuestBook.Section s : c.sections) {
            for (String id : s.quests) {
                all++;
                if (ClientState.done(id)) {
                    done++;
                }
            }
        }
        return new int[]{done, all};
    }

    private static final java.util.Set<String> ITEM_TASKS = java.util.Set.of(
            "has", "distinct", "all", "wear", "armor", "place", "use");
    private static final java.util.Set<String> ITEM_STATS = java.util.Set.of("crafted", "picked_up", "used", "mined");

    /** Tarifi acilacak esya: yalnizca gercekten esya isteyen gorevlerde; boss oldur, biyom bul gibi gorevlerde null. */
    static String recipeItem(QuestBook.Quest q) {
        if (q.item != null && !q.item.isEmpty() && Draw.exists(q.item)) {
            return q.item;
        }
        if (q.task == null || q.task.items == null) {
            return null;
        }
        boolean itemTask = ITEM_TASKS.contains(q.task.type)
                || ("stat".equals(q.task.type) && ITEM_STATS.contains(q.task.stat));
        if (!itemTask) {
            return null;
        }
        for (String first : q.task.items) {
            if (first.indexOf(':') > 0 && !first.contains("*") && !first.startsWith("#") && !first.contains("|")
                    && Draw.exists(first)) {
                return first;
            }
        }
        return null;
    }

    private void showRecipe(QuestBook.Quest q) {
        String id = recipeItem(q);
        if (id == null) {
            notice("Bu görevin tarifi yok");
            return;
        }
        if (JeiBridge.show(Draw.stack(id, 1))) {
            click();
        } else {
            notice("Tarif için JEI gerekli");
        }
    }

    private String noticeText;
    private long noticeUntil;

    private void notice(String text) {
        noticeText = text;
        noticeUntil = System.currentTimeMillis() + 1600;
        Minecraft.getInstance().getSoundManager().play(
                SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), 0.6F, 0.33F));
    }

    private void renderNotice(GuiGraphics g) {
        long left = noticeUntil - System.currentTimeMillis();
        if (noticeText == null || left <= 0) {
            return;
        }
        float a = Math.min(1F, left / 300F);
        int w = Draw.font().width(noticeText) + 16;
        int x = (width - w) / 2;
        int y = height - 34;
        int alpha = Math.round(a * 230) << 24;
        g.pose().pushPose();
        g.pose().translate(0, 0, 1400);
        g.fill(x, y, x + w, y + 18, alpha | 0x1C130C);
        g.fill(x, y, x + w, y + 1, alpha | 0x8A6A30);
        g.fill(x, y + 17, x + w, y + 18, alpha | 0x8A6A30);
        g.drawString(Draw.font(), noticeText, x + 8, y + 5, (Math.max(4, Math.round(a * 255)) << 24) | 0xF0C878, false);
        g.pose().popPose();
    }

    /** Hedef yuvasinda gosterilecek esya: gorevin istedigi ilk duz esya, yoksa gorev ikonu. */
    private static String goalItem(QuestBook.Quest q) {
        if (q.item != null && !q.item.isEmpty()) {
            return q.item;
        }
        if (q.task != null && q.task.items != null && !q.task.items.isEmpty()) {
            String first = q.task.items.get(0);
            if (first.indexOf(':') > 0 && !first.contains("*") && !first.startsWith("#") && !first.contains("|")
                    && Draw.exists(first)) {
                return first;
            }
        }
        return q.icon;
    }

    // ---------------------------------------------------------------- animasyon durumu

    private static float ease(float t) {
        t = Math.max(0, Math.min(1, t));
        return (float) (0.5 - 0.5 * Math.cos(Math.PI * t));
    }

    /** {sol aci, sag aci, olcek, saydamlik, parilti} */
    private float[] animState() {
        long t = System.currentTimeMillis() - phaseStart;
        if (phase == Phase.OPEN) {
            return new float[]{TH0, TH0, 1F, 1F, 0F};
        }
        if (phase == Phase.OPENING) {
            float fade = Math.min(1F, t / (float) T_FADE);
            float scale = 0.9F + 0.1F * ease(fade);
            float glint = 0;
            if (t > T_FADE && t < T_GLINT) {
                glint = (float) Math.sin(Math.PI * (t - T_FADE) / (double) (T_GLINT - T_FADE));
                if (!clicked && t > (T_FADE + T_GLINT) / 2) {
                    clicked = true;
                    play(SoundEvents.LEVER_CLICK, 1.35F, 0.6F);
                }
            }
            float tr = 180 - (180 - TH0) * ease((t - T_GLINT) / (float) T_DOOR);
            float tl = 180 - (180 - TH0) * ease((t - T_GLINT - T_LAG) / (float) T_DOOR);
            if (t >= T_GLINT + T_LAG + T_DOOR) {
                phase = Phase.OPEN;
                return new float[]{TH0, TH0, 1F, 1F, 0F};
            }
            return new float[]{tl, tr, scale, ease(fade), glint};
        }
        // kapanis: once sol kapak, sonra sag; ardindan solarak kaybolur
        float tl = TH0 + (180 - TH0) * ease(t / (float) T_CLOSE_DOOR);
        float tr = TH0 + (180 - TH0) * ease((t - T_CLOSE_LAG) / (float) T_CLOSE_DOOR);
        long fadeStart = T_CLOSE_DOOR + T_CLOSE_LAG;
        float f = Math.max(0, Math.min(1, (t - fadeStart) / (float) T_CLOSE_FADE));
        if (t >= fadeStart + T_CLOSE_FADE) {
            closeNow = true;
            return new float[]{180, 180, 0.9F, 0F, 0F};
        }
        return new float[]{tl, tr, 1F - 0.1F * f, 1F - f, 0F};
    }

    // ---------------------------------------------------------------- cizim

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        float[] st = animState();
        if (closeNow) {
            return;
        }
        renderTransparentBackground(g);
        pendingItemTooltip = null;
        recipeHover = null;
        float tl = st[0];
        float tr = st[1];
        float alpha = st[3];
        k = baseK * st[2];
        ox = width / 2F - FIT_CX * k;
        oy = height / 2F - FIT_CY * k;
        boolean live = phase == Phase.OPEN;
        float mx = (float) ((mouseX - ox) / k);
        float my = (float) ((mouseY - oy) / k);
        hovered = null;
        left = null;
        right = null;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        // orta panel
        g.pose().pushPose();
        g.pose().translate(ox, oy, 0);
        g.pose().scale(k, k, 1);
        Draw.color(1F, 1F, 1F, alpha);
        blit(g, CENTER, 518, 52, 622, 866, 0, 0, 622, 866, 622, 866);
        boolean closed = tl > 179.9F && tr > 179.9F;
        if (!closed) {
            renderCenter(g, mx, my, live, alpha);
        }
        float over = Math.max(tl, tr);
        if (over > 90 && !closed) {
            int a = Math.round(120 * Math.min(1F, (over - 90) / 60F) * alpha);
            g.pose().pushPose();
            g.pose().translate(0, 0, 520);
            g.fill(Math.round(SL), Math.round(BY0), Math.round(SR), Math.round(BY1), a << 24);
            g.pose().popPose();
        }
        g.pose().popPose();

        // kapaklar / yan paneller: once daha acik olan, sonra ustteki
        if (tl <= tr) {
            renderWing(g, -1, tl, alpha, mx, my, live);
            renderWing(g, 1, tr, alpha, mx, my, live);
        } else {
            renderWing(g, 1, tr, alpha, mx, my, live);
            renderWing(g, -1, tl, alpha, mx, my, live);
        }

        // yakut parlamasi
        if (st[4] > 0.01F) {
            g.pose().pushPose();
            g.pose().translate(ox, oy, 0);
            g.pose().scale(k, k, 1);
            g.pose().translate(0, 0, 1200);
            RenderSystem.enableBlend();
            RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
            Draw.color(1F, 1F, 1F, st[4] * alpha);
            int s = Math.round(110 + 60 * st[4]);
            blit(g, GLINT, 829 - s / 2, 486 - s / 2, s, s, 0, 0, 96, 96, 96, 96);
            g.flush();
            RenderSystem.defaultBlendFunc();
            g.pose().popPose();
        }
        Draw.color(1F, 1F, 1F, 1F);
        renderNotice(g);

        g.pose().pushPose();
        g.pose().translate(0, 0, 1300);
        if (live && hovered != null) {
            renderHover(g, hovered, mouseX, mouseY);
        } else if (live && pendingItemTooltip != null && !pendingItemTooltip.isEmpty()) {
            g.renderTooltip(Draw.font(), pendingItemTooltip, mouseX, mouseY);
        }
        g.pose().popPose();
    }

    @Override
    public void tick() {
        super.tick();
        if (closeNow && minecraft != null) {
            minecraft.setScreen(null);
        }
    }

    /** side: -1 sol, +1 sag. theta: 180 = kapali (ortanin ustunde), TH0 = acik. */
    private void renderWing(GuiGraphics g, int side, float theta, float alpha, float mx, float my, boolean live) {
        double rad = Math.toRadians(theta);
        float c = (float) Math.cos(rad);
        float s = (float) Math.sin(rad);
        boolean door = theta > 90;
        float w = door ? DW : PW;
        float hx = side < 0 ? SL : SR;
        float free = hx + side * w * c;
        if (Math.abs(free - hx) < 0.5F) {
            return;
        }
        float e = PH * K * s;
        float[] src;
        float[] dst;
        if (door) {
            float far = side < 0 ? DW : -DW;
            src = new float[]{0, BY0, far, BY0, far, BY1, 0, BY1};
            dst = new float[]{hx, BY0, free, BY0 - e, free, BY1 + e, hx, BY1};
        } else if (side < 0) {
            src = new float[]{BX0, BY0, SL, BY0, SL, BY1, BX0, BY1};
            dst = new float[]{free, BY0 - e, SL, BY0, SL, BY1, free, BY1 + e};
        } else {
            src = new float[]{SR, BY0, BX1, BY0, BX1, BY1, SR, BY1};
            dst = new float[]{SR, BY0, free, BY0 - e, free, BY1 + e, SR, BY1};
        }
        Persp p = Persp.of(src, dst);
        if (p == null) {
            return;
        }
        float bright = door ? 0.55F + 0.45F * Math.abs(c)
                : 0.62F + 0.38F * Math.min(1F, Math.abs(c) / COS0);

        Matrix4fStack mv = RenderSystem.getModelViewStack();
        mv.pushMatrix();
        mv.translate(ox, oy, 0);
        mv.scale(k, k, 1);
        mv.mul(p.matrix());
        RenderSystem.applyModelViewMatrix();
        g.pose().pushPose();
        g.pose().translate(0, 0, 600);
        try {
            if (door) {
                // kapak dokusu: mentese tarafi govde kenari
                if (side < 0) {
                    Draw.color(bright, bright, bright, alpha);
                    blit(g, DOOR_L, -14, Math.round(BY0 - 11), 325, 846, 0, 0, 325, 846, 325, 846);
                } else {
                    Draw.color(bright, bright, bright, alpha);
                    blit(g, DOOR_R, -311, Math.round(BY0 - 11), 326, 846, 0, 0, 326, 846, 326, 846);
                }
            } else {
                wingShade = bright;
                wingMode = true;
                wingAlpha = alpha;
                wingHinge = hx;
                ResourceLocation tex = side < 0 ? LEFT : RIGHT;
                int x0 = side < 0 ? 30 : 1140;
                int strips = 16;
                int sw = 488 / strips + 1;
                for (int i = 0; i < strips; i++) {
                    int sx = i * sw;
                    int ww = Math.min(sw, 488 - sx);
                    if (ww <= 0) {
                        break;
                    }
                    shade(x0 + sx + ww / 2F);
                    blit(g, tex, x0 + sx, 52, ww, 866, sx, 0, ww, 866, 488, 866);
                }
                float fmx = Float.NaN;
                float fmy = Float.NaN;
                if (live) {
                    float[] f = p.invert(mx, my);
                    fmx = f[0];
                    fmy = f[1];
                    if (side < 0) {
                        left = p;
                    } else {
                        right = p;
                    }
                }
                if (side < 0) {
                    renderLeft(g, fmx, fmy);
                } else {
                    renderRight(g, fmx, fmy);
                }
            }
            g.flush();
        } finally {
            wingMode = false;
            g.pose().popPose();
            Draw.color(1F, 1F, 1F, 1F);
            mv.popMatrix();
            RenderSystem.applyModelViewMatrix();
        }
    }

    private float wingShade = 1F;
    private boolean wingMode;

    /**
     * Egik panellerde parsomen, cerceve, yazi ve esya ayni derinlikte ust uste binince ekran karti
     * hangisinin onde oldugunu karistiriyordu (kopuk harfler, cizgili resimler). Her cizim biraz one alinir.
     */
    private void lift(GuiGraphics g) {
        if (wingMode) {
            g.pose().translate(0, 0, 2);
        }
    }

    private void text(GuiGraphics g, String s, float x, float y, float size, int color, boolean shadow, int align) {
        lift(g);
        Draw.text(g, s, x, y, size, color, shadow, align);
    }

    private void para(GuiGraphics g, String s, float x, float y, float w, float h, float size, int color,
                      boolean shadow) {
        lift(g);
        Draw.paragraph(g, s, x, y, w, h, size, color, shadow);
    }

    private void item(GuiGraphics g, ItemStack stack, float x, float y, float size, boolean deco) {
        lift(g);
        Draw.item(g, stack, x, y, size, deco);
    }

    private void fill(GuiGraphics g, int x0, int y0, int x1, int y1, int color) {
        lift(g);
        g.fill(x0, y0, x1, y1, color);
    }
    private float wingAlpha = 1F;
    private float wingHinge = SL;

    /** Yan panelde dis kenara dogru hafif kararma (tasarimdaki egim golgesi). */
    private void shade(float x) {
        float t = Math.min(1F, Math.abs(x - wingHinge) / PW);
        float b = wingShade * (1F - 0.13F * t);
        Draw.color(b, b, b, wingAlpha);
    }

    // ---------------------------------------------------------------- orta panel

    private void renderCenter(GuiGraphics g, float mx, float my, boolean live, float alpha) {
        QuestBook.Chapter c = QuestBook.chapters.get(chapterIndex);
        // serit: bolum ikonu ve rakam
        blit(g, CHAPTERS, 583, 289, 44, 44, chapterIndex * 46 + 3, 71, 40, 40, 506, 114);
        float ns = Draw.fit(c.numeral, 2.5F, 48);
        Draw.text(g, c.numeral, 606, 352 - 4 * ns, ns, CREAM, true, 1);
        // baslik plakasi
        float ts = Draw.fit(c.title, 2.9F, 236);
        Draw.text(g, c.title, 654, 326 - 4 * ts, ts, INK, false, 0);
        renderTree(g, mx, my, live, alpha);
    }

    private void scissor(GuiGraphics g, float x0, float y0, float x1, float y1) {
        g.pose().pushPose();
        g.pose().setIdentity();
        g.enableScissor(Math.round(ox + x0 * k), Math.round(oy + y0 * k), Math.round(ox + x1 * k),
                Math.round(oy + y1 * k));
        g.pose().popPose();
    }

    private void renderTree(GuiGraphics g, float mx, float my, boolean live, float alpha) {
        QuestBook.Quest sel = selected();
        boolean inView = live && mx >= VX0 && mx <= VX1 && my >= VY0 && my <= VY1;
        scissor(g, VX0, VY0, VX1, VY1);
        g.pose().pushPose();
        g.pose().translate(0, VY0 - scroll, 0);
        float top = scroll - 80;
        float bottom = scroll + (VY1 - VY0) + 80;
        for (TreeLayout.Header h : layout.headers) {
            if (h.y() + 50 < top || h.y() > bottom) {
                continue;
            }
            blit(g, SECTION, CX - 223, Math.round(h.y()), 440, 50, 0, 0, 440, 50, 440, 50);
            float s = Draw.fit(h.title(), 2.2F, 250);
            Draw.text(g, h.title(), CX, h.y() + 22 - 4 * s, s, CREAM, true, 1);
        }
        for (TreeLayout.Link l : layout.links) {
            TreeLayout.Node a = layout.nodes.get(l.a());
            TreeLayout.Node b = layout.nodes.get(l.b());
            if (Math.max(a.y(), b.y()) < top || Math.min(a.y(), b.y()) > bottom) {
                continue;
            }
            pipe(g, a, b);
        }
        float cmy = my - VY0 + scroll;
        for (TreeLayout.Node n : layout.nodes) {
            if (n.y() < top || n.y() > bottom) {
                continue;
            }
            String id = n.quest().id;
            boolean isSel = sel != null && sel.id.equals(id);
            boolean done = ClientState.done(id);
            boolean hov = inView && Math.abs(mx - n.x()) <= 36 && Math.abs(cmy - n.y()) <= 34;
            if (hov) {
                hovered = n.quest();
            }
            if (hov || isSel) {
                Draw.color(1F, 1F, 1F, (isSel ? 0.55F : 0.4F) * alpha);
                blit(g, GLOW, Math.round(n.x() - 66), Math.round(n.y() - 66), 132, 132, 0, 0, 96, 96, 96, 96);
                Draw.color(1F, 1F, 1F, alpha);
            }
            ResourceLocation frame = isSel ? NODE_GOLD : (done ? NODE_GREEN : NODE_GRAY);
            blit(g, frame, Math.round(n.x() - 38), Math.round(n.y() - 35), 76, 70, 0, 0, 76, 70, 76, 70);
            Draw.item(g, Draw.stack(n.quest().icon, 1), n.x(), n.y(), 2.4F, false);
            if (done) {
                g.pose().pushPose();
                g.pose().translate(0, 0, 450);
                blit(g, CHECK, Math.round(n.x() + 11), Math.round(n.y() + 9), 31, 31, 0, 0, 31, 31, 31, 31);
                g.pose().popPose();
            }
            if (ClientConfig.isPinned(id) && !done) {
                g.pose().pushPose();
                g.pose().translate(0, 0, 450);
                pinMark(g, n.x() - 33, n.y() - 31);
                g.pose().popPose();
            }
        }
        g.pose().popPose();
        g.disableScissor();
        g.pose().pushPose();
        g.pose().translate(0, 0, 500);
        blit(g, FADE_TOP, VX0, VY0, 564, 24, 0, 0, 564, 24, 564, 24);
        blit(g, FADE_BOT, VX0, VY1 - 24, 564, 24, 0, 0, 564, 24, 564, 24);
        scrollbar(g);
        g.pose().popPose();
    }

    /** Takip edilen gorev isareti: kucuk altin rozet. */
    private static void pinMark(GuiGraphics g, float x, float y) {
        int x0 = Math.round(x);
        int y0 = Math.round(y);
        g.fill(x0, y0, x0 + 14, y0 + 14, 0xFF3A1A08);
        g.fill(x0 + 2, y0 + 2, x0 + 12, y0 + 12, 0xFFE0A030);
        g.fill(x0 + 4, y0 + 4, x0 + 10, y0 + 10, 0xFFB01818);
        g.fill(x0 + 4, y0 + 4, x0 + 7, y0 + 7, 0xFFF06060);
    }

    private void pipe(GuiGraphics g, TreeLayout.Node a, TreeLayout.Node b) {
        float dx = b.x() - a.x();
        float dy = b.y() - a.y();
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        if (len < 1) {
            return;
        }
        g.pose().pushPose();
        g.pose().translate(a.x(), a.y(), 0);
        g.pose().mulPose(Axis.ZP.rotation((float) Math.atan2(dy, dx)));
        int L = Math.round(len);
        for (int x = 0; x < L; x += 32) {
            int w = Math.min(32, L - x);
            blit(g, PIPE, x, -8, w, 17, 0, 0, w, 17, 32, 17);
        }
        float edge = 33;
        if (len > edge * 2 + 20) {
            g.pose().pushPose();
            g.pose().translate(edge, 0, 0);
            g.pose().mulPose(Axis.ZP.rotationDegrees(-90));
            blit(g, COLLAR, -13, 0, 27, 17, 0, 0, 27, 17, 27, 17);
            g.pose().popPose();
            g.pose().pushPose();
            g.pose().translate(len - edge, 0, 0);
            g.pose().mulPose(Axis.ZP.rotationDegrees(90));
            blit(g, COLLAR, -13, 0, 27, 17, 0, 0, 27, 17, 27, 17);
            g.pose().popPose();
        }
        g.pose().popPose();
    }

    private static final int TRACK_X = 1100;

    private float[] thumb() {
        float track = VY1 - VY0 - 24;
        float vh = VY1 - VY0;
        float h = Math.max(40, Math.min(track, track * vh / Math.max(vh, layout.height)));
        float max = maxScroll();
        float y = VY0 + 12 + (max <= 0 ? 0 : (track - h) * scroll / max);
        return new float[]{y, h};
    }

    private void scrollbar(GuiGraphics g) {
        if (maxScroll() <= 0) {
            return;
        }
        float[] t = thumb();
        int y0 = Math.round(t[0]);
        int y1 = Math.round(t[0] + t[1]);
        g.fill(TRACK_X + 1, VY0 + 12, TRACK_X + 5, VY1 - 12, 0x30402010);
        g.fill(TRACK_X, y0, TRACK_X + 6, y1, 0xFF4A2A10);
        g.fill(TRACK_X + 1, y0 + 1, TRACK_X + 5, y1 - 1, 0xFFB07A34);
        g.fill(TRACK_X + 1, y0 + 1, TRACK_X + 3, y1 - 1, 0xFFE0B060);
    }

    // ---------------------------------------------------------------- sol panel (bolumler)

    private static float rowY(int i) {
        return 268 + i * 38.2F;
    }

    private void renderLeft(GuiGraphics g, float fmx, float fmy) {
        List<QuestBook.Chapter> chapters = QuestBook.chapters;
        int n = Math.min(chapters.size(), 11);
        for (int i = 0; i < n; i++) {
            QuestBook.Chapter c = chapters.get(i);
            float cy = rowY(i);
            boolean sel = i == chapterIndex;
            boolean hov = !sel && fmx >= 136 && fmx <= 448 && fmy >= cy - 19 && fmy <= cy + 19;
            int[] cnt = chapterCount(c);
            boolean complete = cnt[1] > 0 && cnt[0] >= cnt[1];
            if (sel) {
                shade(290);
                blit(g, BAND, 128, Math.round(cy - 22), 326, 42, 0, 0, 326, 42, 326, 42);
            } else {
                if (hov) {
                    fill(g,136, Math.round(cy - 18), 448, Math.round(cy + 18), 0x1E3A1A08);
                }
                if (i < n - 1 && i + 1 != chapterIndex) {
                    shade(290);
                    fill(g,140, Math.round(cy + 19), 443, Math.round(cy + 20), 0x50503418);
                }
            }
            shade(162);
            blit(g, CHAPTERS, 145, Math.round(cy - 17), 34, 34, i * 34, complete ? 0 : 34, 34, 34, 506, 114);
            int textColor = sel ? CREAM : INK;
            int countColor = sel ? GOLD : INK_SOFT;
            shade(201);
            float ns = Draw.fit(c.numeral, 2.0F, 34);
            text(g, c.numeral, 201, cy - 4 * ns, ns, textColor, sel, 1);
            shade(330);
            String count = cnt[0] + " / " + cnt[1];
            float s = 1.9F;
            float maxW = 205;
            if (Draw.font().width(c.title) * s <= maxW) {
                text(g, c.title, 240, cy - 15, s, textColor, sel, 0);
                text(g, count, 240, cy + 1, s * 0.92F, countColor, sel, 0);
            } else {
                int cut = c.title.lastIndexOf(' ');
                String a = cut > 0 ? c.title.substring(0, cut) : c.title;
                String b = cut > 0 ? c.title.substring(cut + 1) : "";
                text(g, a, 240, cy - 15, Draw.fit(a, s, maxW), textColor, sel, 0);
                float sb = Math.min(s, maxW * 0.6F / Math.max(1, Draw.font().width(b)));
                text(g, b, 240, cy + 1, sb, textColor, sel, 0);
                text(g, count, 444, cy + 1, s * 0.92F, countColor, sel, 2);
            }
        }
    }

    private int leftRowAt(float fx, float fy) {
        int n = Math.min(QuestBook.chapters.size(), 11);
        for (int i = 0; i < n; i++) {
            float cy = rowY(i);
            if (fx >= 130 && fx <= 452 && fy >= cy - 19 && fy <= cy + 19) {
                return i;
            }
        }
        return -1;
    }

    // ---------------------------------------------------------------- sag panel (gorev ayrintisi)

    private static boolean in(float x, float y, float x0, float y0, float x1, float y1) {
        return x >= x0 && x <= x1 && y >= y0 && y <= y1;
    }

    private void renderRight(GuiGraphics g, float fmx, float fmy) {
        QuestBook.Quest q = selected();
        if (q == null) {
            return;
        }
        if (!q.id.equals(hintFor)) {
            hintFor = q.id;
            hintShown = false;
        }
        boolean done = ClientState.done(q.id);
        ItemStack icon = Draw.stack(q.icon, 1);

        // baslik
        shade(1244);
        blit(g, TITLE_FRAME, 1209, 279, 70, 61, 0, 0, 70, 61, 70, 61);
        item(g, icon, 1244, 309.5F, 2.3F, false);
        shade(1400);
        float ts = Draw.fit(q.title, 2.45F, 262);
        text(g, q.title, 1283, 311 - 4 * ts, ts, INK, false, 0);

        // sahne: duvardaki cerceve
        shade(1380);
        blit(g, SCENE, 1213, 346, 333, 112, 0, 0, 333, 112, 333, 112);
        item(g, icon, 1381, 402.5F, 2.2F, false);
        if (hintShown) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 450);
            fill(g,1221, 353, 1538, 451, 0xE81C130C);
            fill(g,1221, 353, 1538, 354, 0xFF8A6A30);
            fill(g,1221, 450, 1538, 451, 0xFF8A6A30);
            text(g, "İpucu", 1232, 359, 1.6F, GOLD, true, 0);
            String hint = q.hint == null || q.hint.isEmpty() ? "Bu görev için ipucu yok." : q.hint;
            para(g, hint, 1232, 377, 296, 68, 1.65F, CREAM, false);
            g.pose().popPose();
        }

        // aciklama
        shade(1380);
        para(g, q.desc, 1218, 472, 320, 58, 1.75F, INK, false);

        // takip ve ipucu dugmeleri
        boolean pinned = ClientConfig.isPinned(q.id);
        boolean full = !pinned && ClientConfig.pinned.size() >= ClientConfig.MAX_PINNED;
        boolean trackOn = !done && !full;
        boolean hovTrack = trackOn && in(fmx, fmy, 1218, 534, 1370, 564);
        shade(1294);
        if (!trackOn) {
            Draw.color(0.6F * wingShade, 0.6F * wingShade, 0.6F * wingShade, wingAlpha);
        } else if (hovTrack) {
            Draw.color(Math.min(1.25F, wingShade * 1.25F), Math.min(1.25F, wingShade * 1.25F),
                    Math.min(1.25F, wingShade * 1.25F), wingAlpha);
        }
        blit(g, BTN_TRACK, 1218, 532, 152, 34, 0, 0, 152, 34, 152, 34);
        shade(1294);
        String trackText = done ? "Tamamlandı" : pinned ? "Takibi bırak"
                : full ? "Takip dolu (3/3)" : "Takip et";
        float bs = Draw.fit(trackText, 1.6F, 130);
        text(g, trackText, 1294, 549 - 4 * bs, bs, trackOn ? CREAM : 0xB0A090, true, 1);

        boolean hovHint = in(fmx, fmy, 1374, 534, 1544, 564);
        shade(1459);
        if (hovHint) {
            Draw.color(Math.min(1.25F, wingShade * 1.25F), Math.min(1.25F, wingShade * 1.25F),
                    Math.min(1.25F, wingShade * 1.25F), wingAlpha);
        }
        blit(g, BTN_HINT, 1372, 532, 174, 34, 0, 0, 174, 34, 174, 34);
        shade(1459);
        String hintText = hintShown ? "İpucunu gizle" : "İpucunu göster";
        float hs = Draw.fit(hintText, 1.6F, 150);
        text(g, hintText, 1459, 549 - 4 * hs, hs, CREAM, true, 1);

        // gorev hedefleri
        shade(1338);
        blit(g, PLAQUE_GOALS, 1214, 572, 247, 37, 0, 0, 247, 37, 247, 37);
        text(g, "Görev Hedefleri", 1338, 590 - 4 * 1.7F, 1.7F, CREAM, true, 1);
        shade(1488);
        fill(g,1463, 589, 1512, 591, 0x90402810);
        shade(1530);
        boolean hovQ = in(fmx, fmy, 1514, 575, 1546, 604);
        if (hovQ) {
            Draw.color(Math.min(1.25F, wingShade * 1.3F), Math.min(1.25F, wingShade * 1.3F),
                    Math.min(1.25F, wingShade * 1.3F), wingAlpha);
        }
        blit(g, QBOX, 1514, 575, 32, 29, 0, 0, 32, 29, 32, 29);

        shade(1260);
        boolean hovSlot = in(fmx, fmy, 1229, 616, 1291, 677);
        if (hovSlot) {
            Draw.color(Math.min(1.2F, wingShade * 1.2F), Math.min(1.2F, wingShade * 1.2F),
                    Math.min(1.2F, wingShade * 1.2F), wingAlpha);
        }
        blit(g, SLOT, 1229, 616, 62, 61, 0, 0, 62, 61, 62, 61);
        shade(1260);
        ItemStack goalStack = Draw.stack(goalItem(q), 1);
        item(g, goalStack, 1260, 646.5F, 2.3F, false);
        shade(1400);
        para(g, q.goal, 1297, 618, 205, 52, 1.6F, INK, false);

        int need = Math.max(1, q.task.count);
        int have = done ? need : Math.min(need, ClientState.count(q.id));
        float frac = have / (float) need;
        shade(1375);
        blit(g, BAR, 1295, 674, 160, 19, 0, 0, 160, 19, 160, 19);
        int fw = Math.round(147 * frac);
        if (fw > 0) {
            fill(g,1300, 678, 1300 + fw, 688, 0xFF4E9A26);
            fill(g,1300, 678, 1300 + fw, 680, 0xFF8CD458);
            fill(g,1300, 686, 1300 + fw, 688, 0xFF2E6A16);
        }
        shade(1480);
        text(g, have + " / " + need, 1459, 683 - 4 * 1.6F, Draw.fit(have + " / " + need, 1.6F, 86),
                GREEN, false, 0);

        shade(1380);
        blit(g, DIVIDER, 1218, 710, 328, 11, 0, 0, 328, 11, 328, 11);

        // oduller
        shade(1292);
        blit(g, PLAQUE_REWARDS, 1214, 736, 156, 37, 0, 0, 156, 37, 156, 37);
        text(g, "Ödüller", 1292, 754 - 4 * 1.7F, 1.7F, CREAM, true, 1);
        if (done) {
            shade(1460);
            text(g, "Tamamlandı", 1460, 754 - 4 * 1.7F, 1.7F, GREEN, false, 1);
        }
        shade(1334);
        blit(g, XPBOX, 1233, 776, 202, 51, 0, 0, 202, 51, 202, 51);
        String xp = "+" + q.xp + " XP";
        text(g, xp, 1288, 801 - 4 * 2.0F, Draw.fit(xp, 2.0F, 135), XP_GREEN, true, 0);

        if (in(fmx, fmy, 1209, 279, 1279, 340) || hovSlot) {
            pendingItemTooltip = hovSlot ? goalStack : icon;
            recipeHover = q;
        }
    }

    private ItemStack pendingItemTooltip;
    private QuestBook.Quest recipeHover;

    // ---------------------------------------------------------------- ipucu kutusu (agac uzerinde)

    private void renderHover(GuiGraphics g, QuestBook.Quest q, int mouseX, int mouseY) {
        boolean done = ClientState.done(q.id);
        List<Component> lines = new ArrayList<>();
        lines.add(Component.literal(q.title).withStyle(st -> st.withColor(0xFFC83C)));
        String status = done ? "Tamamlandı" : (q.task.count > 1
                ? ClientState.count(q.id) + " / " + q.task.count : "Devam ediyor");
        lines.add(Component.literal(status).withStyle(st -> st.withColor(done ? 0x80F03C : 0xE6DCC8)));
        lines.add(Component.literal("+" + q.xp + " XP").withStyle(st -> st.withColor(0x80FF20)));
        if (!done) {
            lines.add(Component.literal((ClientConfig.isPinned(q.id) ? "Sağ tık: takibi bırak" : "Sağ tık: takip et")
                    + "  ·  " + ClientInit.recipeKeyName() + ": tarif").withStyle(st -> st.withColor(0x9A8C78)));
        } else {
            lines.add(Component.literal(ClientInit.recipeKeyName() + ": tarif").withStyle(st -> st.withColor(0x9A8C78)));
        }
        g.renderComponentTooltip(Draw.font(), lines, mouseX, mouseY);
    }

    // ---------------------------------------------------------------- girdi

    private float dx(double mouseX) {
        return (float) ((mouseX - ox) / k);
    }

    private float dy(double mouseY) {
        return (float) ((mouseY - oy) / k);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (phase != Phase.OPEN) {
            return true;
        }
        float mx = dx(mouseX);
        float my = dy(mouseY);
        if (button == 1) {
            TreeLayout.Node n = nodeAt(mx, my);
            if (n != null && !ClientState.done(n.quest().id)) {
                if (ClientConfig.toggle(n.quest().id)) {
                    click();
                } else {
                    notice("En fazla 3 görev takip edilebilir");
                }
                return true;
            }
            return super.mouseClicked(mouseX, mouseY, button);
        }
        if (button != 0) {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        if (left != null) {
            float[] f = left.invert(mx, my);
            int row = leftRowAt(f[0], f[1]);
            if (row >= 0) {
                if (row != chapterIndex) {
                    click();
                    selectChapter(row);
                }
                return true;
            }
        }
        if (right != null) {
            float[] f = right.invert(mx, my);
            QuestBook.Quest q = selected();
            if (q != null) {
                if (in(f[0], f[1], 1374, 534, 1544, 564) || in(f[0], f[1], 1514, 575, 1546, 604)) {
                    hintShown = !hintShown;
                    click();
                    return true;
                }
                if (in(f[0], f[1], 1218, 534, 1370, 564)) {
                    if (!ClientState.done(q.id) && ClientConfig.toggle(q.id)) {
                        click();
                    }
                    return true;
                }
                if (in(f[0], f[1], 1229, 616, 1291, 677)) {
                    showRecipe(q);
                    return true;
                }
            }
        }
        if (maxScroll() > 0 && mx >= TRACK_X - 6 && mx <= TRACK_X + 12 && my >= VY0 && my <= VY1) {
            float[] t = thumb();
            if (my < t[0] || my > t[0] + t[1]) {
                float track = VY1 - VY0 - 24;
                scroll = (my - VY0 - 12 - t[1] / 2F) / (track - t[1]) * maxScroll();
                clampScroll();
            }
            draggingThumb = true;
            dragStartY = my;
            dragStartScroll = scroll;
            return true;
        }
        if (mx >= VX0 && mx <= VX1 && my >= VY0 && my <= VY1) {
            draggingContent = true;
            dragMoved = false;
            dragStartY = my;
            dragStartScroll = scroll;
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private TreeLayout.Node nodeAt(float mx, float my) {
        if (mx < VX0 || mx > VX1 || my < VY0 || my > VY1) {
            return null;
        }
        float cmy = my - VY0 + scroll;
        for (TreeLayout.Node n : layout.nodes) {
            if (Math.abs(mx - n.x()) <= 36 && Math.abs(cmy - n.y()) <= 34) {
                return n;
            }
        }
        return null;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        float my = dy(mouseY);
        if (draggingThumb) {
            float[] t = thumb();
            float track = VY1 - VY0 - 24 - t[1];
            if (track > 0) {
                scroll = dragStartScroll + (my - (float) dragStartY) / track * maxScroll();
                clampScroll();
            }
            return true;
        }
        if (draggingContent) {
            if (Math.abs(my - dragStartY) > 4) {
                dragMoved = true;
            }
            if (dragMoved) {
                scroll = dragStartScroll - (my - (float) dragStartY);
                clampScroll();
            }
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (draggingContent && !dragMoved && button == 0) {
            TreeLayout.Node n = nodeAt(dx(mouseX), dy(mouseY));
            if (n != null && !n.quest().id.equals(SELECTED[chapterIndex % 16])) {
                SELECTED[chapterIndex % 16] = n.quest().id;
                click();
            }
        }
        draggingThumb = false;
        draggingContent = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (phase != Phase.OPEN) {
            return true;
        }
        if (left != null) {
            float[] f = left.invert(dx(mouseX), dy(mouseY));
            if (f[0] >= BX0 && f[0] <= SL && f[1] >= BY0 && f[1] <= BY1) {
                int next = chapterIndex - (int) Math.signum(scrollY);
                if (next >= 0 && next < QuestBook.chapters.size() && next != chapterIndex) {
                    selectChapter(next);
                }
                return true;
            }
        }
        scroll -= (float) scrollY * 48;
        clampScroll();
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (phase != Phase.OPEN) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                return true;
            }
            return true;
        }
        if (ClientInit.isOpenKey(keyCode, scanCode)) {
            onClose();
            return true;
        }
        if (ClientInit.isRecipeKey(keyCode, scanCode)) {
            QuestBook.Quest q = hovered != null ? hovered : recipeHover;
            if (q != null) {
                showRecipe(q);
            }
            return true;
        }
        switch (keyCode) {
            case GLFW.GLFW_KEY_UP -> scroll -= 40;
            case GLFW.GLFW_KEY_DOWN -> scroll += 40;
            case GLFW.GLFW_KEY_PAGE_UP -> scroll -= VY1 - VY0 - 60;
            case GLFW.GLFW_KEY_PAGE_DOWN -> scroll += VY1 - VY0 - 60;
            case GLFW.GLFW_KEY_HOME -> scroll = 0;
            case GLFW.GLFW_KEY_END -> scroll = maxScroll();
            case GLFW.GLFW_KEY_LEFT -> {
                if (chapterIndex > 0) {
                    selectChapter(chapterIndex - 1);
                }
                return true;
            }
            case GLFW.GLFW_KEY_RIGHT -> {
                if (chapterIndex < QuestBook.chapters.size() - 1) {
                    selectChapter(chapterIndex + 1);
                }
                return true;
            }
            default -> {
                return super.keyPressed(keyCode, scanCode, modifiers);
            }
        }
        clampScroll();
        return true;
    }

    @Override
    public void onClose() {
        if (animated && phase == Phase.OPEN) {
            phase = Phase.CLOSING;
            phaseStart = System.currentTimeMillis();
            play(SoundEvents.BOOK_PUT, 0.85F, 1.0F);
            return;
        }
        if (phase == Phase.OPEN) {
            play(SoundEvents.BOOK_PUT, 0.85F, 1.0F);
            super.onClose();
        }
    }

    @Override
    public void removed() {
        SCROLLS[chapterIndex % 16] = scroll;
        super.removed();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** Item ve yazi cizimi karistirmayi kapatabildigi icin her dokudan once acilir. */
    private void blit(GuiGraphics g, ResourceLocation t, int x, int y, int w, int h, float u, float v, int uw,
                      int vh, int tw, int th) {
        lift(g);
        RenderSystem.enableBlend();
        g.blit(t, x, y, w, h, u, v, uw, vh, tw, th);
    }

    private static void click() {
        Minecraft.getInstance().getSoundManager().play(
                SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), 1.0F, 0.33F));
    }

    private static void play(net.minecraft.sounds.SoundEvent sound, float pitch, float volume) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, volume));
    }
}
