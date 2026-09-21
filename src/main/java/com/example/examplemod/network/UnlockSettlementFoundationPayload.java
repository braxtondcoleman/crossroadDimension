package com.example.examplemod.network;

import com.example.examplemod.CrossroadDimension;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** The free prototype unlock has no client-provided player, price, or state. */
public record UnlockSettlementFoundationPayload() implements CustomPacketPayload {
    public static final Type<UnlockSettlementFoundationPayload> TYPE = new Type<>(
            Identifier.fromNamespaceAndPath(CrossroadDimension.MODID, "unlock_settlement_foundation"));
    public static final StreamCodec<RegistryFriendlyByteBuf, UnlockSettlementFoundationPayload> STREAM_CODEC =
            StreamCodec.of((b, p) -> {}, b -> new UnlockSettlementFoundationPayload());
    @Override public Type<UnlockSettlementFoundationPayload> type() { return TYPE; }
}
