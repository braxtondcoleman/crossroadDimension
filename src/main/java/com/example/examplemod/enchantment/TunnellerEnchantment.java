package com.example.examplemod.enchantment;

import com.example.examplemod.guild.GuildDiscipline;
import com.example.examplemod.guild.GuildManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

final class TunnellerEnchantment extends GuildTechniqueEnchantment {
    TunnellerEnchantment() { super("tunneller", GuildDiscipline.MINING, GuildManager.JOURNEYMAN_PROGRESS); }

    boolean apply(ServerPlayer player, BlockPos origin, BlockState original,
                  VeinMinerIIEnchantment veinTwo, VeinMinerIEnchantment veinOne) {
        if (!active(player)) return false;
        Direction.Axis axis = minedFace(player, origin).getAxis();
        List<PlannedBlock> planned = new ArrayList<>(8);
        for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) {
            if (a == 0 && b == 0) continue;
            BlockPos pos = switch (axis) {
                case X -> origin.offset(0, a, b);
                case Y -> origin.offset(a, 0, b);
                case Z -> origin.offset(a, b, 0);
            };
            BlockState state = player.level().getBlockState(pos);
            if (!state.isAir()) planned.add(new PlannedBlock(pos.immutable(), state));
        }
        Set<BlockPos> processedOres = new HashSet<>();
        for (PlannedBlock block : planned) {
            if (player.getMainHandItem().isEmpty()) break;
            if (processedOres.contains(block.pos())) continue;
            if (!applyVeinIncludingSeed(player, block.pos(), block.state(), origin, processedOres, veinTwo, veinOne))
                ConnectedHarvest.destroy(player, block.pos(), origin);
        }
        applyVein(player, origin, original, origin, veinTwo, veinOne);
        return true;
    }

    private static boolean applyVeinIncludingSeed(ServerPlayer player, BlockPos pos, BlockState state, BlockPos origin,
                                                   Set<BlockPos> processed, VeinMinerIIEnchantment veinTwo,
                                                   VeinMinerIEnchantment veinOne) {
        return veinTwo.applyIncludingSeed(player, pos, state, origin, processed)
                || veinOne.applyIncludingSeed(player, pos, state, origin, processed);
    }

    private record PlannedBlock(BlockPos pos, BlockState state) {}

    static void applyVein(ServerPlayer player, BlockPos pos, BlockState state, BlockPos origin,
                          VeinMinerIIEnchantment veinTwo, VeinMinerIEnchantment veinOne) {
        if (!veinTwo.apply(player, pos, state, origin)) veinOne.apply(player, pos, state, origin);
    }

    private static Direction minedFace(ServerPlayer player, BlockPos origin) {
        Vec3 delta = Vec3.atCenterOf(origin).subtract(player.getEyePosition());
        return Direction.getApproximateNearest(delta.x, delta.y, delta.z).getOpposite();
    }
}
