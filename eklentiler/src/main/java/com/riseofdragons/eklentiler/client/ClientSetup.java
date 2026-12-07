package com.riseofdragons.eklentiler.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.riseofdragons.eklentiler.RiseOfDragonsEklentiler;
import com.riseofdragons.eklentiler.whistle.WhistleKeyPayload;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/** Yalnizca istemcide: duduk tusu, ayar ekrani, gece parlamasi onbellegi. */
public final class ClientSetup {
    public static final KeyMapping WHISTLE_KEY = new KeyMapping(
            "key." + RiseOfDragonsEklentiler.ID + ".whistle",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_H,
            "key.categories." + RiseOfDragonsEklentiler.ID);

    public static void init(IEventBus modBus, ModContainer container) {
        modBus.addListener(ClientSetup::registerKeys);
        NeoForge.EVENT_BUS.addListener(ClientSetup::clientTick);
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }

    private static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(WHISTLE_KEY);
    }

    private static void clientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        while (WHISTLE_KEY.consumeClick()) {
            if (mc.player != null && mc.screen == null && mc.getConnection() != null) {
                PacketDistributor.sendToServer(WhistleKeyPayload.INSTANCE);
            }
        }
        if (mc.level == null) {
            GlowCache.clear();
        } else {
            GlowCache.tick(mc.level.getGameTime());
        }
    }

    private ClientSetup() {
    }
}
