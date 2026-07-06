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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.VehicleEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Lightweight cannon vehicle with explicit driver and loaded-player roles. */
public final class CannonEntity extends VehicleEntity implements GeoEntity {
    private static final EntityDataAccessor<Boolean> PRIMED = SynchedEntityData.defineId(CannonEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> BARREL_PITCH = SynchedEntityData.defineId(CannonEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<String> DRIVER_UUID = SynchedEntityData.defineId(CannonEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> LOADED_UUID = SynchedEntityData.defineId(CannonEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> PAYLOAD = SynchedEntityData.defineId(CannonEntity.class, EntityDataSerializers.INT);
    private static final int FIRE_COOLDOWN_TICKS = 30;
    private static final float MAX_SPEED = 0.16F;
    // Model-space CannonHead pivot [0, 12, -2], converted from pixels to entity blocks.
    private static final double BARREL_PIVOT_Y = 12.0 / 16.0;
    private static final double BARREL_PIVOT_Z = 2.0 / 16.0;
    // BarrelSeat is 14 model pixels from the pivot; Muzzle is 21 pixels from it.
    private static final double BARREL_SEAT_RADIUS = 14.0 / 16.0;
    private static final double MUZZLE_RADIUS = 21.0 / 16.0;
    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    private final InterpolationHandler interpolation = new InterpolationHandler(this, 3);
    private int fireCooldown;
    private float leftWheelRotation;
    private float rightWheelRotation;
    private int dismountGraceTicks;
    private boolean allowDismount;
    private boolean loadedJumpWasDown;

    public CannonEntity(EntityType<? extends CannonEntity> type, Level level) {
        super(type, level);
        blocksBuilding = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(PRIMED, false);
        builder.define(BARREL_PITCH, 0.0F);
        builder.define(DRIVER_UUID, "");
        builder.define(LOADED_UUID, "");
        builder.define(PAYLOAD, PayloadType.NONE.ordinal());
    }

    @Override
    public void tick() {
        float oldYaw = getYRot();
        super.tick();

        if (!level().isClientSide()) {
            tickServerMovement();
            if (fireCooldown > 0) fireCooldown--;
            if (dismountGraceTicks > 0) dismountGraceTicks--;
            if (getHurtTime() > 0) setHurtTime(getHurtTime() - 1);
            if (getDamage() > 0.0F) setDamage(Math.max(0.0F, getDamage() - 1.0F));
            tickLoadedPassengerInput();
            tickPassengerExitInput();
            clearStaleRoles();
        } else {
            interpolation.interpolate();
            tickWheelRotation(oldYaw);
        }

        Entity loaded = getLoadedPassenger();
        if (!level().isClientSide() && loaded != null && !loaded.isInvisible()) loaded.setInvisible(true);
    }

    private void tickServerMovement() {
        float acceleration = 0.0F;
        Entity driver = getDriverPassenger();
        if (driver instanceof ServerPlayer player) {
            Input input = player.getLastClientInput();
            if (input.left() != input.right()) setYRot(getYRot() + (input.left() ? -2.2F : 2.2F));
            if (input.forward() != input.backward()) acceleration = input.forward() ? 0.035F : -0.025F;

            float elevation = Mth.clamp(-player.getXRot(), -5.0F, 85.0F);
            if (Math.abs(elevation - getBarrelPitch()) >= 0.25F) setBarrelPitch(elevation);
        }

        Vec3 velocity = getDeltaMovement();
        if (acceleration != 0.0F) {
            velocity = velocity.add(
                    -Mth.sin(getYRot() * Mth.DEG_TO_RAD) * acceleration,
                    0.0,
                    Mth.cos(getYRot() * Mth.DEG_TO_RAD) * acceleration);
        }
        double horizontalSpeed = velocity.horizontalDistance();
        if (horizontalSpeed > MAX_SPEED) {
            double scale = MAX_SPEED / horizontalSpeed;
            velocity = new Vec3(velocity.x * scale, velocity.y, velocity.z * scale);
        }
        if (!isNoGravity()) velocity = velocity.add(0.0, -0.04, 0.0);

        setDeltaMovement(velocity);
        move(MoverType.SELF, velocity);
        Vec3 moved = getDeltaMovement();
        setDeltaMovement(moved.x * (onGround() ? 0.58 : 0.91), onGround() && moved.y < 0.0 ? 0.0 : moved.y * 0.98, moved.z * (onGround() ? 0.58 : 0.91));
    }

    private void tickLoadedPassengerInput() {
        boolean jumpDown = getLoadedPassenger() instanceof ServerPlayer player && player.getLastClientInput().jump();
        if (jumpDown && !loadedJumpWasDown && dismountGraceTicks <= 0 && getLoadedPassenger() instanceof Player player) {
            exitPassenger(player);
        }
        loadedJumpWasDown = jumpDown;
    }

    private void tickPassengerExitInput() {
        if (dismountGraceTicks > 0) return;
        Entity driver = getDriverPassenger();
        if (driver instanceof ServerPlayer player && player.getLastClientInput().shift()) {
            exitPassenger(player);
            return;
        }
        Entity loaded = getLoadedPassenger();
        if (loaded instanceof ServerPlayer player && player.getLastClientInput().shift()) exitPassenger(player);
    }

    private void clearStaleRoles() {
        if (!entityData.get(DRIVER_UUID).isEmpty() && getDriverPassenger() == null) entityData.set(DRIVER_UUID, "");
        if (!entityData.get(LOADED_UUID).isEmpty() && getLoadedPassenger() == null) {
            entityData.set(LOADED_UUID, "");
            if (getPayloadType() == PayloadType.PLAYER) setPayloadType(PayloadType.NONE);
        }
    }

    private void tickWheelRotation(float oldYaw) {
        double dx = getX() - xo;
        double dz = getZ() - zo;
        double forwardX = -Mth.sin(getYRot() * Mth.DEG_TO_RAD);
        double forwardZ = Mth.cos(getYRot() * Mth.DEG_TO_RAD);
        float linearTravel = (float)(dx * forwardX + dz * forwardZ);
        float turnTravel = Mth.wrapDegrees(getYRot() - oldYaw) * Mth.DEG_TO_RAD * 0.7F;
        leftWheelRotation += (linearTravel - turnTravel) / 0.42F;
        rightWheelRotation += (linearTravel + turnTravel) / 0.42F;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        ItemStack held = player.getItemInHand(hand);
        if (held.is(Items.GUNPOWDER)) {
            if (!level().isClientSide() && !isPrimed()) {
                setPrimed(true);
                held.consume(1, player);
                playSound(SoundEvents.FIRECHARGE_USE, 0.65F, 0.75F);
            }
            return InteractionResult.SUCCESS;
        }

        if (held.is(Items.FLINT_AND_STEEL)) {
            if (!level().isClientSide() && isPrimed() && getPayloadType() != PayloadType.NONE && fire(player)) {
                held.hurtAndBreak(1, player, hand);
            }
            return InteractionResult.SUCCESS;
        }

        if (held.is(Items.TNT)) {
            if (!level().isClientSide() && isPrimed() && getPayloadType() == PayloadType.NONE) {
                setPayloadType(PayloadType.TNT);
                held.consume(1, player);
            }
            return InteractionResult.SUCCESS;
        }

        boolean sneaking = player instanceof ServerPlayer serverPlayer
                ? serverPlayer.getLastClientInput().shift()
                : player.isShiftKeyDown() || player.isSecondaryUseActive();
        if (sneaking) {
            if (!isPrimed() || getPayloadType() != PayloadType.NONE
                    || !canAssignRole(player, LOADED_UUID, DRIVER_UUID) || player.isPassenger()
                    || getPassengers().size() >= 2) return InteractionResult.PASS;
            if (!level().isClientSide()) {
                // Ordinary startRiding rejects crouching entities; role checks above make this forced mount safe.
                setPayloadType(PayloadType.PLAYER);
                assignRole(player, LOADED_UUID, DRIVER_UUID);
                boolean mounted = player.startRiding(this, true, true);
                if (!mounted) clearRole(player);
            }
            return InteractionResult.SUCCESS;
        }

        if (canAssignRole(player, DRIVER_UUID, LOADED_UUID) && getPassengers().size() < 2 && !player.isPassenger()) {
            if (!level().isClientSide()) {
                assignRole(player, DRIVER_UUID, LOADED_UUID);
                if (!player.startRiding(this)) clearRole(player);
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    private boolean canAssignRole(Player player, EntityDataAccessor<String> role, EntityDataAccessor<String> otherRole) {
        return entityData.get(role).isEmpty() && !player.getStringUUID().equals(entityData.get(otherRole));
    }

    private void assignRole(Player player, EntityDataAccessor<String> role, EntityDataAccessor<String> otherRole) {
        String uuid = player.getStringUUID();
        if (uuid.equals(entityData.get(otherRole))) {
            throw new IllegalStateException("Cannon passenger cannot be both driver and loaded player: " + uuid);
        }
        entityData.set(role, uuid);
    }

    public boolean fire(@Nullable LivingEntity owner) {
        PayloadType payload = getPayloadType();
        Entity passenger = getLoadedPassenger();
        if (level().isClientSide() || payload == PayloadType.NONE || !isPrimed() || fireCooldown > 0) return false;

        Vec3 direction = Vec3.directionFromRotation(-getBarrelPitch(), getYRot()).normalize();
        Vec3 muzzle = position().add(barrelLocatorOffset(MUZZLE_RADIUS));
        if (payload == PayloadType.PLAYER) {
            if (passenger == null) return false;
            clearRole(passenger);
            passenger.setInvisible(false);
            dismount(passenger);
            passenger.setPos(muzzle.x, muzzle.y, muzzle.z);
            passenger.setDeltaMovement(direction.scale(1.9).add(0.0, 0.15, 0.0));
            passenger.hurtMarked = true;
            passenger.resetFallDistance();
        } else {
            PrimedTnt tnt = new CannonPrimedTnt(level(), muzzle.x, muzzle.y, muzzle.z, owner);
            tnt.setFuse(40);
            tnt.setDeltaMovement(direction.scale(1.35).add(0.0, 0.1, 0.0));
            level().addFreshEntity(tnt);
            setPayloadType(PayloadType.NONE);
        }

        setPrimed(false);
        fireCooldown = FIRE_COOLDOWN_TICKS;
        ServerLevel serverLevel = (ServerLevel)level();
        serverLevel.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, muzzle.x, muzzle.y, muzzle.z, 10, 0.18, 0.18, 0.18, 0.035);
        serverLevel.sendParticles(ParticleTypes.POOF, muzzle.x, muzzle.y, muzzle.z, 8, 0.12, 0.12, 0.12, 0.08);
        playSound(SoundEvents.GENERIC_EXPLODE.value(), 1.0F, 0.85F + random.nextFloat() * 0.15F);
        return true;
    }

    public Entity getLoadedPassenger() {
        return getPayloadType() == PayloadType.PLAYER ? getRolePassenger(entityData.get(LOADED_UUID)) : null;
    }

    public Entity getDriverPassenger() {
        return getRolePassenger(entityData.get(DRIVER_UUID));
    }

    private @Nullable Entity getRolePassenger(String uuid) {
        if (uuid.isEmpty()) return null;
        for (Entity passenger : getPassengers()) {
            if (passenger.getStringUUID().equals(uuid)) return passenger;
        }
        return null;
    }

    /** Converts a CannonHead locator's distance from its pivot into entity-local/world-facing space. */
    private Vec3 barrelLocatorOffset(double radius) {
        double elevation = getBarrelPitch() * Mth.DEG_TO_RAD;
        Vec3 local = new Vec3(
                0.0,
                BARREL_PIVOT_Y + Math.sin(elevation) * radius,
                BARREL_PIVOT_Z + Math.cos(elevation) * radius);
        return local.yRot(-getYRot() * Mth.DEG_TO_RAD);
    }

    public boolean canPassengerDismount() { return allowDismount || isRemoved() || dismountGraceTicks <= 0; }

    public void exitPassenger(Player player) {
        if (level().isClientSide() || player.getVehicle() != this) return;
        Vec3 exit = findSafeExit(player);
        clearRole(player);
        player.setInvisible(false);
        dismount(player);
        player.setPos(exit.x, exit.y, exit.z);
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
    }

    private void clearRole(Entity passenger) {
        String uuid = passenger.getStringUUID();
        if (uuid.equals(entityData.get(DRIVER_UUID))) entityData.set(DRIVER_UUID, "");
        if (uuid.equals(entityData.get(LOADED_UUID))) {
            entityData.set(LOADED_UUID, "");
            if (getPayloadType() == PayloadType.PLAYER) setPayloadType(PayloadType.NONE);
        }
    }

    private Vec3 findSafeExit(Entity passenger) {
        Vec3[] localOffsets = {
                new Vec3(1.5, 0.1, -0.8),
                new Vec3(-1.5, 0.1, -0.8),
                new Vec3(0.0, 0.1, -1.8),
                new Vec3(0.0, 0.1, 1.5)
        };
        for (Vec3 local : localOffsets) {
            Vec3 target = position().add(local.yRot(-getYRot() * Mth.DEG_TO_RAD));
            if (level().noCollision(passenger, passenger.getBoundingBox().move(target.subtract(passenger.position())))) return target;
        }
        return position().add(0.0, getBbHeight() + 0.1, 0.0);
    }

    private void dismount(Entity passenger) {
        allowDismount = true;
        try {
            passenger.stopRiding();
        } finally {
            allowDismount = false;
        }
    }

    public boolean isPrimed() { return entityData.get(PRIMED); }
    public void setPrimed(boolean primed) { entityData.set(PRIMED, primed); }
    public float getBarrelPitch() { return entityData.get(BARREL_PITCH); }
    public float getLeftWheelRotation() { return leftWheelRotation; }
    public float getRightWheelRotation() { return rightWheelRotation; }
    private void setBarrelPitch(float pitch) { entityData.set(BARREL_PITCH, pitch); }
    private PayloadType getPayloadType() { return PayloadType.fromId(entityData.get(PAYLOAD)); }
    private void setPayloadType(PayloadType payload) { entityData.set(PAYLOAD, payload.ordinal()); }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        if (passenger == getLoadedPassenger()) {
            return barrelLocatorOffset(BARREL_SEAT_RADIUS);
        }
        return new Vec3(0.0, 0.5, -1.35).yRot(-getYRot() * Mth.DEG_TO_RAD);
    }

    @Override
    protected void positionRider(Entity passenger, Entity.MoveFunction moveFunction) {
        super.positionRider(passenger, moveFunction);
        if (passenger == getDriverPassenger()) clampDriverRotation(passenger);
    }

    private void clampDriverRotation(Entity passenger) {
        passenger.setYBodyRot(getYRot());
        float difference = Mth.wrapDegrees(passenger.getYRot() - getYRot());
        float clamped = Mth.clamp(difference, -45.0F, 45.0F);
        passenger.yRotO += clamped - difference;
        passenger.setYRot(passenger.getYRot() + clamped - difference);
        passenger.setYHeadRot(passenger.getYRot());
    }

    @Override protected boolean canAddPassenger(Entity passenger) { return passenger instanceof Player && getPassengers().size() < 2; }
    @Override public @Nullable LivingEntity getControllingPassenger() { return getDriverPassenger() instanceof LivingEntity driver ? driver : null; }
    @Override public InterpolationHandler getInterpolation() { return interpolation; }
    @Override protected boolean isLocalClientAuthoritative() { return false; }
    @Override public boolean isClientAuthoritative() { return false; }
    @Override public boolean isPickable() { return true; }
    @Override public boolean isPushable() { return true; }
    @Override public boolean canBeCollidedWith(@Nullable Entity other) { return true; }
    @Override public ItemStack getPickResult() { return new ItemStack(getDropItem()); }

    @Override
    protected void addPassenger(Entity passenger) {
        super.addPassenger(passenger);
        dismountGraceTicks = 10;
    }

    @Override protected net.minecraft.world.item.Item getDropItem() { return CrossroadDimension.CANNON_ITEM.get(); }

    @Override
    protected void removePassenger(Entity passenger) {
        boolean wasLoaded = passenger.getStringUUID().equals(entityData.get(LOADED_UUID));
        boolean wasDriver = passenger.getStringUUID().equals(entityData.get(DRIVER_UUID));
        super.removePassenger(passenger);
        if (wasLoaded) {
            passenger.setInvisible(false);
            entityData.set(LOADED_UUID, "");
            if (getPayloadType() == PayloadType.PLAYER) setPayloadType(PayloadType.NONE);
        }
        if (wasDriver) entityData.set(DRIVER_UUID, "");
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        return findSafeExit(passenger);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.putBoolean("Primed", isPrimed());
        output.putFloat("BarrelPitch", getBarrelPitch());
        output.putString("DriverUUID", entityData.get(DRIVER_UUID));
        output.putString("LoadedUUID", entityData.get(LOADED_UUID));
        output.putInt("Payload", entityData.get(PAYLOAD));
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        setPrimed(input.getBooleanOr("Primed", false));
        setBarrelPitch(input.getFloatOr("BarrelPitch", 0.0F));
        entityData.set(DRIVER_UUID, input.getStringOr("DriverUUID", ""));
        entityData.set(LOADED_UUID, input.getStringOr("LoadedUUID", ""));
        int payload = input.getIntOr("Payload", entityData.get(LOADED_UUID).isEmpty()
                ? PayloadType.NONE.ordinal() : PayloadType.PLAYER.ordinal());
        entityData.set(PAYLOAD, PayloadType.fromId(payload).ordinal());
    }

    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {}
    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return animationCache; }

    private enum PayloadType {
        NONE,
        PLAYER,
        TNT;

        private static PayloadType fromId(int id) {
            return id >= 0 && id < values().length ? values()[id] : NONE;
        }
    }

    /** Vanilla TNT with entity damage and knockback, but no block destruction. */
    private static final class CannonPrimedTnt extends PrimedTnt {
        private CannonPrimedTnt(Level level, double x, double y, double z, @Nullable LivingEntity owner) {
            super(level, x, y, z, owner);
        }

        @Override
        protected void explode() {
            if (level() instanceof ServerLevel level && level.getGameRules().get(GameRules.TNT_EXPLODES)) {
                level.explode(this, getX(), getY(0.0625), getZ(), 4.0F, false, Level.ExplosionInteraction.NONE);
            }
        }
    }
}
