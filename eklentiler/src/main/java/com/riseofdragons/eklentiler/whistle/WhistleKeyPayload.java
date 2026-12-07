package com.riseofdragons.eklentiler.whistle;

import com.riseofdragons.eklentiler.RiseOfDragonsEklentiler;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Istemci: "duduk tusuna basildi". Sunucu envanterdeki duduge bakip calar. */
public record WhistleKeyPayload() implements CustomPacketPayload {
    public static final WhistleKeyPayload INSTANCE = new WhistleKeyPayload();
    public static final CustomPacketPayload.Type<WhistleKeyPayload> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath(RiseOfDragonsEklentiler.ID, "whistle_key"));
    public static final StreamCodec<ByteBuf, WhistleKeyPayload> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public CustomPacketPayload.Type<WhistleKeyPayload> type() {
        return TYPE;
    }

    public static void handle(WhistleKeyPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                WhistleKey.blow(player);
            }
        });
    }
}
