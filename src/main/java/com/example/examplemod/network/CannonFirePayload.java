package com.example.examplemod.network;

import com.example.examplemod.CrossroadDimension;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record CannonFirePayload() implements CustomPacketPayload {
    public static final CannonFirePayload INSTANCE = new CannonFirePayload();
    public static final Type<CannonFirePayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(CrossroadDimension.MODID, "cannon_fire"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CannonFirePayload> STREAM_CODEC = StreamCodec.unit(INSTANCE);
    @Override public Type<CannonFirePayload> type() { return TYPE; }
}
