package com.riseofdragons.client;

import com.riseofdragons.ClientState;
import com.riseofdragons.QuestBook;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;

/**
 * Kitabin envanter aciklamasi: buyuk ikon, altin baslik, alt baslik, ayirici,
 * egik aciklama ve en altta "312 / 1000 gorev".
 */
public final class BookTooltip {
    public record Data(ItemStack stack) implements TooltipComponent {
    }

    private static final String TITLE = "Rise of Dragons";
    private static final String SUB = "Görev Kitabı";
    private static final String DESC1 = "Yolculuğunu, görevlerini ve";
    private static final String DESC2 = "bölüm ilerlemeni takip et.";

    public static final class Client implements ClientTooltipComponent {
        private final ItemStack stack;

        public Client(Data data) {
            this.stack = data.stack();
        }

        private static String progress() {
            int done = 0;
            for (QuestBook.Quest q : QuestBook.quests) {
                if (ClientState.done(q.id)) {
                    done++;
                }
            }
            return done + " / " + QuestBook.quests.size() + " görev";
        }

        @Override
        public int getHeight() {
            return 77;
        }

        @Override
        public int getWidth(Font font) {
            Component d1 = Component.literal(DESC1).withStyle(Style.EMPTY.withItalic(true));
            Component d2 = Component.literal(DESC2).withStyle(Style.EMPTY.withItalic(true));
            int text = Math.max(font.width(d1), font.width(d2));
            int head = 40 + Math.max(font.width(TITLE), font.width(SUB));
            return Math.max(head, text) + 4;
        }

        @Override
        public void renderImage(Font font, int x, int y, GuiGraphics g) {
            int w = getWidth(font) - 4;
            // ikon (32 piksel)
            g.pose().pushPose();
            g.pose().translate(x, y, 0);
            g.pose().scale(2F, 2F, 1F);
            g.renderItem(stack, 0, 0);
            g.pose().popPose();
            g.drawString(font, TITLE, x + 40, y + 6, 0xFFC83C, true);
            g.drawString(font, SUB, x + 40, y + 19, 0xAAA6A0, false);
            // altin ayirici, ortada elmas
            int ly = y + 37;
            int lx0 = x + 2;
            int lx1 = x + w;
            int mid = (lx0 + lx1) / 2;
            g.fill(lx0, ly, mid - 4, ly + 1, 0xFFC8962A);
            g.fill(mid + 5, ly, lx1, ly + 1, 0xFFC8962A);
            g.fill(mid - 2, ly - 2, mid + 3, ly + 3, 0xFFC8962A);
            g.fill(mid - 1, ly - 1, mid + 2, ly + 2, 0xFF1A0F1C);
            g.drawString(font, Component.literal(DESC1).withStyle(Style.EMPTY.withItalic(true).withColor(0xD8D2E0)),
                    x + 2, y + 43, 0xD8D2E0, false);
            g.drawString(font, Component.literal(DESC2).withStyle(Style.EMPTY.withItalic(true).withColor(0xD8D2E0)),
                    x + 2, y + 53, 0xD8D2E0, false);
            // ince ayirici + ilerleme
            g.fill(lx0, y + 64, lx1, y + 65, 0x80786028);
            String p = progress();
            g.drawString(font, p, x + w - font.width(p), y + 67, 0x968260, false);
        }
    }

    private BookTooltip() {
    }
}
