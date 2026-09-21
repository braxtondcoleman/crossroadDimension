package com.example.examplemod.encounter;

import com.example.examplemod.CrossroadDimension;
import com.example.examplemod.portal.RealmCrystalSavedData;
import com.example.examplemod.realm.PocketRealmManager;
import com.example.examplemod.tanuki.TanukiEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** One-shot arrival near the existing realm crystal; no alternate destination data or chunk tickets. */
final class TanukiRelocation {
    record Landing(ServerLevel level, BlockPos position) {}
    private TanukiRelocation() {}

    static Landing prepare(ServerPlayer owner, TanukiEntity tanuki) {
        if (tanuki.isPassenger() || tanuki.isVehicle())
            throw new IllegalStateException("Dismount the Tanuki and remove its passengers before recruiting.");
        var server = owner.level().getServer();
        var realms = new PocketRealmManager();
        var realm = realms.findRealm(owner).orElseThrow(() -> new IllegalStateException("Your Crossroad is unavailable."));
        var crystal = server.getDataStorage().computeIfAbsent(RealmCrystalSavedData.TYPE).findForOwner(owner.getUUID())
                .orElseThrow(() -> new IllegalStateException("Anchor your Crossroads crystal before recruiting."));
        if (!crystal.realmAnchor().dimension().equals(realm.levelKey()))
            throw new IllegalStateException("Your crystal's realm destination is inconsistent; recruitment was not completed.");
        var level = realms.ensureRealmLoaded(server, realm);
        var anchor = crystal.realmAnchor().pos();
        // At most four chunks for this 9x9 area. Ordinary one-time loads, no persistent tickets/platform edits.
        for (int x = (anchor.getX()-4) >> 4; x <= (anchor.getX()+4) >> 4; x++)
            for (int z = (anchor.getZ()-4) >> 4; z <= (anchor.getZ()+4) >> 4; z++) level.getChunk(x, z);
        for (int radius = 1; radius <= 3; radius++) {
            for (int dy : new int[]{0, 1, -1, 2, -2}) {
                for (int dx = -radius; dx <= radius; dx++) for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                    var pos = anchor.offset(dx, dy, dz);
                    if (safe(level, pos, tanuki)) return new Landing(level, pos);
                }
            }
        }
        throw new IllegalStateException("No safe landing beside your Hearth crystal. Clear headroom above solid ground nearby, then retry recruitment.");
    }
    private static boolean safe(ServerLevel level, BlockPos pos, TanukiEntity tanuki) {
        if (level.isOutsideBuildHeight(pos.below()) || level.isOutsideBuildHeight(pos.above(2))
                || !level.getWorldBorder().isWithinBounds(pos)) return false;
        var floor = level.getBlockState(pos.below());
        if (!floor.isFaceSturdy(level, pos.below(), Direction.UP) || !floor.getFluidState().isEmpty()
                || floor.hasBlockEntity() || floor.is(Blocks.MAGMA_BLOCK) || floor.is(Blocks.CACTUS)) return false;
        double halfWidth = Math.max(0.45, tanuki.getBbWidth() / 2.0);
        var box = new AABB(pos.getX()+0.5-halfWidth, pos.getY(), pos.getZ()+0.5-halfWidth,
                pos.getX()+0.5+halfWidth, pos.getY()+Math.max(2.0, tanuki.getBbHeight()), pos.getZ()+0.5+halfWidth);
        // Reserve two blocks of clear space even in animal form, allowing its existing transformation later.
        if (!level.getBlockState(pos).isAir() || !level.getBlockState(pos.above()).isAir()) return false;
        return level.getWorldBorder().isWithinBounds(box) && level.noCollision(tanuki, box)
                && level.getEntities(tanuki, box).isEmpty();
    }
    static boolean move(TanukiEntity tanuki, Landing landing) {
        ServerLevel source = (ServerLevel)tanuki.level();
        Vec3 departure = tanuki.position();
        var pos = landing.position();
        // Same vanilla teleport path used by crystal companion travel; returns the moved copy, never spawn a duplicate.
        var moved = tanuki.teleport(new TeleportTransition(landing.level(), Vec3.atBottomCenterOf(pos), Vec3.ZERO,
                tanuki.getYRot(), tanuki.getXRot(), TeleportTransition.DO_NOTHING));
        if (moved == null) return false;
        moved.fallDistance = 0;
        if (moved instanceof TanukiEntity arrived) arrived.getNavigation().stop();
        poof(source, departure);
        poof(landing.level(), moved.position());
        return true;
    }
    private static void poof(ServerLevel level, Vec3 position) {
        level.sendParticles(ParticleTypes.POOF, position.x, position.y + 0.8, position.z, 18, 0.35, 0.25, 0.35, 0.08);
        level.playSound(null, position.x, position.y, position.z, CrossroadDimension.TANUKI_POOF.get(), SoundSource.NEUTRAL, 0.9F, 1.0F);
    }
}
