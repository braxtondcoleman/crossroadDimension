package com.example.examplemod.network;
import com.example.examplemod.CrossroadDimension;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
public record AssignResidentHomePayload(String resident) implements CustomPacketPayload {
    public static final Type<AssignResidentHomePayload> TYPE=new Type<>(Identifier.fromNamespaceAndPath(CrossroadDimension.MODID,"assign_resident_home"));
    public static final StreamCodec<RegistryFriendlyByteBuf,AssignResidentHomePayload> STREAM_CODEC=StreamCodec.of((b,p)->b.writeUtf(p.resident,64),b->new AssignResidentHomePayload(b.readUtf(64)));
    @Override public Type<AssignResidentHomePayload> type(){return TYPE;}
}
