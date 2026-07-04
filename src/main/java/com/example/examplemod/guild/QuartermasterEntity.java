package com.example.examplemod.guild;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A dedicated, persistent Guild staff entity with no villager profession, trade, breed, or village brain. */
public final class QuartermasterEntity extends PathfinderMob implements GeoEntity {
    private static final int OUTPOST_RADIUS = 7;
    private static final String ANIMATION_CONTROLLER = "quartermaster";
    private static final String HURT_TRIGGER = "hurt";
    private static final RawAnimation IDLE_ANIMATION = RawAnimation.begin().thenLoop("animation.quarter_master.idle");
    private static final RawAnimation WALK_ANIMATION = RawAnimation.begin().thenLoop("animation.quarter_master.walk");
    private static final RawAnimation SLEEP_ANIMATION = RawAnimation.begin().thenPlayAndHold("animation.quarter_master.sleep");
    private static final RawAnimation HURT_ANIMATION = RawAnimation.begin().thenPlay("animation.quarter_master.hurt");
    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);

    public QuartermasterEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public void assignToDesk(BlockPos desk) {
        setHomeTo(desk.immutable(), OUTPOST_RADIUS);
    }

    public boolean isAssignedTo(BlockPos desk) {
        return hasHome() && getHomePosition().equals(desk);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new SleepAtOutpostGoal(this));
        goalSelector.addGoal(2, new MoveTowardsRestrictionGoal(this, 0.6));
        goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 0.45));
        goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(5, new RandomLookAroundGoal(this));
    }

    @Override public InteractionResult mobInteract(Player player, InteractionHand hand) { return InteractionResult.PASS; }
    @Override protected @Nullable SoundEvent getAmbientSound() { return isSleeping() ? null : SoundEvents.VILLAGER_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.VILLAGER_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.VILLAGER_DEATH; }

    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<QuartermasterEntity>(ANIMATION_CONTROLLER, 4, test -> {
            if (test.controller().isPlayingTriggeredAnimation()) return PlayState.CONTINUE;
            if (test.animatable().isSleeping()) return test.setAndContinue(SLEEP_ANIMATION);
            return test.setAndContinue(test.isMoving() ? WALK_ANIMATION : IDLE_ANIMATION);
        }).triggerableAnim(HURT_TRIGGER, HURT_ANIMATION).receiveTriggeredAnimations());
    }
    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return animationCache; }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        boolean hurt = super.hurtServer(level, source, damage);
        if (hurt) triggerAnim(ANIMATION_CONTROLLER, HURT_TRIGGER);
        return hurt;
    }

    private static final class SleepAtOutpostGoal extends Goal {
        private final QuartermasterEntity mob;
        private BlockPos bed;
        private Path pathToBed;
        private SleepAtOutpostGoal(QuartermasterEntity mob) {
            this.mob = mob;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }
        @Override public boolean canUse() {
            if (!mob.hasHome() || !mob.level().isDarkOutside()) return false;
            if (mob.isSleeping()) return true;
            bed = findBed();
            if (bed == null) return false;
            pathToBed = findPathBesideBed();
            return pathToBed != null;
        }
        @Override public boolean canContinueToUse() { return mob.level().isDarkOutside() && (mob.isSleeping() || (bed != null && !mob.getNavigation().isDone())); }
        @Override public void start() {
            if (!mob.isSleeping()) mob.getNavigation().moveTo(pathToBed, 0.65);
        }
        @Override public void tick() {
            if (!mob.isSleeping() && bed != null && mob.blockPosition().closerThan(bed, 1.5)) {
                mob.getNavigation().stop();
                mob.startSleeping(bed);
            }
        }
        @Override public void stop() {
            if (!mob.level().isDarkOutside() && mob.isSleeping()) mob.stopSleeping();
            bed = null;
            pathToBed = null;
        }
        private @Nullable Path findPathBesideBed() {
            BlockPos otherHalf = bed.relative(BedBlock.getConnectedDirection(mob.level().getBlockState(bed)));
            Set<BlockPos> uniqueCandidates = new HashSet<>();
            for (BlockPos bedHalf : List.of(bed, otherHalf)) {
                Direction.Plane.HORIZONTAL.forEach(direction -> uniqueCandidates.add(bedHalf.relative(direction)));
            }

            List<BlockPos> candidates = uniqueCandidates.stream()
                    .filter(this::canStandAt)
                    .sorted(Comparator.comparingDouble(pos -> Vec3.atBottomCenterOf(pos).distanceToSqr(mob.position())))
                    .toList();
            for (BlockPos candidate : candidates) {
                Path path = mob.getNavigation().createPath(candidate, 0);
                if (path != null && path.canReach() && path.getEndNode() != null
                        && path.getEndNode().asBlockPos().equals(candidate)) return path;
            }
            return null;
        }
        private boolean canStandAt(BlockPos candidate) {
            if (!mob.getNavigation().isStableDestination(candidate)) return false;
            BlockPos floor = candidate.below();
            if (!mob.level().getBlockState(floor).isFaceSturdy(mob.level(), floor, Direction.UP)) return false;
            if (WalkNodeEvaluator.getPathTypeStatic(mob, candidate) != PathType.WALKABLE) return false;
            Vec3 offset = Vec3.atBottomCenterOf(candidate).subtract(mob.position());
            return mob.level().noCollision(mob, mob.getBoundingBox().move(offset));
        }
        private @Nullable BlockPos findBed() {
            BlockPos home = mob.getHomePosition();
            for (BlockPos pos : BlockPos.betweenClosed(home.offset(-10, -6, -10), home.offset(10, 3, 10))) {
                if (mob.level().getBlockState(pos).isBed(mob.level(), pos, mob)) return pos.immutable();
            }
            return null;
        }
    }
}
