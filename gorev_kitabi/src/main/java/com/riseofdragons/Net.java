package com.riseofdragons;

import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class Net {
    /** Ilerleme bilgisini sunucudan istemciye tasir. */
    public record Sync(CompoundTag data) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Sync> TYPE = new CustomPacketPayload.Type<>(
                ResourceLocation.fromNamespaceAndPath(RiseOfDragons.ID, "sync"));
        public static final StreamCodec<ByteBuf, Sync> CODEC =
                ByteBufCodecs.COMPOUND_TAG.map(Sync::new, Sync::data);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(Sync.TYPE, Sync.CODEC, (payload, context) -> ClientState.update(payload.data()));
    }

    private Net() {
    }
}
