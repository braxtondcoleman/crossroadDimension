package com.example.examplemod.settlement;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.timers.TimerCallback;
import net.minecraft.world.level.timers.TimerQueue;
import java.util.UUID;
public record MoveInCallback(UUID owner,String resident) implements TimerCallback<MinecraftServer> {
    public static final MapCodec<MoveInCallback> CODEC=RecordCodecBuilder.mapCodec(i->i.group(
            Codec.STRING.xmap(UUID::fromString,UUID::toString).fieldOf("owner").forGetter(MoveInCallback::owner),
            Codec.STRING.fieldOf("resident").forGetter(MoveInCallback::resident)).apply(i,MoveInCallback::new));
    @Override public MapCodec<MoveInCallback> codec(){return CODEC;}
    @Override public void handle(MinecraftServer server,TimerQueue<MinecraftServer> queue,long time){ResidentHomeService.moveIn(server,owner,resident);}
}
