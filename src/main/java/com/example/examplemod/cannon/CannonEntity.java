package com.example.examplemod.cannon;

import com.example.examplemod.CrossroadDimension;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A deliberately small cannon vehicle with explicit driver and loaded-passenger roles. */
public final class CannonEntity extends AbstractBoat implements GeoEntity {
    private static final EntityDataAccessor<Boolean> PRIMED = SynchedEntityData.defineId(CannonEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> BARREL_PITCH = SynchedEntityData.defineId(CannonEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> LOADED_FIRST = SynchedEntityData.defineId(CannonEntity.class, EntityDataSerializers.BOOLEAN);
    private static final int FIRE_COOLDOWN_TICKS = 30;
    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    private int fireCooldown;
    private float leftWheelRotation;
    private float rightWheelRotation;
    private boolean inputLeft;
    private boolean inputRight;

    public CannonEntity(EntityType<? extends CannonEntity> type, Level level) {
        super(type, level, () -> CrossroadDimension.CANNON_ITEM.get());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(PRIMED, false);
        builder.define(BARREL_PITCH, 0.0F);
        builder.define(LOADED_FIRST, false);
    }

    @Override
    public void tick() {
        float yawBeforeMovement = getYRot();
        super.tick();
        if (level().isClientSide()) {
            double dx = getX() - xo;
            double dz = getZ() - zo;
            double forwardX = -Mth.sin(getYRot() * Mth.DEG_TO_RAD);
            double forwardZ = Mth.cos(getYRot() * Mth.DEG_TO_RAD);
            float linearTravel = (float)(dx * forwardX + dz * forwardZ);
            float turnTravel = Mth.wrapDegrees(getYRot() - yawBeforeMovement) * Mth.DEG_TO_RAD * 0.7F;
            if (Math.abs(turnTravel) < 0.0001F && inputLeft != inputRight) {
                turnTravel = inputRight ? 0.02F : -0.02F;
            }
            leftWheelRotation += (linearTravel - turnTravel) / 0.42F;
            rightWheelRotation += (linearTravel + turnTravel) / 0.42F;
        }
        setDeltaMovement(getDeltaMovement().multiply(0.72, 1.0, 0.72));
        if (!level().isClientSide()) {
            if (fireCooldown > 0) fireCooldown--;
            Entity driver = getDriverPassenger();
            if (driver instanceof Player player) {
                float elevation = Mth.clamp(-player.getXRot(), -5.0F, 50.0F);
                if (Math.abs(elevation - getBarrelPitch()) >= 0.25F) setBarrelPitch(elevation);
            }
        }

        Entity loaded = getLoadedPassenger();
        if (loaded != null && !loaded.isInvisible()) loaded.setInvisible(true);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        ItemStack held = player.getItemInHand(hand);
        if (held.is(Items.GUNPOWDER) && !isPrimed()) {
            if (!level().isClientSide()) {
                setPrimed(true);
                held.consume(1, player);
                playSound(SoundEvents.FIRECHARGE_USE, 0.65F, 0.75F);
            }
            return InteractionResult.SUCCESS;
        }

        if (held.is(Items.FLINT_AND_STEEL) && getLoadedPassenger() != null && isPrimed()) {
            if (!level().isClientSide() && fire()) {
                held.hurtAndBreak(1, player, hand);
            }
            return InteractionResult.SUCCESS;
        }

        if (held.isEmpty()) {
            boolean sneaking = player.isShiftKeyDown() || player.isSecondaryUseActive();
            if (sneaking) {
                if (isPrimed() && getLoadedPassenger() == null && !player.isPassenger()) {
                    if (!level().isClientSide()) {
                        boolean mounted = player.startRiding(this);
                        if (mounted) entityData.set(LOADED_FIRST, getPassengers().getFirst() == player);
                    }
                    return InteractionResult.SUCCESS;
                }
                return InteractionResult.PASS;
            }

            if (getDriverPassenger() == null && getPassengers().size() < getMaxPassengers() && !player.isPassenger()) {
                if (!level().isClientSide()) {
                    player.startRiding(this);
                }
                return InteractionResult.SUCCESS;
            }

            return InteractionResult.PASS;
        }

        return InteractionResult.PASS;
    }

    /** Called by either the flint-and-steel interaction or the loaded passenger's use key. */
    public boolean fire() {
        Entity passenger = getLoadedPassenger();
        if (level().isClientSide() || passenger == null || !isPrimed() || fireCooldown > 0) return false;

        Vec3 direction = Vec3.directionFromRotation(-getBarrelPitch(), getYRot()).normalize();
        Vec3 muzzle = position().add(0.0, 0.75, 0.0).add(direction.scale(1.45));
        passenger.stopRiding();
        passenger.setInvisible(false);
        passenger.setPos(muzzle.x, muzzle.y, muzzle.z);
        passenger.setDeltaMovement(direction.scale(1.9).add(0.0, 0.15, 0.0));
        passenger.hurtMarked = true;
        passenger.resetFallDistance();

        setPrimed(false);
        fireCooldown = FIRE_COOLDOWN_TICKS;
        ServerLevel serverLevel = (ServerLevel)level();
        serverLevel.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, muzzle.x, muzzle.y, muzzle.z, 10, 0.18, 0.18, 0.18, 0.035);
        serverLevel.sendParticles(ParticleTypes.POOF, muzzle.x, muzzle.y, muzzle.z, 8, 0.12, 0.12, 0.12, 0.08);
        playSound(SoundEvents.GENERIC_EXPLODE.value(), 1.0F, 0.85F + random.nextFloat() * 0.15F);
        return true;
    }

    public Entity getLoadedPassenger() {
        if (getPassengers().isEmpty()) return null;
        if (entityData.get(LOADED_FIRST)) return getPassengers().getFirst();
        return getPassengers().size() > 1 ? getPassengers().get(1) : null;
    }

    public Entity getDriverPassenger() {
        if (getPassengers().isEmpty()) return null;
        if (entityData.get(LOADED_FIRST)) return getPassengers().size() > 1 ? getPassengers().get(1) : null;
        return getPassengers().getFirst();
    }

    public void unload(Player player) {
        if (!level().isClientSide() && getLoadedPassenger() == player) player.stopRiding();
    }

    public boolean isPrimed() { return entityData.get(PRIMED); }
    public void setPrimed(boolean primed) { entityData.set(PRIMED, primed); }
    public float getBarrelPitch() { return entityData.get(BARREL_PITCH); }
    public float getLeftWheelRotation() { return leftWheelRotation; }
    public float getRightWheelRotation() { return rightWheelRotation; }
    private void setBarrelPitch(float pitch) { entityData.set(BARREL_PITCH, pitch); }

    @Override protected double rideHeight(EntityDimensions dimensions) { return 0.3; }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        if (passenger == getLoadedPassenger()) {
            Vec3 barrelOffset = Vec3.directionFromRotation(-getBarrelPitch(), getYRot()).scale(0.65);
            return new Vec3(barrelOffset.x, 0.72 + barrelOffset.y, barrelOffset.z);
        }
        // In this entity/model alignment local +Z renders toward the muzzle/front; local -Z is the rear.
        return new Vec3(0.0, 0.5, -1.35).yRot(-getYRot() * Mth.DEG_TO_RAD);
    }

    @Override
    protected void positionRider(Entity passenger, Entity.MoveFunction moveFunction) {
        super.positionRider(passenger, moveFunction);
        if (passenger == getDriverPassenger()) clampRotation(passenger);
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return passenger instanceof Player && super.canAddPassenger(passenger);
    }

    /** Cannon occupants only mount through explicit interactions; disable vanilla boat auto-boarding scans. */
    @Override
    public boolean hasEnoughSpaceFor(Entity entity) {
        return false;
    }

    @Override
    public @Nullable LivingEntity getControllingPassenger() {
        return getDriverPassenger() instanceof LivingEntity driver ? driver : null;
    }

    @Override
    public void setInput(boolean left, boolean right, boolean up, boolean down) {
        inputLeft = left;
        inputRight = right;
        super.setInput(left, right, up, down);
    }

    @Override
    protected void clampRotation(Entity passenger) {
        passenger.setYBodyRot(getYRot());
        float difference = Mth.wrapDegrees(passenger.getYRot() - getYRot());
        float clamped = Mth.clamp(difference, -45.0F, 45.0F);
        passenger.yRotO += clamped - difference;
        passenger.setYRot(passenger.getYRot() + clamped - difference);
        passenger.setYHeadRot(passenger.getYRot());
    }

    @Override
    protected void removePassenger(Entity passenger) {
        boolean wasLoaded = passenger == getLoadedPassenger();
        Entity loaded = getLoadedPassenger();
        super.removePassenger(passenger);
        if (wasLoaded) {
            passenger.setInvisible(false);
            entityData.set(LOADED_FIRST, false);
        } else if (loaded != null && getPassengers().contains(loaded)) {
            entityData.set(LOADED_FIRST, getPassengers().getFirst() == loaded);
        }
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("Primed", isPrimed());
        output.putFloat("BarrelPitch", getBarrelPitch());
        output.putBoolean("LoadedFirst", entityData.get(LOADED_FIRST));
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        setPrimed(input.getBooleanOr("Primed", false));
        setBarrelPitch(input.getFloatOr("BarrelPitch", 0.0F));
        entityData.set(LOADED_FIRST, input.getBooleanOr("LoadedFirst", false));
    }

    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {}
    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return animationCache; }
}
