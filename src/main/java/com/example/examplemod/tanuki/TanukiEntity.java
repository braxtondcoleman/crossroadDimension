package com.example.examplemod.tanuki;

import com.example.examplemod.CrossroadDimension;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.util.GeckoLibUtil;
import java.util.EnumSet;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public final class TanukiEntity extends PathfinderMob implements GeoEntity {
    private static final EntityDataAccessor<Integer> FORM = SynchedEntityData.defineId(TanukiEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> MAGICAL = SynchedEntityData.defineId(TanukiEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> FLEEING = SynchedEntityData.defineId(TanukiEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> CALMING_DOWN = SynchedEntityData.defineId(TanukiEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> TANUKI_SLEEPING = SynchedEntityData.defineId(TanukiEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> CURIOUS = SynchedEntityData.defineId(TanukiEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> VILLAGER_ACTION = SynchedEntityData.defineId(TanukiEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> ACTION_REVERSING = SynchedEntityData.defineId(TanukiEntity.class, EntityDataSerializers.BOOLEAN);

    private static final int FLEE_TICKS = 8 * 20;
    private static final int SAFE_COOLDOWN_TICKS = 5 * 20;
    private static final int ITEM_INSPECT_REVERSE_TICKS = 5;
    private static final int BOW_REVERSE_TICKS = 30;
    private static final double SAFE_DISTANCE = 14.0;
    private static final double NORMAL_STROLL_SPEED = 0.45;
    private static final double FLEE_SPEED = 1.15;
    private static final float FLEE_WALK_ANIMATION_SPEED = (float)(FLEE_SPEED / NORMAL_STROLL_SPEED);
    private static final String ANIMAL_MOVEMENT_CONTROLLER = "animal_movement";
    private static final String VILLAGER_MOVEMENT_CONTROLLER = "villager_movement";
    private static final String TAIL_CONTROLLER = "tail";
    private static final String ACTION_CONTROLLER = "villager_action";

    private static final RawAnimation ANIMAL_IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation ANIMAL_WALK = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation ANIMAL_CURIOUS = RawAnimation.begin().thenPlayAndHold("curious");
    private static final RawAnimation ANIMAL_SLEEP = RawAnimation.begin().thenLoop("sleep");
    private static final RawAnimation ANIMAL_TAIL_WAG = RawAnimation.begin().thenLoop("tail_wag");
    private static final RawAnimation VILLAGER_IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation VILLAGER_WALK = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation VILLAGER_TAIL_WAG = RawAnimation.begin().thenLoop("tail_wag");
    private static final RawAnimation VILLAGER_ITEM_INSPECT = RawAnimation.begin().thenPlayAndHold("item_inspect");
    private static final RawAnimation VILLAGER_BOW = RawAnimation.begin().thenPlayAndHold("bow");

    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    private @Nullable UUID fleeTargetUuid;
    private boolean shouldReturnToVillager;
    private int fleeTicks;
    private int safeTicks;
    private int actionReverseTicks;

    public TanukiEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        xpReward = 3;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(FORM, TanukiForm.ANIMAL.ordinal());
        builder.define(MAGICAL, false);
        builder.define(FLEEING, false);
        builder.define(CALMING_DOWN, false);
        builder.define(TANUKI_SLEEPING, false);
        builder.define(CURIOUS, false);
        builder.define(VILLAGER_ACTION, VillagerAction.NONE.ordinal());
        builder.define(ACTION_REVERSING, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new FleeAttackerGoal());
        goalSelector.addGoal(2, new CuriousGoal());
        goalSelector.addGoal(3, new TanukiStrollGoal());
        goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 7.0F));
        goalSelector.addGoal(5, new RandomLookAroundGoal(this));
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        tickVillagerAction();
        tickTransformationReturn(level);
    }

    private void tickTransformationReturn(ServerLevel level) {
        if (!shouldReturnToVillager || !isAnimalForm() || !isMagicalTanuki()) {
            setCalmingDown(false);
            return;
        }

        LivingEntity target = getFleeTarget(level);
        boolean safe = target == null || !target.isAlive() || distanceToSqr(target) > SAFE_DISTANCE * SAFE_DISTANCE;
        if (fleeTicks > 0) {
            fleeTicks--;
            setFleeing(true);
            setCalmingDown(false);
            safeTicks = 0;
            return;
        }

        setFleeing(false);
        if (!safe) {
            safeTicks = 0;
            setCalmingDown(false);
            return;
        }

        setCalmingDown(true);
        if (++safeTicks >= SAFE_COOLDOWN_TICKS) {
            shouldReturnToVillager = false;
            fleeTargetUuid = null;
            safeTicks = 0;
            setCalmingDown(false);
            playPoof(level);
            setForm(TanukiForm.VILLAGER);
        }
    }

    private void tickVillagerAction() {
        if (getVillagerAction() == VillagerAction.NONE || !isActionReversing()) return;
        if (--actionReverseTicks <= 0) {
            setVillagerAction(VillagerAction.NONE);
            setActionReversing(false);
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        boolean wasVillager = isVillagerForm();
        boolean hurt = super.hurtServer(level, source, damage);
        if (hurt && wasVillager && isAlive()) transformVillagerToAnimal(level, source.getEntity());
        return hurt;
    }

    private void transformVillagerToAnimal(ServerLevel level, @Nullable Entity attacker) {
        playPoof(level);
        setMagicalTanuki(true);
        setForm(TanukiForm.ANIMAL);
        setTanukiSleeping(false);
        shouldReturnToVillager = true;
        fleeTicks = FLEE_TICKS;
        safeTicks = 0;
        setFleeing(true);
        setCalmingDown(false);
        if (attacker instanceof LivingEntity living) {
            fleeTargetUuid = living.getUUID();
            setLastHurtByMob(living);
        }
    }

    private void playPoof(ServerLevel level) {
        playSound(CrossroadDimension.TANUKI_POOF.get(), 0.9F, 0.95F + random.nextFloat() * 0.15F);
        level.sendParticles(ParticleTypes.POOF, getX(), getY(0.55), getZ(), 18, 0.35, 0.25, 0.35, 0.08);
        level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX(), getY(0.55), getZ(), 6, 0.25, 0.2, 0.25, 0.015);
    }

    private @Nullable LivingEntity getFleeTarget(ServerLevel level) {
        if (fleeTargetUuid != null && level.getEntity(fleeTargetUuid) instanceof LivingEntity living) return living;
        return getLastHurtByMob();
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return isTanukiSleeping() ? null : SoundEvents.FOX_AMBIENT;
    }

    @Override
    protected @Nullable SoundEvent getHurtSound(DamageSource source) {
        return isVillagerForm() ? null : SoundEvents.FOX_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.FOX_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 1.5F;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<TanukiEntity>(ANIMAL_MOVEMENT_CONTROLLER, 0, test -> {
            TanukiEntity tanuki = test.animatable();
            if (!tanuki.isAnimalForm()) {
                test.setControllerSpeed(1.0F);
                return PlayState.STOP;
            }
            test.setControllerSpeed(tanuki.getMovementAnimationSpeed());
            if (tanuki.isTanukiSleeping()) return test.setAndContinue(ANIMAL_SLEEP);
            if (tanuki.isFleeing()) return test.setAndContinue(ANIMAL_WALK);
            if (tanuki.isCurious()) return test.setAndContinue(ANIMAL_CURIOUS);
            return test.setAndContinue(test.isMoving() ? ANIMAL_WALK : ANIMAL_IDLE);
        }));
        controllers.add(new AnimationController<TanukiEntity>(VILLAGER_MOVEMENT_CONTROLLER, 4, test -> {
            TanukiEntity tanuki = test.animatable();
            if (!tanuki.isVillagerForm()) {
                test.setControllerSpeed(1.0F);
                return PlayState.STOP;
            }
            return test.setAndContinue(test.isMoving() ? VILLAGER_WALK : VILLAGER_IDLE);
        }));
        controllers.add(new AnimationController<TanukiEntity>(ACTION_CONTROLLER, 0, test -> {
            TanukiEntity tanuki = test.animatable();
            VillagerAction action = tanuki.getVillagerAction();
            if (!tanuki.isVillagerForm() || action == VillagerAction.NONE) {
                test.setControllerSpeed(1.0F);
                return PlayState.STOP;
            }
            test.setControllerSpeed(tanuki.isActionReversing() ? -2.0F : 1.0F);
            return test.setAndContinue(action == VillagerAction.BOW ? VILLAGER_BOW : VILLAGER_ITEM_INSPECT);
        }));
        controllers.add(new AnimationController<TanukiEntity>(TAIL_CONTROLLER, 0, test -> {
            TanukiEntity tanuki = test.animatable();
            if (tanuki.isTanukiSleeping()) return PlayState.STOP;
            test.setControllerSpeed(tanuki.getMovementAnimationSpeed());
            return test.setAndContinue(tanuki.isVillagerForm() ? VILLAGER_TAIL_WAG : ANIMAL_TAIL_WAG);
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putString("TanukiForm", getForm().name());
        output.putBoolean("MagicalTanuki", isMagicalTanuki());
        output.putBoolean("TanukiFleeing", isFleeing());
        output.putBoolean("TanukiCalmingDown", isCalmingDown());
        output.putBoolean("TanukiSleeping", isTanukiSleeping());
        output.putBoolean("ReturnToVillager", shouldReturnToVillager);
        output.putInt("TanukiFleeTicks", fleeTicks);
        output.putInt("TanukiSafeTicks", safeTicks);
        output.putString("TanukiAction", getVillagerAction().name());
        output.putBoolean("TanukiActionReversing", isActionReversing());
        output.putInt("TanukiActionReverseTicks", actionReverseTicks);
        if (fleeTargetUuid != null) output.putString("TanukiFleeTarget", fleeTargetUuid.toString());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        TanukiForm loadedForm = TanukiForm.byName(input.getStringOr("TanukiForm",
                input.getStringOr("Form", input.getStringOr("form", TanukiForm.ANIMAL.name()))));
        setForm(loadedForm);
        boolean defaultMagical = loadedForm == TanukiForm.VILLAGER;
        setMagicalTanuki(input.getBooleanOr("MagicalTanuki",
                input.getBooleanOr("Magical", input.getBooleanOr("magical", defaultMagical))));
        setFleeing(input.getBooleanOr("TanukiFleeing", false));
        setCalmingDown(input.getBooleanOr("TanukiCalmingDown", false));
        setTanukiSleeping(input.getBooleanOr("TanukiSleeping", input.getBooleanOr("SleepingTanuki", false)));
        shouldReturnToVillager = input.getBooleanOr("ReturnToVillager", false);
        fleeTicks = input.getIntOr("TanukiFleeTicks", 0);
        safeTicks = input.getIntOr("TanukiSafeTicks", 0);
        setVillagerAction(VillagerAction.byName(input.getStringOr("TanukiAction", VillagerAction.NONE.name())));
        setActionReversing(input.getBooleanOr("TanukiActionReversing", false));
        actionReverseTicks = input.getIntOr("TanukiActionReverseTicks", 0);
        fleeTargetUuid = readUuid(input.getStringOr("TanukiFleeTarget", ""));
    }

    private static @Nullable UUID readUuid(String value) {
        if (value.isEmpty()) return null;
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    public TanukiForm getForm() {
        return TanukiForm.byId(entityData.get(FORM));
    }

    public boolean isAnimalForm() {
        return getForm() == TanukiForm.ANIMAL;
    }

    public boolean isVillagerForm() {
        return getForm() == TanukiForm.VILLAGER;
    }

    public void setForm(TanukiForm form) {
        entityData.set(FORM, form.ordinal());
        if (form == TanukiForm.VILLAGER) {
            setTanukiSleeping(false);
            setCurious(false);
            setFleeing(false);
            setCalmingDown(false);
        }
    }

    public boolean isMagicalTanuki() {
        return entityData.get(MAGICAL);
    }

    public void setMagicalTanuki(boolean magical) {
        entityData.set(MAGICAL, magical);
    }

    public boolean shouldShowAnimalLeaf() {
        return isAnimalForm() && isMagicalTanuki();
    }

    public boolean isFleeing() {
        return entityData.get(FLEEING);
    }

    private void setFleeing(boolean fleeing) {
        entityData.set(FLEEING, fleeing);
    }

    public boolean isCalmingDown() {
        return entityData.get(CALMING_DOWN);
    }

    private void setCalmingDown(boolean calmingDown) {
        entityData.set(CALMING_DOWN, calmingDown);
    }

    private float getMovementAnimationSpeed() {
        return isAnimalForm() && isFleeing() ? FLEE_WALK_ANIMATION_SPEED : 1.0F;
    }

    public boolean isTanukiSleeping() {
        return isAnimalForm() && entityData.get(TANUKI_SLEEPING);
    }

    public void setTanukiSleeping(boolean sleeping) {
        entityData.set(TANUKI_SLEEPING, sleeping && isAnimalForm());
    }

    public boolean shouldHideSleepingLegs() {
        return isTanukiSleeping();
    }

    public boolean isCurious() {
        return entityData.get(CURIOUS);
    }

    private void setCurious(boolean curious) {
        entityData.set(CURIOUS, curious && isAnimalForm());
    }

    public VillagerAction getVillagerAction() {
        return VillagerAction.byId(entityData.get(VILLAGER_ACTION));
    }

    public void startVillagerAction(VillagerAction action) {
        if (!isVillagerForm() || action == VillagerAction.NONE) return;
        setVillagerAction(action);
        setActionReversing(false);
        actionReverseTicks = 0;
    }

    public void stopVillagerAction() {
        VillagerAction action = getVillagerAction();
        if (action == VillagerAction.NONE || isActionReversing()) return;
        setActionReversing(true);
        actionReverseTicks = action == VillagerAction.BOW ? BOW_REVERSE_TICKS : ITEM_INSPECT_REVERSE_TICKS;
    }

    private void setVillagerAction(VillagerAction action) {
        entityData.set(VILLAGER_ACTION, action.ordinal());
    }

    public boolean isActionReversing() {
        return entityData.get(ACTION_REVERSING);
    }

    private void setActionReversing(boolean reversing) {
        entityData.set(ACTION_REVERSING, reversing);
    }

    public enum TanukiForm {
        ANIMAL,
        VILLAGER;

        private static TanukiForm byId(int id) {
            return id >= 0 && id < values().length ? values()[id] : ANIMAL;
        }

        private static TanukiForm byName(String name) {
            for (TanukiForm form : values()) {
                if (form.name().equalsIgnoreCase(name)) return form;
            }
            return ANIMAL;
        }
    }

    public enum VillagerAction {
        NONE,
        ITEM_INSPECT,
        BOW;

        private static VillagerAction byId(int id) {
            return id >= 0 && id < values().length ? values()[id] : NONE;
        }

        private static VillagerAction byName(String name) {
            for (VillagerAction action : values()) {
                if (action.name().equalsIgnoreCase(name)) return action;
            }
            return NONE;
        }
    }

    private final class FleeAttackerGoal extends Goal {
        private @Nullable Vec3 wantedPosition;

        private FleeAttackerGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (!isAnimalForm() || !isFleeing() || !(level() instanceof ServerLevel serverLevel)) return false;
            LivingEntity target = getFleeTarget(serverLevel);
            if (target == null || !target.isAlive()) return false;
            wantedPosition = DefaultRandomPos.getPosAway(TanukiEntity.this, 16, 7, target.position());
            return wantedPosition != null;
        }

        @Override
        public boolean canContinueToUse() {
            return isAnimalForm() && isFleeing() && !getNavigation().isDone();
        }

        @Override
        public void start() {
            if (wantedPosition != null) getNavigation().moveTo(wantedPosition.x, wantedPosition.y, wantedPosition.z, 1.15);
        }

        @Override
        public void tick() {
            if (tickCount % 10 != 0 || !(level() instanceof ServerLevel serverLevel)) return;
            LivingEntity target = getFleeTarget(serverLevel);
            if (target == null) return;
            Vec3 next = DefaultRandomPos.getPosAway(TanukiEntity.this, 16, 7, target.position());
            if (next != null) getNavigation().moveTo(next.x, next.y, next.z, 1.15);
        }
    }

    private final class CuriousGoal extends Goal {
        private int curiousTicks;
        private float lockedBodyYaw;

        private CuriousGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return isAnimalForm() && !isTanukiSleeping() && !isFleeing() && getVillagerAction() == VillagerAction.NONE
                    && getRandom().nextInt(reducedTickDelay(240)) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return curiousTicks > 0 && isAnimalForm() && !isFleeing();
        }

        @Override
        public void start() {
            curiousTicks = Mth.nextInt(getRandom(), 45, 80);
            lockedBodyYaw = yBodyRot;
            getNavigation().stop();
            setCurious(true);
        }

        @Override
        public void stop() {
            curiousTicks = 0;
            setCurious(false);
        }

        @Override
        public void tick() {
            getNavigation().stop();
            yBodyRot = lockedBodyYaw;
            setYRot(lockedBodyYaw);
            curiousTicks--;
        }
    }

    private final class TanukiStrollGoal extends WaterAvoidingRandomStrollGoal {
        private TanukiStrollGoal() {
            super(TanukiEntity.this, 0.45);
        }

        @Override
        public boolean canUse() {
            return canStroll() && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return canStroll() && super.canContinueToUse();
        }

        private boolean canStroll() {
            return !isFleeing() && !isTanukiSleeping() && !isCurious() && getVillagerAction() == VillagerAction.NONE;
        }
    }
}
