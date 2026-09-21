package com.example.examplemod.hearth;

import com.example.examplemod.CrossroadDimension;
import com.example.examplemod.enchantment.GuildEnchantmentEligibility;
import com.example.examplemod.guild.GuildManager;
import com.example.examplemod.guild.GuildPlayerData;
import com.example.examplemod.network.OpenHearthPayload;
import com.example.examplemod.network.OpenCrystalMenuPayload;
import java.util.Optional;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/** Adapter only: never writes progression or maintains a second save. */
public final class HearthGuildSnapshot {
    private HearthGuildSnapshot() {}

    public static void open(ServerPlayer player) { open(player, Optional.empty()); }

    public static void open(ServerPlayer player, Optional<OpenCrystalMenuPayload> travelMenu) {
        GuildPlayerData data = new GuildManager().playerData(player);
        var enchantments = player.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        int mask = 0;
        for (int i = 0; i < OpenHearthPayload.TECHNIQUES.size(); i++) {
            var key = ResourceKey.create(Registries.ENCHANTMENT,
                    Identifier.fromNamespaceAndPath(CrossroadDimension.MODID, OpenHearthPayload.TECHNIQUES.get(i)));
            if (enchantments.get(key).map(e -> GuildEnchantmentEligibility.eligibleForTable(player, e)).orElse(false)) mask |= 1 << i;
        }
        var settlement = com.example.examplemod.settlement.SettlementSavedData.snapshot(player);
        PacketDistributor.sendToPlayer(player, new OpenHearthPayload(data.forestryProgress(), data.miningProgress(),
                rank(data.forestryProgress(), data.unlockedTechniques().contains("tree_capacitor")),
                rank(data.miningProgress(), data.unlockedTechniques().contains("vein_miner")), mask, travelMenu, HearthSavedData.get(player).foundationUnlocked(player.getUUID()), settlement.capacity(), settlement.residents().stream().map(r -> {
                    var homes=com.example.examplemod.settlement.ResidentHomes.get(player.level().getServer());
                    com.example.examplemod.settlement.PartnerService.refresh(player.level().getServer(),homes.find(player.getUUID(),r.id()));
                    return homes.view(player.getUUID(),r);
                }).toList()));
    }

    // Same rank semantics as the existing Guild info command, including the trial unlock gate.
    private static String rank(int progress, boolean trialUnlocked) {
        if (!trialUnlocked) return "Recruit";
        if (progress >= GuildManager.MASTER_PROGRESS) return "Master";
        if (progress >= GuildManager.EXPERT_PROGRESS) return "Expert";
        if (progress >= GuildManager.JOURNEYMAN_PROGRESS) return "Journeyman";
        if (progress >= GuildManager.TRIAL_PROGRESS) return "Apprentice";
        return "Recruit";
    }
}
