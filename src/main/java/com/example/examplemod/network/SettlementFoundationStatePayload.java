package com.example.examplemod.network;

import com.example.examplemod.CrossroadDimension;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record SettlementFoundationStatePayload(boolean unlocked) implements CustomPacketPayload {
    public static final Type<SettlementFoundationStatePayload> TYPE = new Type<>(
            Identifier.fromNamespaceAndPath(CrossroadDimension.MODID, "settlement_foundation_state"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SettlementFoundationStatePayload> STREAM_CODEC =
            StreamCodec.of((b, p) -> b.writeBoolean(p.unlocked), b -> new SettlementFoundationStatePayload(b.readBoolean()));
    @Override public Type<SettlementFoundationStatePayload> type() { return TYPE; }
}
