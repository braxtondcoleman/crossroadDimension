package com.example.examplemod.enchantment;

import com.example.examplemod.guild.GuildDiscipline;
import com.example.examplemod.guild.GuildManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import java.util.Set;

class VeinMinerIEnchantment extends GuildTechniqueEnchantment {
    private static final TagKey<Block> ORES = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("c", "ores"));
    VeinMinerIEnchantment() { this("vein_miner_i", GuildDiscipline.MINING, GuildManager.TRIAL_PROGRESS, "vein_miner"); }
    VeinMinerIEnchantment(String id, GuildDiscipline discipline, int progress, String... aliases) {
        super(id, discipline, progress, aliases);
    }
    boolean apply(ServerPlayer player, BlockPos seed, BlockState state, BlockPos dropOrigin) {
        if (!active(player) || !state.is(ORES)) return false;
        ConnectedHarvest.harvest(player, seed, state.getBlock(), limit(), dropOrigin);
        return true;
    }
    boolean applyIncludingSeed(ServerPlayer player, BlockPos seed, BlockState state, BlockPos dropOrigin,
                               Set<BlockPos> processed) {
        if (!active(player) || !state.is(ORES) || processed.contains(seed)) return false;
        ConnectedHarvest.harvestIncludingSeed(player, seed, state.getBlock(), limit(), dropOrigin, processed);
        return true;
    }
    int limit() { return 16; }
}
