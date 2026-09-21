package com.example.examplemod.network;
import com.example.examplemod.CrossroadDimension;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
public record ResidentHomeStatePayload(String resident,String status,String info,String action) implements CustomPacketPayload {
    public static final Type<ResidentHomeStatePayload> TYPE=new Type<>(Identifier.fromNamespaceAndPath(CrossroadDimension.MODID,"resident_home_state"));
    public static final StreamCodec<RegistryFriendlyByteBuf,ResidentHomeStatePayload> STREAM_CODEC=StreamCodec.of(
            (b,p)->{b.writeUtf(p.resident,64);b.writeUtf(p.status,32);b.writeUtf(p.info,4096);b.writeUtf(p.action,32);},b->new ResidentHomeStatePayload(b.readUtf(64),b.readUtf(32),b.readUtf(4096),b.readUtf(32)));
    @Override public Type<ResidentHomeStatePayload> type(){return TYPE;}
}
