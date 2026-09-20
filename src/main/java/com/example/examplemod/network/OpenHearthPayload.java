package com.example.examplemod.network;

import com.example.examplemod.CrossroadDimension;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Read-only, server-evaluated Guild snapshot, sent only when the Hearth opens. */
public record OpenHearthPayload(int loggingProgress, int miningProgress, String loggingRank,
                               String miningRank, int eligibleTechniques) implements CustomPacketPayload {
    // Stable bit positions for the server snapshot and client graph.
    public static final java.util.List<String> TECHNIQUES = java.util.List.of("tree_feller", "woodsman", "canopy", "forests_grace",
            "vein_miner_i", "tunneller", "vein_miner_ii", "rift_breaker");
    public static final Type<OpenHearthPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(CrossroadDimension.MODID, "open_hearth"));
    public static final StreamCodec<RegistryFriendlyByteBuf, OpenHearthPayload> STREAM_CODEC = StreamCodec.of(
            (b, p) -> { b.writeVarInt(p.loggingProgress); b.writeVarInt(p.miningProgress);
                b.writeUtf(p.loggingRank, 32); b.writeUtf(p.miningRank, 32); b.writeVarInt(p.eligibleTechniques); },
            b -> new OpenHearthPayload(b.readVarInt(), b.readVarInt(), b.readUtf(32), b.readUtf(32), b.readVarInt()));
    @Override public Type<OpenHearthPayload> type() { return TYPE; }
    public boolean eligible(int index) { return (eligibleTechniques & (1 << index)) != 0; }
}
