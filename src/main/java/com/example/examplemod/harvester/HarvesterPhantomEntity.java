package com.example.examplemod.harvester;

import java.util.EnumSet;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A rare phantom that carries its assigned insomniac upward before dropping them. */
public final class HarvesterPhantomEntity extends Phantom {
    private static final double TARGET_SEARCH_RANGE = 64.0;
    private static final double IDLE_PATROL_RADIUS = 10.0;
    private static final int MIN_CIRCLE_TICKS = 2 * 20;
    private static final int MAX_CIRCLE_TICKS = 4 * 20;
    private static final int MAX_SWOOP_TICKS = 10 * 20;
    private static final int REGRAB_COOLDOWN_TICKS = 30 * 20;
    private static final float IDLE_PATROL_SPEED = 0.55F;
    private static final float CIRCLE_SPEED = 0.80F;
    private static final float SWOOP_SPEED = 1.50F;
    private static final float CARRY_UPWARD_SPEED = 1.00F;
    private static final double MIN_DROP_HEIGHT = 16.0;
    private static final double MAX_DROP_HEIGHT = 24.0;
    private static final double MAX_CARRY_HEIGHT_ABOVE_TERRAIN = 28.0;

    private Vec3 moveTargetPoint = Vec3.ZERO;
    private @Nullable UUID assignedTargetUuid;
    private @Nullable UUID regrabTargetUuid;
    private State state = State.IDLE_PATROL;
    private BlockPos anchorPoint = BlockPos.ZERO;
    private double carryCeiling;
    private double desiredDropClearance = 12.0;
    private int stateTicks;
    private int regrabCooldownTicks;
    private float orbitAngle;
    private boolean allowPassengerDismount;
    private boolean destinationInitialized;

    public HarvesterPhantomEntity(EntityType<? extends Phantom> type, Level level) {
        super(type, level);
        this.xpReward = 10;
        this.moveControl = new HarvesterMoveControl(this);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new HarvesterBehaviorGoal());
        targetSelector.addGoal(1, new HarvesterPlayerTargetGoal());
    }

    public void assignTo(ServerPlayer player) {
        initializeTarget(player);
    }

    public boolean isAssignedTo(UUID playerUuid) {
        return playerUuid.equals(assignedTargetUuid);
    }

    public boolean isCarrying(Entity passenger) {
        return state == State.CARRY && passenger.getVehicle() == this && hasPassenger(passenger);
    }

    public boolean canPassengerDismount(Entity passenger) {
        return allowPassengerDismount || isRemoved() || !passenger.isAlive() || !isCarrying(passenger);
    }

    /** Releases an unavailable player and returns this harvester to patrol. */
    public void handlePlayerUnavailable(Entity player) {
        if (!isAssignedTo(player.getUUID())) return;
        clearTargetAssignment();
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (regrabCooldownTicks > 0) regrabCooldownTicks--;

        if (assignedTargetUuid == null) {
            if (state != State.IDLE_PATROL || !destinationInitialized) enterIdlePatrol();
            return;
        }

        ServerPlayer assigned = getAssignedPlayer(level);
        if (!isValidAttackTarget(assigned)) {
            clearTargetAssignment();
            return;
        }
        if (getTarget() != assigned) setTarget(assigned);
        if (state == State.CARRY && !isCarrying(assigned)) {
            beginCircle(assigned);
            return;
        }
        if (!destinationInitialized || state == State.IDLE_PATROL) beginCircle(assigned);
    }

    private @Nullable ServerPlayer getAssignedPlayer(ServerLevel level) {
        if (assignedTargetUuid == null) return null;
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(assignedTargetUuid);
        return player != null && player.level() == level ? player : null;
    }

    private boolean initializeTarget(ServerPlayer player) {
        if (!isValidAttackTarget(player)) return false;
        if (player.getUUID().equals(assignedTargetUuid) && getTarget() == player) return true;
        setTarget(player);
        if (getTarget() != player) return false;
        assignedTargetUuid = player.getUUID();
        beginCircle(player);
        return true;
    }

    private boolean isValidAttackTarget(@Nullable ServerPlayer player) {
        return player != null
                && player.level() == level()
                && player.isAlive()
                && !player.isSpectator()
                && !player.isCreative()
                && distanceToSqr(player) <= TARGET_SEARCH_RANGE * TARGET_SEARCH_RANGE
                && !isPlayerAlreadyGrabbed(player);
    }

    private boolean isPlayerAlreadyGrabbed(ServerPlayer player) {
        return player.getVehicle() instanceof HarvesterPhantomEntity harvester && harvester != this;
    }

    private void clearTargetAssignment() {
        if (state == State.CARRY || !getPassengers().isEmpty()) releasePassenger();
        assignedTargetUuid = null;
        setTarget(null);
        enterIdlePatrol();
    }

    private void enterIdlePatrol() {
        state = State.IDLE_PATROL;
        stateTicks = 0;
        anchorPoint = blockPosition();
        updateIdlePatrolDestination();
    }

    private void updateIdlePatrolDestination() {
        stateTicks = Mth.nextInt(random, 40, 90);
        for (int attempt = 0; attempt < 8; attempt++) {
            double angle = random.nextDouble() * Mth.TWO_PI;
            double radius = 3.0 + random.nextDouble() * (IDLE_PATROL_RADIUS - 3.0);
            Vec3 candidate = Vec3.atCenterOf(anchorPoint).add(
                    Mth.cos((float)angle) * radius,
                    -2.0 + random.nextDouble() * 5.0,
                    Mth.sin((float)angle) * radius);
            if (level().noCollision(this, getBoundingBox().move(candidate.subtract(position())))) {
                moveTargetPoint = candidate;
                destinationInitialized = true;
                return;
            }
        }
        moveTargetPoint = position();
        destinationInitialized = true;
    }

    private void beginCircle(LivingEntity target) {
        state = State.CIRCLE;
        stateTicks = Mth.nextInt(random, MIN_CIRCLE_TICKS, MAX_CIRCLE_TICKS);
        anchorPoint = target.blockPosition().above(Mth.nextInt(random, 14, 20));
        orbitAngle = random.nextFloat() * Mth.TWO_PI;
        selectCirclePoint(8.0F + random.nextFloat() * 5.0F);
    }

    private void beginSwoop() {
        state = State.SWOOP;
        stateTicks = MAX_SWOOP_TICKS;
    }

    private void beginCarry(ServerPlayer player) {
        if (regrabCooldownTicks > 0 && player.getUUID().equals(regrabTargetUuid)) {
            beginCircle(player);
            return;
        }
        if (!getPassengers().isEmpty() || player.isPassenger()) {
            beginCircle(player);
            return;
        }

        // Force mounting only after the guards above; this intentionally bypasses crouching rejection.
        if (!player.startRiding(this, true, true)) {
            beginCircle(player);
            return;
        }

        state = State.CARRY;
        stateTicks = 0;
        desiredDropClearance = Mth.nextDouble(random, MIN_DROP_HEIGHT, MAX_DROP_HEIGHT);
        anchorPoint = blockPosition();
        orbitAngle = random.nextFloat() * Mth.TWO_PI;
        setDeltaMovement(getDeltaMovement().multiply(0.25, 0.0, 0.25));
        updateTerrainAwareCeiling();
    }

    private void tickCircle(LivingEntity target) {
        if (--stateTicks <= 0) {
            beginSwoop();
            return;
        }
        if (tickCount % 12 == 0 || reachedMoveTarget()) {
            anchorPoint = target.blockPosition().above(Mth.clamp(anchorPoint.getY() - target.blockPosition().getY(), 14, 20));
            selectCirclePoint(8.0F + random.nextFloat() * 5.0F);
        }
    }

    private void selectCirclePoint(float radius) {
        orbitAngle += Mth.DEG_TO_RAD * 18.0F;
        moveTargetPoint = Vec3.atCenterOf(anchorPoint).add(
                radius * Mth.cos(orbitAngle),
                -2.0 + random.nextDouble() * 4.0,
                radius * Mth.sin(orbitAngle));
        destinationInitialized = true;
    }

    private void tickSwoop(ServerPlayer target) {
        moveTargetPoint = new Vec3(target.getX(), target.getY(0.55), target.getZ());
        if (getBoundingBox().inflate(0.3).intersects(target.getBoundingBox())) {
            beginCarry(target);
        } else if (--stateTicks <= 0 || horizontalCollision) {
            beginCircle(target);
        }
    }

    private void tickCarry(ServerPlayer player) {
        if (!isCarrying(player)) {
            releasePassenger();
            return;
        }

        updateTerrainAwareCeiling();
        double clearance = player.getY() - terrainSurfaceY(player.getX(), player.getZ());
        if (clearance > MAX_CARRY_HEIGHT_ABOVE_TERRAIN) {
            // Stay attached and return over the grab anchor. Dropping immediately here would preserve
            // the very cliff-height fall this safety check is intended to avoid.
            moveTargetPoint = new Vec3(anchorPoint.getX() + 0.5, getY(), anchorPoint.getZ() + 0.5);
            return;
        }
        if (player.getY() >= carryCeiling - 0.35) {
            releasePassenger();
            return;
        }

        orbitAngle += Mth.DEG_TO_RAD * 4.0F;
        double nextY = Math.min(carryCeiling + 0.8, getY() + 5.0);
        double nextX = anchorPoint.getX() + 0.5 + 3.5 * Mth.cos(orbitAngle);
        double nextZ = anchorPoint.getZ() + 0.5 + 3.5 * Mth.sin(orbitAngle);
        if (nextY - 0.8 - terrainSurfaceY(nextX, nextZ) > MAX_CARRY_HEIGHT_ABOVE_TERRAIN) {
            nextX = anchorPoint.getX() + 0.5;
            nextZ = anchorPoint.getZ() + 0.5;
        }
        double nextSurfaceY = terrainSurfaceY(nextX, nextZ);
        double nextPlayerCeiling = clampBelowOverheadObstruction(
                nextSurfaceY + desiredDropClearance, nextX, nextZ);
        nextY = Math.min(nextY, nextPlayerCeiling + 0.8);
        moveTargetPoint = new Vec3(
                nextX,
                nextY,
                nextZ);
    }

    private void tickCooldown(ServerPlayer target) {
        if (regrabCooldownTicks <= 0) {
            beginCircle(target);
            return;
        }
        anchorPoint = target.blockPosition().above(Mth.nextInt(random, 14, 20));
        if (tickCount % 12 == 0 || reachedMoveTarget()) selectCirclePoint(9.0F);
    }

    private void tickIdlePatrol() {
        if (--stateTicks <= 0 || reachedMoveTarget() || horizontalCollision) updateIdlePatrolDestination();
    }

    private void updateTerrainAwareCeiling() {
        double surfaceY = terrainSurfaceY(getX(), getZ());
        double adjustedClearance = Mth.clamp(desiredDropClearance, MIN_DROP_HEIGHT, MAX_CARRY_HEIGHT_ABOVE_TERRAIN);
        carryCeiling = clampBelowOverheadObstruction(surfaceY + adjustedClearance, getX(), getZ());
    }

    private double clampBelowOverheadObstruction(double desiredPlayerY, double checkX, double checkZ) {
        int x = Mth.floor(checkX);
        int z = Mth.floor(checkZ);
        int firstCheckY = Mth.floor(getY() + getBbHeight());
        int lastCheckY = Mth.ceil(desiredPlayerY + 1.4);
        for (int y = firstCheckY; y <= lastCheckY; y++) {
            BlockPos pos = new BlockPos(x, y, z);
            if (!level().getBlockState(pos).getCollisionShape(level(), pos).isEmpty()) {
                return Math.min(desiredPlayerY, y - 1.4);
            }
        }
        return desiredPlayerY;
    }

    private double terrainSurfaceY(double x, double z) {
        return level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
    }

    private boolean reachedMoveTarget() {
        return moveTargetPoint.distanceToSqr(position()) < 4.0;
    }

    private void releasePassenger() {
        Entity passenger = getFirstPassenger();
        if (passenger != null) {
            UUID releasedUuid = passenger.getUUID();
            allowPassengerDismount = true;
            try {
                passenger.stopRiding();
            } finally {
                allowPassengerDismount = false;
            }
            passenger.setDeltaMovement(getDeltaMovement().multiply(0.25, 0.0, 0.25));
            passenger.hurtMarked = true;
            regrabTargetUuid = releasedUuid;
            regrabCooldownTicks = REGRAB_COOLDOWN_TICKS;
        }

        if (state == State.CARRY) {
            state = State.COOLDOWN;
            stateTicks = 0;
            if (regrabCooldownTicks <= 0) regrabCooldownTicks = REGRAB_COOLDOWN_TICKS;
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        boolean hurt = super.hurtServer(level, source, damage);
        if (hurt && state == State.CARRY) releasePassenger();
        return hurt;
    }

    @Override
    public void remove(RemovalReason reason) {
        if (state == State.CARRY || !getPassengers().isEmpty()) releasePassenger();
        super.remove(reason);
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        return new Vec3(0.0, -0.8, 0.0);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        if (assignedTargetUuid != null) output.putString("HarvesterTarget", assignedTargetUuid.toString());
        if (regrabTargetUuid != null) output.putString("HarvesterRegrabTarget", regrabTargetUuid.toString());
        output.putString("HarvesterState", state.name());
        output.store("HarvesterAnchor", BlockPos.CODEC, anchorPoint);
        output.putDouble("HarvesterCarryCeiling", carryCeiling);
        output.putInt("HarvesterRegrabCooldown", regrabCooldownTicks);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        assignedTargetUuid = readUuid(input, "HarvesterTarget");
        regrabTargetUuid = readUuid(input, "HarvesterRegrabTarget");
        try {
            state = State.valueOf(input.getStringOr("HarvesterState", State.IDLE_PATROL.name()));
        } catch (IllegalArgumentException ignored) {
            state = State.IDLE_PATROL;
        }
        anchorPoint = input.read("HarvesterAnchor", BlockPos.CODEC).orElse(blockPosition());
        carryCeiling = input.getDoubleOr("HarvesterCarryCeiling", getY());
        desiredDropClearance = 12.0;
        stateTicks = MIN_CIRCLE_TICKS;
        regrabCooldownTicks = input.getIntOr("HarvesterRegrabCooldown", 0);
        destinationInitialized = false;
        moveTargetPoint = Vec3.ZERO;
        setTarget(null);
        if (state == State.CARRY && getPassengers().isEmpty()) state = State.CIRCLE;
    }

    private static @Nullable UUID readUuid(ValueInput input, String key) {
        String value = input.getStringOr(key, "");
        if (value.isEmpty()) return null;
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private final class HarvesterBehaviorGoal extends Goal {
        private HarvesterBehaviorGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return !isRemoved();
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public void tick() {
            if (state == State.IDLE_PATROL) {
                tickIdlePatrol();
                return;
            }
            if (!(getTarget() instanceof ServerPlayer target)) {
                enterIdlePatrol();
                return;
            }
            switch (state) {
                case IDLE_PATROL -> tickIdlePatrol();
                case CIRCLE -> tickCircle(target);
                case SWOOP -> tickSwoop(target);
                case CARRY -> tickCarry(target);
                case COOLDOWN -> tickCooldown(target);
            }
        }
    }

    private final class HarvesterPlayerTargetGoal extends Goal {
        private final TargetingConditions targeting = TargetingConditions.forCombat().range(TARGET_SEARCH_RANGE);
        private @Nullable ServerPlayer candidate;
        private int nextScanTick;

        private HarvesterPlayerTargetGoal() {
            setFlags(EnumSet.of(Flag.TARGET));
        }

        @Override
        public boolean canUse() {
            ServerLevel serverLevel = (ServerLevel)level();
            if (assignedTargetUuid != null && isValidAttackTarget(getAssignedPlayer(serverLevel))) return false;
            if (nextScanTick-- > 0) return false;
            nextScanTick = reducedTickDelay(20);

            candidate = null;
            double nearestDistance = TARGET_SEARCH_RANGE * TARGET_SEARCH_RANGE;
            for (ServerPlayer player : serverLevel.players()) {
                double distance = distanceToSqr(player);
                if (distance <= nearestDistance && isValidAttackTarget(player)
                        && targeting.test(serverLevel, HarvesterPhantomEntity.this, player)) {
                    candidate = player;
                    nearestDistance = distance;
                }
            }
            return candidate != null;
        }

        @Override
        public boolean canContinueToUse() {
            return false;
        }

        @Override
        public void start() {
            if (candidate != null) initializeTarget(candidate);
            candidate = null;
        }
    }

    private static final class HarvesterMoveControl extends MoveControl {
        private final HarvesterPhantomEntity phantom;
        private float speed = 0.1F;

        private HarvesterMoveControl(HarvesterPhantomEntity phantom) {
            super(phantom);
            this.phantom = phantom;
        }

        @Override
        public void tick() {
            if (!phantom.destinationInitialized) return;
            if (phantom.horizontalCollision) {
                phantom.setYRot(phantom.getYRot() + 180.0F);
                speed = 0.1F;
            }

            Vec3 delta = phantom.moveTargetPoint.subtract(phantom.position());
            double horizontalDistance = delta.horizontalDistance();
            if (horizontalDistance < 1.0E-5) {
                float verticalSpeed = phantom.getPhaseSpeed() * 0.55F;
                double desiredY = Mth.clamp(delta.y, -verticalSpeed, verticalSpeed);
                Vec3 movement = phantom.getDeltaMovement();
                phantom.setDeltaMovement(
                        movement.x * 0.8,
                        Mth.lerp(0.25, movement.y, desiredY),
                        movement.z * 0.8);
                return;
            }

            double horizontalScale = 1.0 - Math.abs(delta.y * 0.7) / horizontalDistance;
            double dx = delta.x * horizontalScale;
            double dz = delta.z * horizontalScale;
            horizontalDistance = Math.sqrt(dx * dx + dz * dz);
            double distance = Math.sqrt(dx * dx + delta.y * delta.y + dz * dz);
            if (horizontalDistance < 1.0E-5 || distance < 1.0E-5) return;

            float previousYaw = phantom.getYRot();
            float desiredYaw = (float)(Mth.atan2(dz, dx) * Mth.RAD_TO_DEG);
            phantom.setYRot(Mth.approachDegrees(Mth.wrapDegrees(phantom.getYRot() + 90.0F), desiredYaw, 4.0F) - 90.0F);
            phantom.yBodyRot = phantom.getYRot();
            float phaseSpeed = phantom.getPhaseSpeed();
            float turnDifference = Mth.degreesDifferenceAbs(previousYaw, phantom.getYRot());
            float desiredSpeed = turnDifference < 8.0F ? phaseSpeed : phaseSpeed * 0.65F;
            float acceleration = switch (phantom.state) {
                case SWOOP -> 0.14F;
                case CARRY -> 0.1F;
                default -> 0.045F;
            };
            speed = Mth.approach(speed, desiredSpeed, acceleration);

            float pitch = (float)(-(Mth.atan2(-delta.y, horizontalDistance) * Mth.RAD_TO_DEG));
            phantom.setXRot(pitch);
            float movementYaw = phantom.getYRot() + 90.0F;
            Vec3 desiredMovement = new Vec3(
                    speed * Mth.cos(movementYaw * Mth.DEG_TO_RAD) * Math.abs(dx / distance),
                    speed * Mth.sin(pitch * Mth.DEG_TO_RAD) * Math.abs(delta.y / distance),
                    speed * Mth.sin(movementYaw * Mth.DEG_TO_RAD) * Math.abs(dz / distance));
            Vec3 movement = phantom.getDeltaMovement();
            phantom.setDeltaMovement(movement.add(desiredMovement.subtract(movement).scale(0.2)));
        }
    }

    private float getPhaseSpeed() {
        return switch (state) {
            case IDLE_PATROL -> IDLE_PATROL_SPEED;
            case CIRCLE, COOLDOWN -> CIRCLE_SPEED;
            case SWOOP -> SWOOP_SPEED;
            case CARRY -> CARRY_UPWARD_SPEED;
        };
    }

    private enum State {
        IDLE_PATROL,
        CIRCLE,
        SWOOP,
        CARRY,
        COOLDOWN
    }
}
