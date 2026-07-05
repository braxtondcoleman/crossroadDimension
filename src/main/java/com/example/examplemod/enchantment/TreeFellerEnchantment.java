package com.example.examplemod.enchantment;

import com.example.examplemod.guild.GuildDiscipline;
import com.example.examplemod.guild.GuildManager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.state.BlockState;
import java.util.Set;

final class TreeFellerEnchantment extends GuildTechniqueEnchantment {
    static final int SAFETY_LIMIT = 4096;
    TreeFellerEnchantment() { super("tree_feller", GuildDiscipline.FORESTRY, GuildManager.TRIAL_PROGRESS, "tree_capacitor"); }
    boolean applies(ServerPlayer player, BlockState state) {
        return active(player) && state.is(BlockTags.LOGS) && !WoodsmanEnchantment.isTarget(state);
    }
    int harvest(ServerPlayer player, BlockPos origin, BlockState state) {
        return ConnectedHarvest.harvest(player, origin, state.getBlock(), SAFETY_LIMIT, origin);
    }
    Set<BlockPos> collect(ServerPlayer player, BlockPos origin, BlockState state) {
        return ConnectedHarvest.collect(player.level(), origin, state.getBlock(), SAFETY_LIMIT);
    }
}
