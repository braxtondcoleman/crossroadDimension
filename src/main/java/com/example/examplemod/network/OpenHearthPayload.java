package com.example.examplemod.network;

import com.example.examplemod.CrossroadDimension;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import java.util.Optional;

/** Server snapshot of Guild display data, travel context, and Hearth progression. */
public record OpenHearthPayload(int loggingProgress, int miningProgress, String loggingRank,
                               String miningRank, int eligibleTechniques, Optional<OpenCrystalMenuPayload> travelMenu, boolean settlementFoundation, int residentCapacity, java.util.List<com.example.examplemod.settlement.SettlementResident> residents) implements CustomPacketPayload {
    // Stable bit positions for the server snapshot and client graph.
    public static final java.util.List<String> TECHNIQUES = java.util.List.of("tree_feller", "woodsman", "canopy", "forests_grace",
            "vein_miner_i", "tunneller", "vein_miner_ii", "rift_breaker");
    public static final Type<OpenHearthPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(CrossroadDimension.MODID, "open_hearth"));
    public static final StreamCodec<RegistryFriendlyByteBuf, OpenHearthPayload> STREAM_CODEC = StreamCodec.of(
            (b, p) -> { b.writeVarInt(p.loggingProgress); b.writeVarInt(p.miningProgress);
                b.writeUtf(p.loggingRank, 32); b.writeUtf(p.miningRank, 32); b.writeVarInt(p.eligibleTechniques);
                b.writeBoolean(p.travelMenu.isPresent());
                p.travelMenu.ifPresent(menu -> OpenCrystalMenuPayload.STREAM_CODEC.encode(b, menu));
                b.writeBoolean(p.settlementFoundation);
                b.writeVarInt(p.residentCapacity);
                b.writeCollection(p.residents, (buf, r) -> { buf.writeUtf(r.id(), 64); buf.writeUtf(r.name(), 64); buf.writeUtf(r.service(), 128); buf.writeUtf(r.homeStatus(),32); buf.writeUtf(r.homeInfo(),4096); buf.writeUtf(r.partnerAction(),32); }); },
            b -> new OpenHearthPayload(b.readVarInt(), b.readVarInt(), b.readUtf(32), b.readUtf(32), b.readVarInt(),
                    b.readBoolean() ? Optional.of(OpenCrystalMenuPayload.STREAM_CODEC.decode(b)) : Optional.empty(), b.readBoolean(), b.readVarInt(),
                    b.readList(buf -> new com.example.examplemod.settlement.SettlementResident(buf.readUtf(64), buf.readUtf(64), buf.readUtf(128), buf.readUtf(32), buf.readUtf(4096), buf.readUtf(32)))));
    @Override public Type<OpenHearthPayload> type() { return TYPE; }
    public boolean eligible(int index) { return (eligibleTechniques & (1 << index)) != 0; }
}
