package com.example.examplemod.guild;

import com.example.examplemod.enchantment.GuildEnchantmentDispatcher;
import com.example.examplemod.enchantment.ForestsGraceEnchantment;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;

public final class GuildEvents {
    private final GuildManager manager = new GuildManager();
    private final GuildEnchantmentDispatcher gathering = new GuildEnchantmentDispatcher();
    private final ForestsGraceEnchantment forestsGrace = new ForestsGraceEnchantment();
    @SubscribeEvent public void blockBroken(BreakBlockEvent event) {
        if (!event.getLevel().isClientSide() && event.getPlayer() instanceof ServerPlayer player && !event.isCanceled())
        {
            manager.trackBlock(player, event.getState());
            gathering.onBlockBroken(player, event.getPos(), event.getState());
        }
    }
    @SubscribeEvent public void crafted(PlayerEvent.ItemCraftedEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) manager.trackCraft(player, event.getCrafting());
    }
    @SubscribeEvent public void blockDrops(BlockDropsEvent event) { forestsGrace.duplicateDrops(event); }

}
