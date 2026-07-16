package com.example.examplemod.harvester;

import com.example.examplemod.CrossroadDimension;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.CustomSpawner;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.material.FluidState;

/** Independent rare-insomnia spawner; vanilla phantom spawning remains untouched. */
public final class HarvesterPhantomSpawner implements CustomSpawner {
    private static final int INSOMNIA_THRESHOLD = 108000;
    private static final int RARE_ROLL_BOUND = 20;
    private static final double NEARBY_HARVESTER_RANGE = 128.0;
    private int nextTick;

    @Override
    public void tick(ServerLevel level, boolean spawnEnemies) {
        if (!spawnEnemies || level.getDifficulty() == Difficulty.PEACEFUL
                || !level.getGameRules().get(GameRules.SPAWN_PHANTOMS)) return;

        if (--nextTick > 0) return;
        RandomSource random = level.getRandom();
        nextTick += (60 + random.nextInt(60)) * 20;
        if (level.getSkyDarken() < 5 && level.dimensionType().hasSkyLight()) return;

        for (ServerPlayer player : level.players()) {
            if (!isEligible(level, player) || random.nextInt(RARE_ROLL_BOUND) != 0 || hasNearbyHarvester(level, player)) continue;

            BlockPos playerPos = player.blockPosition();
            BlockPos spawnPos = playerPos.above(20 + random.nextInt(15))
                    .east(-10 + random.nextInt(21))
                    .south(-10 + random.nextInt(21));
            BlockState state = level.getBlockState(spawnPos);
            FluidState fluid = level.getFluidState(spawnPos);
            if (!NaturalSpawner.isValidEmptySpawnBlock(level, spawnPos, state, fluid, CrossroadDimension.HARVESTER_PHANTOM.get())) continue;

            HarvesterPhantomEntity phantom = CrossroadDimension.HARVESTER_PHANTOM.get().create(level, EntitySpawnReason.NATURAL);
            if (phantom == null) continue;
            phantom.snapTo(spawnPos, 0.0F, 0.0F);
            phantom.finalizeSpawn(level, level.getCurrentDifficultyAt(spawnPos), EntitySpawnReason.NATURAL, null);
            phantom.assignTo(player);
            level.addFreshEntity(phantom);
        }
    }

    private static boolean isEligible(ServerLevel level, ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator() || player.isCreative()) return false;
        BlockPos pos = player.blockPosition();
        boolean openSky = !level.dimensionType().hasSkyLight()
                || pos.getY() >= level.getSeaLevel() && level.canSeeSky(pos);
        return openSky && player.getStats().getValue(Stats.CUSTOM.get(Stats.TIME_SINCE_REST)) >= INSOMNIA_THRESHOLD;
    }

    private static boolean hasNearbyHarvester(ServerLevel level, ServerPlayer player) {
        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof HarvesterPhantomEntity phantom && phantom.isAlive()
                    && phantom.isAssignedTo(player.getUUID())) return true;
        }
        return !level.getEntitiesOfClass(
                HarvesterPhantomEntity.class,
                player.getBoundingBox().inflate(NEARBY_HARVESTER_RANGE),
                phantom -> phantom.isAlive() && phantom.distanceToSqr(player) <= NEARBY_HARVESTER_RANGE * NEARBY_HARVESTER_RANGE)
                .isEmpty();
    }
}
