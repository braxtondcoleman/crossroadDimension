package com.example.examplemod.enchantment;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import java.util.Set;

/** Routes a player break to independent technique handlers and prevents recursive event cascades. */
public final class GuildEnchantmentDispatcher {
    private final Set<UUID> cascading = new HashSet<>();
    private final TreeFellerEnchantment treeFeller = new TreeFellerEnchantment();
    private final WoodsmanEnchantment woodsman = new WoodsmanEnchantment();
    private final CanopyEnchantment canopy = new CanopyEnchantment();
    private final VeinMinerIEnchantment veinOne = new VeinMinerIEnchantment();
    private final VeinMinerIIEnchantment veinTwo = new VeinMinerIIEnchantment();
    private final TunnellerEnchantment tunneller = new TunnellerEnchantment();
    private final RiftBreakerEnchantment riftBreaker = new RiftBreakerEnchantment();

    public void onBlockBroken(ServerPlayer player, BlockPos origin, BlockState state) {
        if (!cascading.add(player.getUUID())) return;
        try {
            if (woodsman.apply(player, origin, state)) return;
            if (treeFeller.applies(player, state)) {
                Set<BlockPos> logs = treeFeller.collect(player, origin, state);
                treeFeller.harvest(player, origin, state);
                canopy.harvestAttached(player, logs, origin);
                return;
            }
            if (canopy.apply(player, origin, state)) return;
            if (riftBreaker.apply(player, origin, state)) return;
            if (tunneller.apply(player, origin, state, veinTwo, veinOne)) return;
            TunnellerEnchantment.applyVein(player, origin, state, origin, veinTwo, veinOne);
        } finally {
            cascading.remove(player.getUUID());
        }
    }
}
