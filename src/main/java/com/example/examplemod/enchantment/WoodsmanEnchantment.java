package com.example.examplemod.enchantment;

import com.example.examplemod.guild.GuildDiscipline;
import com.example.examplemod.guild.GuildManager;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

final class WoodsmanEnchantment extends GuildTechniqueEnchantment {
    private static final Set<Block> TARGETS = Set.of(Blocks.CRIMSON_STEM, Blocks.WARPED_STEM, Blocks.MUSHROOM_STEM,
            Blocks.RED_MUSHROOM_BLOCK, Blocks.BROWN_MUSHROOM_BLOCK);
    WoodsmanEnchantment() { super("woodsman", GuildDiscipline.FORESTRY, GuildManager.JOURNEYMAN_PROGRESS); }
    static boolean isTarget(BlockState state) { return TARGETS.contains(state.getBlock()); }
    boolean apply(ServerPlayer player, BlockPos origin, BlockState state) {
        if (!active(player) || !isTarget(state)) return false;
        ConnectedHarvest.harvest(player, origin, state.getBlock(), TreeFellerEnchantment.SAFETY_LIMIT, origin);
        return true;
    }
}
