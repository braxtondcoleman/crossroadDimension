package com.example.examplemod.enchantment;

import com.example.examplemod.guild.GuildDiscipline;
import com.example.examplemod.guild.GuildManager;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.enchantment.Enchantment;

/** Shared eligibility table used by enchanting offers and runtime technique activation. */
public final class GuildEnchantmentEligibility {
    private record Requirement(GuildDiscipline discipline, int progress) {}
    private static final Map<String, Requirement> REQUIREMENTS = Map.of(
            "tree_feller", new Requirement(GuildDiscipline.FORESTRY, GuildManager.TRIAL_PROGRESS),
            "woodsman", new Requirement(GuildDiscipline.FORESTRY, GuildManager.JOURNEYMAN_PROGRESS),
            "canopy", new Requirement(GuildDiscipline.FORESTRY, GuildManager.EXPERT_PROGRESS),
            "forests_grace", new Requirement(GuildDiscipline.FORESTRY, GuildManager.MASTER_PROGRESS),
            "vein_miner_i", new Requirement(GuildDiscipline.MINING, GuildManager.TRIAL_PROGRESS),
            "tunneller", new Requirement(GuildDiscipline.MINING, GuildManager.JOURNEYMAN_PROGRESS),
            "vein_miner_ii", new Requirement(GuildDiscipline.MINING, GuildManager.EXPERT_PROGRESS),
            "rift_breaker", new Requirement(GuildDiscipline.MINING, GuildManager.MASTER_PROGRESS));

    private GuildEnchantmentEligibility() {}

    public static boolean eligibleForTable(ServerPlayer player, Holder<Enchantment> enchantment) {
        if (enchantment.unwrapKey().isEmpty()) return true;
        var id = enchantment.unwrapKey().get().identifier();
        if (!"crossroaddimension".equals(id.getNamespace())) return true;
        Requirement requirement = REQUIREMENTS.get(id.getPath());
        return requirement == null || new GuildManager().canUseTechnique(player, id.getPath(),
                requirement.discipline(), requirement.progress());
    }
}
