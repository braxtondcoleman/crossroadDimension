package com.example.examplemod.network;

import com.example.examplemod.CrossroadDimension;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record OpenGuildDeskPayload(
        BlockPos desk,
        boolean completedOutpost,
        boolean veinMiner,
        boolean treeCapacitor,
        int miningProgress,
        int forestryProgress,
        String outpostDiscipline,
        String commissionId,
        String commissionDiscipline,
        int commissionProgress,
        int commissionRequired,
        int commissionGuildProgress,
        boolean commissionComplete,
        boolean trial,
        boolean activeAtThisOutpost
) implements CustomPacketPayload {
    public static final Type<OpenGuildDeskPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(CrossroadDimension.MODID, "open_guild_desk"));
    public static final StreamCodec<RegistryFriendlyByteBuf, OpenGuildDeskPayload> STREAM_CODEC = StreamCodec.of(
            (b, p) -> {
                b.writeBlockPos(p.desk); b.writeBoolean(p.completedOutpost); b.writeBoolean(p.veinMiner); b.writeBoolean(p.treeCapacitor);
                b.writeVarInt(p.miningProgress); b.writeVarInt(p.forestryProgress); b.writeUtf(p.outpostDiscipline);
                b.writeUtf(p.commissionId); b.writeUtf(p.commissionDiscipline); b.writeVarInt(p.commissionProgress);
                b.writeVarInt(p.commissionRequired); b.writeVarInt(p.commissionGuildProgress); b.writeBoolean(p.commissionComplete);
                b.writeBoolean(p.trial); b.writeBoolean(p.activeAtThisOutpost);
            },
            b -> new OpenGuildDeskPayload(b.readBlockPos(), b.readBoolean(), b.readBoolean(), b.readBoolean(),
                    b.readVarInt(), b.readVarInt(), b.readUtf(), b.readUtf(), b.readUtf(), b.readVarInt(), b.readVarInt(),
                    b.readVarInt(), b.readBoolean(), b.readBoolean(), b.readBoolean()));
    @Override public Type<OpenGuildDeskPayload> type() { return TYPE; }
    public boolean hasCommission() { return !commissionId.isEmpty(); }
}
