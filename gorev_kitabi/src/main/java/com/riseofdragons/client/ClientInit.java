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
import net.neoforged.neoforge.client.event.RenderTooltipEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.util.ArrayList;
import java.util.List;

public final class ClientInit {
    private static KeyMapping OPEN;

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

        // takip paneli yalnizca envanter acikken
        NeoForge.EVENT_BUS.addListener((ScreenEvent.Render.Post event) -> {
            if (TrackerPanel.shows(event.getScreen())) {
                TrackerPanel.render(event.getGuiGraphics(), event.getScreen());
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
                mc.getToasts().addToast(new QuestToast(quests.size() + " GÖREV TAMAMLANDI",
                        quests.get(0).title + " ve diğerleri", quests.get(0).icon, xp, ""));
            } else {
                for (QuestBook.Quest q : quests) {
                    mc.getToasts().addToast(new QuestToast(q));
                }
            }
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.PLAYER_LEVELUP, 1.4F, 0.5F));
        });
    }

    public static boolean isOpenKey(int key, int scan) {
        return OPEN != null && OPEN.isActiveAndMatches(InputConstants.getKey(key, scan));
    }

    private ClientInit() {
    }
}
