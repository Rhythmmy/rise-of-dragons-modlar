package com.riseofdragons.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.datafixers.util.Either;
import com.riseofdragons.ClientState;
import com.riseofdragons.QuestBook;
import com.riseofdragons.RiseOfDragons;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderTooltipEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.util.ArrayList;
import java.util.List;

public final class ClientInit {
    private static KeyMapping OPEN;
    private static KeyMapping RECIPE;

    public static void init(IEventBus modBus) {
        ClientConfig.load();
        // esyaya sag tik: kapaklar donerek acilir
        RiseOfDragons.openBook = () -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null && !(mc.screen instanceof QuestScreen)) {
                mc.setScreen(new QuestScreen(true));
            }
        };
        ClientState.onNewlyDone = ClientInit::announce;

        modBus.addListener((RegisterKeyMappingsEvent event) -> {
            OPEN = new KeyMapping("key.riseofdragons.open", InputConstants.KEY_O, "key.categories.riseofdragons");
            event.register(OPEN);
            RECIPE = new KeyMapping("key.riseofdragons.recipe", InputConstants.KEY_J, "key.categories.riseofdragons");
            event.register(RECIPE);
        });
        modBus.addListener((RegisterClientTooltipComponentFactoriesEvent event) ->
                event.register(BookTooltip.Data.class, BookTooltip.Client::new));

        // tusla acilis: animasyonsuz
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
            if (OPEN == null) {
                return;
            }
            Minecraft mc = Minecraft.getInstance();
            while (OPEN.consumeClick()) {
                if (mc.player != null && mc.screen == null) {
                    mc.setScreen(new QuestScreen(false));
                }
            }
        });
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> ClientState.reset());

        // takip paneli yalnizca envanter acikken; bildirimler her zaman sol ustte
        NeoForge.EVENT_BUS.addListener((ScreenEvent.Render.Post event) -> {
            float top = 4;
            if (TrackerPanel.shows(event.getScreen())) {
                top = TrackerPanel.render(event.getGuiGraphics(), event.getScreen());
            }
            QuestToast.render(event.getGuiGraphics(), top);
        });
        NeoForge.EVENT_BUS.addListener((RenderGuiEvent.Post event) -> {
            if (Minecraft.getInstance().screen == null) {
                QuestToast.render(event.getGuiGraphics(), 4);
            }
        });

        // kitabin aciklamasi tek parca ozel kutu
        NeoForge.EVENT_BUS.addListener((RenderTooltipEvent.GatherComponents event) -> {
            if (event.getItemStack().is(RiseOfDragons.QUEST_BOOK.get())) {
                event.getTooltipElements().clear();
                event.getTooltipElements().add(Either.right(new BookTooltip.Data(event.getItemStack())));
            }
        });
    }

    private static void announce(List<String> ids) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            List<QuestBook.Quest> quests = new ArrayList<>();
            for (String id : ids) {
                QuestBook.Quest q = QuestBook.get(id);
                if (q != null) {
                    quests.add(q);
                }
            }
            if (quests.isEmpty()) {
                return;
            }
            if (quests.size() > 3) {
                int xp = 0;
                for (QuestBook.Quest q : quests) {
                    xp += q.xp;
                }
                QuestToast.add(quests.size() + " GÖREV TAMAMLANDI",
                        quests.get(0).title + " ve diğerleri", quests.get(0).icon, xp, "");
            } else {
                for (QuestBook.Quest q : quests) {
                    QuestToast.add(q);
                }
            }
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.PLAYER_LEVELUP, 1.4F, 0.65F));
        });
    }

    public static boolean isRecipeKey(int key, int scan) {
        return RECIPE != null && RECIPE.isActiveAndMatches(InputConstants.getKey(key, scan));
    }

    public static String recipeKeyName() {
        return RECIPE == null ? "J" : RECIPE.getTranslatedKeyMessage().getString();
    }

    public static boolean isOpenKey(int key, int scan) {
        return OPEN != null && OPEN.isActiveAndMatches(InputConstants.getKey(key, scan));
    }

    private ClientInit() {
    }
}
