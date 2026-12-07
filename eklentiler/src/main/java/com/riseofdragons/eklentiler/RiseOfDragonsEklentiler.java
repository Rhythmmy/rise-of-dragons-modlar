package com.riseofdragons.eklentiler;

import com.riseofdragons.eklentiler.whistle.WhistleKeyPayload;
import com.riseofdragons.escort.EscortEvents;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * Rise of Dragons Eklentiler: Book of Dragons icin ek ozellikler tek jar'da.
 * - Evcillestirme: yere atilan yemek + elden 3 besleme (com.riseofdragons.taming).
 * - Ejderha esligi ve havada yakalama, Rider's Gear kiyafetiyle (com.riseofdragons.escort).
 *   Rider's Gear kurulu degilse bu kisim kendiliginden devreye girmez.
 * - Duduk her yerde calisir, duduk kisayol tusu.
 * - Gece parlamasi (yalnizca istemci).
 */
@Mod(RiseOfDragonsEklentiler.ID)
public class RiseOfDragonsEklentiler {
    public static final String ID = "riseofdragons_eklentiler";

    public RiseOfDragonsEklentiler(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, EklentiConfig.COMMON_SPEC);
        container.registerConfig(ModConfig.Type.CLIENT, EklentiConfig.CLIENT_SPEC);

        modBus.addListener(RiseOfDragonsEklentiler::registerPayloads);

        NeoForge.EVENT_BUS.addListener(EscortEvents::onMount);
        NeoForge.EVENT_BUS.addListener(EscortEvents::onRightClickItem);
        NeoForge.EVENT_BUS.addListener(EscortEvents::onServerTick);
        NeoForge.EVENT_BUS.addListener(EscortEvents::onLogout);
        NeoForge.EVENT_BUS.addListener(EscortEvents::onChangeDimension);
        NeoForge.EVENT_BUS.addListener(EscortEvents::onServerStopped);

        if (FMLEnvironment.dist.isClient()) {
            com.riseofdragons.eklentiler.client.ClientSetup.init(modBus, container);
        }
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(WhistleKeyPayload.TYPE, WhistleKeyPayload.STREAM_CODEC,
                WhistleKeyPayload::handle);
    }
}
