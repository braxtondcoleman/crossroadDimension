package com.example.examplemod.guild;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.event.entity.player.PlayerEnchantItemEvent;
import net.minecraft.world.level.block.state.BlockState;

public final class GuildEvents {
    private final GuildManager manager = new GuildManager();
    private final Set<UUID> cascading = new HashSet<>();
    @SubscribeEvent public void blockBroken(BreakBlockEvent event) {
        if (!event.getLevel().isClientSide() && event.getPlayer() instanceof ServerPlayer player && !event.isCanceled())
        {
            manager.trackBlock(player, event.getState());
            applyTechnique(player, event.getPos(), event.getState());
        }
    }
    @SubscribeEvent public void crafted(PlayerEvent.ItemCraftedEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) manager.trackCraft(player, event.getCrafting());
    }

    @SubscribeEvent public void enchanted(PlayerEnchantItemEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getEnchantedItem().is(Items.ENCHANTED_BOOK)
                || event.getEnchantedItem().is(Items.BOOK)) return;
        String technique = null;
        if (event.getEnchantedItem().is(TagKey.create(Registries.ITEM, Identifier.withDefaultNamespace("pickaxes"))))
            technique = "vein_miner";
        else if (event.getEnchantedItem().is(TagKey.create(Registries.ITEM, Identifier.withDefaultNamespace("axes"))))
            technique = "tree_capacitor";
        if (technique == null || !manager.unlocked(player, technique) || player.getRandom().nextInt(8) != 0) return;
        ResourceKey<Enchantment> key = ResourceKey.create(Registries.ENCHANTMENT,
                Identifier.fromNamespaceAndPath("crossroaddimension", technique));
        player.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(key).ifPresent(holder ->
                EnchantmentHelper.updateEnchantments(event.getEnchantedItem(), mutable -> mutable.set(holder, 1)));
    }

    private void applyTechnique(ServerPlayer player, BlockPos origin, BlockState originState) {
        if (cascading.contains(player.getUUID())) return;
        String technique;
        TagKey<net.minecraft.world.level.block.Block> targets;
        if (originState.is(TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("c", "ores")))) {
            technique = "vein_miner";
            targets = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("c", "ores"));
        } else if (originState.is(TagKey.create(Registries.BLOCK, Identifier.withDefaultNamespace("logs")))) {
            technique = "tree_capacitor";
            targets = TagKey.create(Registries.BLOCK, Identifier.withDefaultNamespace("logs"));
        } else return;
        if (!manager.unlocked(player, technique) || enchantmentLevel(player, technique) <= 0) return;

        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        Set<BlockPos> visited = new HashSet<>();
        queue.add(origin);
        visited.add(origin);
        cascading.add(player.getUUID());
        try {
            while (!queue.isEmpty() && visited.size() <= 64 && !player.getMainHandItem().isEmpty()) {
                BlockPos current = queue.removeFirst();
                for (BlockPos next : List.of(current.above(), current.below(), current.north(), current.south(), current.east(), current.west())) {
                    if (!visited.add(next) || visited.size() > 64) continue;
                    if (player.level().getBlockState(next).is(targets)) {
                        queue.addLast(next);
                        player.gameMode.destroyBlock(next);
                    }
                }
            }
        } finally {
            cascading.remove(player.getUUID());
        }
    }

    private int enchantmentLevel(ServerPlayer player, String id) {
        ResourceKey<Enchantment> key = ResourceKey.create(Registries.ENCHANTMENT,
                Identifier.fromNamespaceAndPath("crossroaddimension", id));
        return player.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(key)
                .map(holder -> player.getMainHandItem().getEnchantmentLevel(holder)).orElse(0);
    }
}
