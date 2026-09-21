package com.example.examplemod.util;
import com.example.examplemod.CrossroadDimension;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
/** Shared one-shot presentation only; no gameplay ownership or ticking. */
public final class MagicalPoof {
    private MagicalPoof() {}
    public static void play(ServerLevel level,Vec3 pos){
        level.sendParticles(ParticleTypes.POOF,pos.x,pos.y+0.8,pos.z,18,0.35,0.25,0.35,0.08);
        level.playSound(null,pos.x,pos.y,pos.z,CrossroadDimension.TANUKI_POOF.get(),SoundSource.NEUTRAL,0.9F,1.0F);
    }
}
