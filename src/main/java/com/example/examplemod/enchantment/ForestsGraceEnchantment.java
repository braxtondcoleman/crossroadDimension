package com.example.examplemod.enchantment;

import com.example.examplemod.guild.GuildDiscipline;
import com.example.examplemod.guild.GuildManager;
import java.util.List;
import java.util.Set;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.level.BlockDropsEvent;

/** Logging Master technique: independently duplicates each real vanilla drop stack at 20%. */
public final class ForestsGraceEnchantment {
    private static final String ID = "forests_grace";
    private static final float DUPLICATION_CHANCE = 0.20F;
    private static final Set<Block> EXTRA_TREE_BLOCKS = Set.of(Blocks.MUSHROOM_STEM, Blocks.RED_MUSHROOM_BLOCK,
            Blocks.BROWN_MUSHROOM_BLOCK, Blocks.COCOA, Blocks.NETHER_WART_BLOCK, Blocks.WARPED_WART_BLOCK);

    public void duplicateDrops(BlockDropsEvent event) {
        if (!(event.getBreaker() instanceof ServerPlayer player) || !eligibleBlock(event.getState())) return;
        ItemStack tool = event.getTool();
        if (!tool.is(ItemTags.AXES) || !hasEnchantment(player, tool)
                || !new GuildManager().canUseTechnique(player, ID, GuildDiscipline.FORESTRY, GuildManager.MASTER_PROGRESS)) return;

        for (ItemEntity original : List.copyOf(event.getDrops())) {
            if (original.getItem().isEmpty() || player.getRandom().nextFloat() >= DUPLICATION_CHANCE) continue;
            ItemEntity duplicate = new ItemEntity(event.getLevel(), original.getX(), original.getY(), original.getZ(),
                    original.getItem().copy());
            duplicate.setDeltaMovement(original.getDeltaMovement());
            duplicate.setDefaultPickUpDelay();
            event.getDrops().add(duplicate);
        }
    }

    private static boolean eligibleBlock(BlockState state) {
        return state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES) || EXTRA_TREE_BLOCKS.contains(state.getBlock());
    }

    private static boolean hasEnchantment(ServerPlayer player, ItemStack tool) {
        ResourceKey<Enchantment> key = ResourceKey.create(Registries.ENCHANTMENT,
                Identifier.fromNamespaceAndPath("crossroaddimension", ID));
        return player.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(key)
                .map(holder -> tool.getEnchantmentLevel(holder) > 0).orElse(false);
    }
}
