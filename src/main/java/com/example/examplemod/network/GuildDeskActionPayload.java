package com.example.examplemod.network;

import com.example.examplemod.CrossroadDimension;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record GuildDeskActionPayload(BlockPos desk, String action) implements CustomPacketPayload {
    public static final Type<GuildDeskActionPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(CrossroadDimension.MODID, "guild_desk_action"));
    public static final StreamCodec<RegistryFriendlyByteBuf, GuildDeskActionPayload> STREAM_CODEC = StreamCodec.of(
            (b, p) -> { b.writeBlockPos(p.desk); b.writeUtf(p.action); }, b -> new GuildDeskActionPayload(b.readBlockPos(), b.readUtf()));
    @Override public Type<GuildDeskActionPayload> type() { return TYPE; }
}
