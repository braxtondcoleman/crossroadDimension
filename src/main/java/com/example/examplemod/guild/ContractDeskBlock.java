package com.example.examplemod.guild;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.AABB;
import net.minecraft.network.chat.Component;

public final class ContractDeskBlock extends Block {
    private static final GuildManager MANAGER = new GuildManager();
    public ContractDeskBlock(Properties properties) { super(properties); }
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            var staff = level.getEntitiesOfClass(QuartermasterEntity.class, new AABB(pos).inflate(16)).stream()
                    .filter(quartermaster -> quartermaster.isAssignedTo(pos)).toList();
            if (staff.isEmpty()) player.sendSystemMessage(Component.translatable("guild.crossroaddimension.unstaffed"));
            else if (staff.stream().allMatch(QuartermasterEntity::isSleeping))
                player.sendSystemMessage(Component.translatable("guild.crossroaddimension.sleeping"));
            else MANAGER.open(serverPlayer, pos);
        }
        return InteractionResult.SUCCESS;
    }
}
