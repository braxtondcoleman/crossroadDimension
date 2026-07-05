package com.example.examplemod.enchantment;

import com.example.examplemod.guild.GuildDiscipline;
import com.example.examplemod.guild.GuildManager;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.tags.ItemTags;

/** Common item-enchantment and Guild-eligibility gate for technique handlers. */
abstract class GuildTechniqueEnchantment {
    private final String id;
    private final GuildDiscipline discipline;
    private final int requiredProgress;
    private final String[] compatibilityIds;

    GuildTechniqueEnchantment(String id, GuildDiscipline discipline, int requiredProgress, String... compatibilityIds) {
        this.id = id;
        this.discipline = discipline;
        this.requiredProgress = requiredProgress;
        this.compatibilityIds = compatibilityIds;
    }

    final boolean active(ServerPlayer player) {
        boolean correctTool = discipline == GuildDiscipline.FORESTRY
                ? player.getMainHandItem().is(ItemTags.AXES) : player.getMainHandItem().is(ItemTags.PICKAXES);
        if (!correctTool) return false;
        boolean eligible = new GuildManager().canUseTechnique(player, id, discipline, requiredProgress);
        return eligible && (hasEnchantment(player, id) || hasCompatibleEnchantment(player));
    }

    private boolean hasCompatibleEnchantment(ServerPlayer player) {
        for (String compatibilityId : compatibilityIds) if (hasEnchantment(player, compatibilityId)) return true;
        return false;
    }

    static boolean hasEnchantment(ServerPlayer player, String id) {
        ResourceKey<Enchantment> key = ResourceKey.create(Registries.ENCHANTMENT,
                Identifier.fromNamespaceAndPath("crossroaddimension", id));
        return player.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(key)
                .map(holder -> player.getMainHandItem().getEnchantmentLevel(holder) > 0).orElse(false);
    }
}
