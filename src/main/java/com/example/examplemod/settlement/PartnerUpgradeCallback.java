package com.example.examplemod.settlement;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.timers.TimerCallback;
import net.minecraft.world.level.timers.TimerQueue;
import java.util.UUID;
public record PartnerUpgradeCallback(UUID owner,String resident) implements TimerCallback<MinecraftServer> {
    public static final MapCodec<PartnerUpgradeCallback> CODEC=RecordCodecBuilder.mapCodec(i->i.group(
            Codec.STRING.xmap(UUID::fromString,UUID::toString).fieldOf("owner").forGetter(PartnerUpgradeCallback::owner),
            Codec.STRING.fieldOf("resident").forGetter(PartnerUpgradeCallback::resident)).apply(i,PartnerUpgradeCallback::new));
    @Override public MapCodec<PartnerUpgradeCallback> codec(){return CODEC;}
    @Override public void handle(MinecraftServer server,TimerQueue<MinecraftServer> queue,long time){PartnerService.complete(server,owner,resident);}
}
