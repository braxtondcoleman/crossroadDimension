package com.example.examplemod.enchantment;

import com.example.examplemod.guild.GuildDiscipline;
import com.example.examplemod.guild.GuildManager;

final class VeinMinerIIEnchantment extends VeinMinerIEnchantment {
    VeinMinerIIEnchantment() { super("vein_miner_ii", GuildDiscipline.MINING, GuildManager.EXPERT_PROGRESS, "vein_miner_2"); }
    @Override int limit() { return 32; }
}
