package com.example.examplemod.enchantment;

import com.example.examplemod.guild.GuildDiscipline;
import com.example.examplemod.guild.GuildManager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.state.BlockState;
import java.util.HashSet;
import java.util.Set;

final class CanopyEnchantment extends GuildTechniqueEnchantment {
    CanopyEnchantment() { super("canopy", GuildDiscipline.FORESTRY, GuildManager.EXPERT_PROGRESS); }
    boolean apply(ServerPlayer player, BlockPos origin, BlockState state) {
        if (!active(player) || !state.is(BlockTags.LEAVES)) return false;
        ConnectedHarvest.harvest(player, origin, state.getBlock(), TreeFellerEnchantment.SAFETY_LIMIT, origin);
        return true;
    }

    void harvestAttached(ServerPlayer player, Set<BlockPos> harvestedLogs, BlockPos dropOrigin) {
        if (!active(player)) return;
        Set<BlockPos> processed = new HashSet<>();
        for (BlockPos log : harvestedLogs) ConnectedHarvest.neighbors(log, leaf -> {
            BlockState state = player.level().getBlockState(leaf);
            if (state.is(BlockTags.LEAVES) && !processed.contains(leaf))
                ConnectedHarvest.harvestIncludingSeed(player, leaf, state.getBlock(),
                        TreeFellerEnchantment.SAFETY_LIMIT, dropOrigin, processed);
        });
    }
}
