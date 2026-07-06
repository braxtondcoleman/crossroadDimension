package com.example.examplemod.cannon;

import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Vanilla-style vehicle placement without inheriting any boat behavior. */
public final class CannonItem extends Item {
    private final EntityType<CannonEntity> entityType;

    public CannonItem(EntityType<CannonEntity> entityType, Item.Properties properties) {
        super(properties);
        this.entityType = entityType;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        HitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.ANY);
        if (hit.getType() != HitResult.Type.BLOCK) return InteractionResult.PASS;

        Vec3 view = player.getViewVector(1.0F);
        List<Entity> entities = level.getEntities(player, player.getBoundingBox().expandTowards(view.scale(5.0)).inflate(1.0), EntitySelector.CAN_BE_PICKED);
        Vec3 eye = player.getEyePosition();
        for (Entity entity : entities) {
            AABB bounds = entity.getBoundingBox().inflate(entity.getPickRadius());
            if (bounds.contains(eye)) return InteractionResult.PASS;
        }

        CannonEntity cannon = entityType.create(level, EntitySpawnReason.SPAWN_ITEM_USE);
        if (cannon == null) return InteractionResult.FAIL;
        cannon.setPos(hit.getLocation());
        cannon.setYRot(player.getYRot());
        if (!level.noCollision(cannon, cannon.getBoundingBox())) return InteractionResult.FAIL;

        if (!level.isClientSide()) {
            if (level instanceof ServerLevel serverLevel) {
                EntityType.<CannonEntity>createDefaultStackConfig(serverLevel, stack, player).accept(cannon);
            }
            level.addFreshEntity(cannon);
            level.gameEvent(player, GameEvent.ENTITY_PLACE, hit.getLocation());
            stack.consume(1, player);
        }
        player.awardStat(Stats.ITEM_USED.get(this));
        return InteractionResult.SUCCESS;
    }
}
