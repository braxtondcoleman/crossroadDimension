package com.example.examplemod.enchantment;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Guild-agnostic exact-block traversal that delegates every break to vanilla. */
public final class ConnectedHarvest {
    private ConnectedHarvest() {}

    public static int harvest(ServerPlayer player, BlockPos seed, Block block, int limit, BlockPos dropOrigin) {
        return harvest(player, seed, block, limit, dropOrigin, new HashSet<>(), true);
    }

    public static int harvestIncludingSeed(ServerPlayer player, BlockPos seed, Block block, int limit,
                                           BlockPos dropOrigin, Set<BlockPos> processed) {
        return harvest(player, seed, block, limit, dropOrigin, processed, false);
    }

    private static int harvest(ServerPlayer player, BlockPos seed, Block block, int limit, BlockPos dropOrigin,
                               Set<BlockPos> processed, boolean seedAlreadyBroken) {
        if (!seedAlreadyBroken && processed.contains(seed)) return 0;
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        Set<BlockPos> visited = new HashSet<>();
        queue.add(seed.immutable());
        visited.add(seed.immutable());
        int harvested = seedAlreadyBroken ? 1 : 0;
        if (seedAlreadyBroken) processed.add(seed.immutable());
        while (!queue.isEmpty() && harvested < limit && !player.getMainHandItem().isEmpty()) {
            BlockPos current = queue.removeFirst();
            neighbors(current, next -> {
                if (!processed.contains(next) && visited.add(next) && player.level().getBlockState(next).is(block)) queue.addLast(next);
            });
            if ((!current.equals(seed) || !seedAlreadyBroken) && player.level().getBlockState(current).is(block)
                    && destroy(player, current, dropOrigin)) {
                processed.add(current.immutable());
                harvested++;
            }
        }
        return harvested;
    }

    public static Set<BlockPos> collect(Level level, BlockPos seed, Block block, int limit) {
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        Set<BlockPos> found = new HashSet<>();
        queue.add(seed.immutable());
        found.add(seed.immutable());
        while (!queue.isEmpty() && found.size() < limit) {
            BlockPos current = queue.removeFirst();
            neighbors(current, next -> {
                if (found.size() < limit && !found.contains(next) && level.getBlockState(next).is(block)) {
                    found.add(next);
                    queue.addLast(next);
                }
            });
        }
        return found;
    }

    public static boolean destroy(ServerPlayer player, BlockPos pos, BlockPos dropOrigin) {
        ServerLevel level = player.level();
        AABB area = new AABB(pos).inflate(2.0);
        Set<Integer> existing = new HashSet<>();
        level.getEntities((Entity)null, area, e -> e instanceof ItemEntity || e instanceof ExperienceOrb)
                .forEach(e -> existing.add(e.getId()));
        if (!player.gameMode.destroyBlock(pos)) return false;
        Vec3 destination = Vec3.atCenterOf(dropOrigin);
        level.getEntities((Entity)null, area, e -> (e instanceof ItemEntity || e instanceof ExperienceOrb)
                        && !existing.contains(e.getId())).forEach(e -> e.setPos(destination));
        return true;
    }

    public static void neighbors(BlockPos center, java.util.function.Consumer<BlockPos> action) {
        for (int x = -1; x <= 1; x++) for (int y = -1; y <= 1; y++) for (int z = -1; z <= 1; z++)
            if (x != 0 || y != 0 || z != 0) action.accept(center.offset(x, y, z).immutable());
    }
}
