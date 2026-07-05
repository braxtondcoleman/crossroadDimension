package com.example.examplemod.mixin;

import com.example.examplemod.enchantment.GuildEnchantmentEligibility;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EnchantmentMenu.class)
abstract class EnchantmentMenuMixin {
    @Unique private Player crossroaddimension$player;

    @Inject(method = "<init>(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/inventory/ContainerLevelAccess;)V",
            at = @At("RETURN"))
    private void crossroaddimension$capturePlayer(int containerId, Inventory inventory, ContainerLevelAccess access,
                                                  CallbackInfo callback) {
        this.crossroaddimension$player = inventory.player;
    }

    @Redirect(method = "getEnchantmentList",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/core/HolderSet$Named;stream()Ljava/util/stream/Stream;"))
    private Stream<Holder<Enchantment>> crossroaddimension$filterGuildEnchantments(HolderSet.Named<Enchantment> candidates) {
        Stream<Holder<Enchantment>> stream = candidates.stream();
        if (this.crossroaddimension$player instanceof net.minecraft.server.level.ServerPlayer serverPlayer)
            return stream.filter(enchantment -> GuildEnchantmentEligibility.eligibleForTable(serverPlayer, enchantment));
        return stream;
    }
}
