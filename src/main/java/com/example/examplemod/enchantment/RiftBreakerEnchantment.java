package com.example.examplemod.enchantment;

import com.example.examplemod.guild.GuildDiscipline;
import com.example.examplemod.guild.GuildManager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

final class RiftBreakerEnchantment extends GuildTechniqueEnchantment {
    RiftBreakerEnchantment() { super("rift_breaker", GuildDiscipline.MINING, GuildManager.MASTER_PROGRESS); }
    boolean apply(ServerPlayer player, BlockPos origin, BlockState state) {
        if (!active(player) || !(state.is(Blocks.OBSIDIAN) || state.is(Blocks.CRYING_OBSIDIAN))) return false;
        ConnectedHarvest.harvest(player, origin, state.getBlock(), 8, origin);
        return true;
    }
}
