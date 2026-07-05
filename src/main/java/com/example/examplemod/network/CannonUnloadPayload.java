package com.example.examplemod.network;

import com.example.examplemod.CrossroadDimension;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record CannonUnloadPayload() implements CustomPacketPayload {
    public static final CannonUnloadPayload INSTANCE = new CannonUnloadPayload();
    public static final Type<CannonUnloadPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(CrossroadDimension.MODID, "cannon_unload"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CannonUnloadPayload> STREAM_CODEC = StreamCodec.unit(INSTANCE);
    @Override public Type<CannonUnloadPayload> type() { return TYPE; }
}
