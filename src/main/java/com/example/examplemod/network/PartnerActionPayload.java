package com.example.examplemod.network;
import com.example.examplemod.CrossroadDimension;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
/** Only an action request; readiness and progression are always resolved on the server. */
public record PartnerActionPayload(String resident,boolean start) implements CustomPacketPayload {
    public static final Type<PartnerActionPayload> TYPE=new Type<>(Identifier.fromNamespaceAndPath(CrossroadDimension.MODID,"partner_action"));
    public static final StreamCodec<RegistryFriendlyByteBuf,PartnerActionPayload> STREAM_CODEC=StreamCodec.of(
            (b,p)->{b.writeUtf(p.resident,64);b.writeBoolean(p.start);},b->new PartnerActionPayload(b.readUtf(64),b.readBoolean()));
    @Override public Type<PartnerActionPayload> type(){return TYPE;}
}
