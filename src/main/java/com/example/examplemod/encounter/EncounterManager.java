package com.example.examplemod.encounter;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import java.util.*;

/** Explicit registration and exact lookups only. No tick loop, world scans, or chunk tickets. */
public final class EncounterManager {
    // Sync the inert marker without neighbor physics or queries into adjacent unloaded chunks.
    private static final int MARKER_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final String BLOCK_OWNER = "crossroaddimension:encounter_owner";
    private static final ThreadLocal<Boolean> OWN_WRITE = ThreadLocal.withInitial(() -> false);
    public static final String DEBUG_TYPE = "crossroaddimension:debug_marker";
    private EncounterManager() {}

    public static UUID create(ServerLevel level, UUID owner, String type, BlockPos center) {
        var data = EncounterSavedData.get(level.getServer());
        var e = new EncounterInstance(UUID.randomUUID(), type, owner, level.dimension().identifier().toString(),
                center, EncounterInstance.State.DORMANT, List.of(), List.of());
        data.put(e);
        return e.id();
    }
    public static void activate(MinecraftServer server, UUID id) {
        var data = EncounterSavedData.get(server);
        data.put(require(data, id).transition(EncounterInstance.State.ACTIVE));
    }
    public static void finish(MinecraftServer server, UUID id, boolean completed) {
        var data = EncounterSavedData.get(server);
        var e = require(data, id);
        if (e.state() != EncounterInstance.State.CLEANUP) {
            e = e.transition(completed ? EncounterInstance.State.COMPLETED : EncounterInstance.State.FAILED);
            data.put(e);
            data.put(e.transition(EncounterInstance.State.CLEANUP));
        }
        cleanup(server, id);
    }
    /** Air or soft foliage placement with a persistent block-entity identity is supported.
     * Save the exact replaced state; never excavate solid terrain as permanent templates may.
     * Future prefabs need their own explicit, replacement-safe cleanup references. */
    public static boolean placeTemporaryBlock(MinecraftServer server, UUID id, BlockPos pos, BlockState state) {
        var data = EncounterSavedData.get(server);
        var e = requireOpen(data, id);
        var level = level(server, e);
        if (level == null || !state.hasBlockEntity() || !level.getWorldBorder().isWithinBounds(pos)
                || level.isOutsideBuildHeight(pos) || level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) == null) return false;
        BlockState original = level.getBlockState(pos);
        if (!canReplaceTemporary(original) || level.getBlockEntity(pos) != null) return false;
        var blocks = new ArrayList<>(e.blocks());
        var ref = new EncounterInstance.OwnedBlock(pos, BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString(), original, false);
        blocks.add(ref);
        data.put(e.ownership(blocks, e.entities())); // Record intent before touching the world.
        if (!level.setBlock(pos, state, MARKER_FLAGS)) {
            blocks.remove(ref); data.put(e.ownership(blocks, e.entities())); return false;
        }
        var blockEntity = level.getBlockEntity(pos);
        if (blockEntity == null) throw new IllegalStateException("Temporary block requires a block entity");
        blockEntity.getPersistentData().putString(BLOCK_OWNER, id.toString());
        blockEntity.setChanged();
        return true;
    }
    // Vanilla replaceability handles vegetation and snow layers; leaves/bamboo need explicit inclusion.
    // Guild template/excavation code has no soft-only predicate and must not be used to erase terrain here.
    static boolean canReplaceTemporary(BlockState state) {
        return !state.hasBlockEntity() && state.getFluidState().isEmpty()
                && (state.isAir() || state.canBeReplaced() || state.is(BlockTags.LEAVES)
                    || state.is(Blocks.BAMBOO) || state.is(Blocks.BAMBOO_SAPLING));
    }
    /** Caller explicitly supplies an encounter-created entity; players can never be owned. */
    public static void registerEntity(MinecraftServer server, UUID id, Entity entity) {
        var data = EncounterSavedData.get(server);
        var e = requireOpen(data, id);
        if (entity instanceof net.minecraft.world.entity.player.Player || entity.level().getServer() != server)
            throw new IllegalArgumentException("Only non-player server entities can be encounter-owned");
        if (data.entityOwner(entity.getUUID()) != null) throw new IllegalArgumentException("Entity already owned");
        var entities = new ArrayList<>(e.entities()); entities.add(entity.getUUID());
        data.put(e.ownership(e.blocks(), entities));
    }
    /** Relinquish BEFORE moving/registering a future recruit elsewhere. Works even if it is unloaded. */
    public static boolean transferEntity(MinecraftServer server, UUID id, UUID entityId) {
        var data = EncounterSavedData.get(server);
        var e = data.find(id);
        if (e == null || !e.entities().contains(entityId)) return false;
        data.put(e.releaseEntity(entityId));
        retireIfEmpty(data, id);
        return true;
    }
    public static UUID startDebug(ServerPlayer player) {
        var server = player.level().getServer();
        if (debugFor(server, player.getUUID()) != null)
            throw new IllegalStateException("Finish your existing test encounter first (pending cleanup may require revisiting its chunk).");
        BlockPos pos = player.blockPosition().relative(player.getDirection(), 2);
        UUID id = create(player.level(), player.getUUID(), DEBUG_TYPE, pos);
        try {
            // A structure block in its inert default mode: no inventory, entity AI, or block ticker.
            if (!placeTemporaryBlock(server, id, pos, Blocks.STRUCTURE_BLOCK.defaultBlockState()))
                throw new IllegalStateException("Test marker needs air or soft foliage in a loaded block two blocks ahead. Move and retry.");
            activate(server, id);
            return id;
        } catch (RuntimeException error) { finish(server, id, false); throw error; }
    }
    public static UUID debugFor(MinecraftServer server, UUID owner) {
        return EncounterSavedData.get(server).all().stream()
                .filter(e -> e.owner().equals(owner) && (e.type().equals(DEBUG_TYPE) || e.type().equals(TanukiEncounter.TYPE))).map(EncounterInstance::id).findFirst().orElse(null);
    }
    static void cleanup(MinecraftServer server, UUID id) {
        var data = EncounterSavedData.get(server);
        var e = data.find(id);
        if (e == null || e.state() != EncounterInstance.State.CLEANUP) return;
        var pending = new ArrayList<EncounterInstance.OwnedBlock>();
        var level = level(server, e);
        for (var block : e.blocks()) {
            var pos = block.position();
            if (level == null || level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) == null) {
                pending.add(block); continue;
            }
            var be = level.getBlockEntity(pos);
            // Replacement, even by the same block type, has no matching ownership token.
            if ((block.ledgerOwned() || be != null && be.getPersistentData().getString(BLOCK_OWNER).orElse("").equals(id.toString()))
                    && BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock()).toString().equals(block.block())) {
                if (!writeOwned(level, pos, block.originalState())) pending.add(block);
            }
        }
        var remaining = new ArrayList<UUID>();
        for (UUID entityId : e.entities()) {
            Entity found = null;
            // Direct UUID lookups across loaded dimensions; never enumerate entities or load chunks.
            for (ServerLevel loadedLevel : server.getAllLevels()) {
                found = loadedLevel.getEntity(entityId);
                if (found != null) break;
            }
            if (found == null) remaining.add(entityId);
            else if (!(found instanceof net.minecraft.world.entity.player.Player)) found.discard();
        }
        data.put(e.ownership(pending, remaining));
        retireIfEmpty(data, id);
    }
    /** Successful external block replacement relinquishes only this exact cell, never neighboring content. */
    public static void blockChanged(ServerLevel level, BlockPos pos, BlockState before, BlockState after) {
        if (OWN_WRITE.get() || before.getBlock() == after.getBlock() || !level.getServer().isSameThread()) return;
        var data = EncounterSavedData.loaded(level.getServer());
        if (data == null) return;
        var id = data.blockOwner(level.dimension().identifier().toString(), pos);
        if (id == null) return;
        var e = data.find(id);
        data.put(e.ownership(e.blocks().stream().filter(b -> !b.position().equals(pos)).toList(), e.entities()));
        retireIfEmpty(data, id);
    }
    private static boolean writeOwned(ServerLevel level, BlockPos pos, BlockState state) {
        boolean previous = OWN_WRITE.get();
        OWN_WRITE.set(true);
        try { return level.setBlock(pos, state, MARKER_FLAGS); }
        finally { OWN_WRITE.set(previous); }
    }
    /** Bounded, preflighted prefab cells. All originals are recorded before the first write. */
    static void placePrefab(ServerLevel level, UUID id, Map<BlockPos, BlockState> plan) {
        var data = EncounterSavedData.get(level.getServer());
        var e = requireOpen(data, id);
        var refs = new ArrayList<>(e.blocks());
        for (var cell : plan.entrySet()) {
            var pos = cell.getKey();
            if (level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) == null
                    || !(e.type().equals(TanukiEncounter.TYPE) ? TanukiEncounter.canAdaptTerrain(level.getBlockState(pos))
                        : canReplaceTemporary(level.getBlockState(pos))) || level.getBlockEntity(pos) != null
                    || level.getBlockState(pos).getDestroySpeed(level, pos) < 0
                    || data.blockOwner(level.dimension().identifier().toString(), pos) != null)
                throw new IllegalStateException("Hamlet site changed; no terrain was overwritten.");
            var original = level.getBlockState(pos);
            if (original != cell.getValue()) refs.add(new EncounterInstance.OwnedBlock(pos,
                    BuiltInRegistries.BLOCK.getKey(cell.getValue().getBlock()).toString(), original, true));
        }
        data.put(e.ownership(refs, e.entities()));
        for (var cell : plan.entrySet()) {
            if (level.getBlockState(cell.getKey()) != cell.getValue() && !writeOwned(level, cell.getKey(), cell.getValue()))
                throw new IllegalStateException("Hamlet placement failed; owned content is being restored.");
        }
    }
    private static void retireIfEmpty(EncounterSavedData data, UUID id) {
        var e = data.find(id);
        if (e != null && e.state() == EncounterInstance.State.CLEANUP && e.blocks().isEmpty() && e.entities().isEmpty()) data.remove(id);
    }
    private static ServerLevel level(MinecraftServer server, EncounterInstance e) {
        return server.getLevel(ResourceKey.create(Registries.DIMENSION, Identifier.parse(e.dimension())));
    }
    private static EncounterInstance require(EncounterSavedData data, UUID id) {
        var e = data.find(id);
        if (e == null) throw new IllegalArgumentException("Unknown encounter: " + id);
        return e;
    }
    private static EncounterInstance requireOpen(EncounterSavedData data, UUID id) {
        var e = require(data, id);
        if (e.state() != EncounterInstance.State.DORMANT && e.state() != EncounterInstance.State.ACTIVE)
            throw new IllegalStateException("Encounter is already ending");
        return e;
    }
}
