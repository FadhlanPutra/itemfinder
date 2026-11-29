package com.lann.itemfinder;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public class ServerStatusPacket implements CustomPacketPayload {
    public static final Type<ServerStatusPacket> TYPE = new Type<>(
        Identifier.parse("itemfinder:server_status")
    );

    public static final StreamCodec<FriendlyByteBuf, ServerStatusPacket> STREAM_CODEC =
        StreamCodec.of(
            (buf, packet) -> {},
            buf -> new ServerStatusPacket()
        );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
