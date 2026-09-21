package com.example.examplemod.encounter;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import java.util.List;
import java.util.UUID;

/** Immutable persisted ownership ledger, not an unloaded-world simulation. */
public record EncounterInstance(UUID id, String type, UUID owner, String dimension, BlockPos center,
                                State state, List<OwnedBlock> blocks, List<UUID> entities) {
    public enum State { DORMANT, ACTIVE, COMPLETED, FAILED, CLEANUP }
    static final Codec<UUID> UUID_CODEC = Codec.STRING.xmap(UUID::fromString, UUID::toString);
    public record OwnedBlock(BlockPos position, String block, BlockState originalState, boolean ledgerOwned) {
        public static final Codec<OwnedBlock> CODEC = RecordCodecBuilder.create(i -> i.group(
                BlockPos.CODEC.fieldOf("position").forGetter(OwnedBlock::position),
                Codec.STRING.fieldOf("block").forGetter(OwnedBlock::block),
                // Existing markers were air-only; preserve their cleanup behavior on old saves.
                BlockState.CODEC.optionalFieldOf("original_state", Blocks.AIR.defaultBlockState()).forGetter(OwnedBlock::originalState),
                Codec.BOOL.optionalFieldOf("ledger_owned", false).forGetter(OwnedBlock::ledgerOwned)
        ).apply(i, OwnedBlock::new));
        public OwnedBlock { position = position.immutable(); }
    }
    public static final Codec<EncounterInstance> CODEC = RecordCodecBuilder.create(i -> i.group(
            UUID_CODEC.fieldOf("id").forGetter(EncounterInstance::id),
            Codec.STRING.fieldOf("type").forGetter(EncounterInstance::type),
            UUID_CODEC.fieldOf("owner").forGetter(EncounterInstance::owner),
            Codec.STRING.fieldOf("dimension").forGetter(EncounterInstance::dimension),
            BlockPos.CODEC.fieldOf("center").forGetter(EncounterInstance::center),
            Codec.STRING.xmap(State::valueOf, State::name).fieldOf("state").forGetter(EncounterInstance::state),
            OwnedBlock.CODEC.listOf().optionalFieldOf("blocks", List.of()).forGetter(EncounterInstance::blocks),
            UUID_CODEC.listOf().optionalFieldOf("entities", List.of()).forGetter(EncounterInstance::entities)
    ).apply(i, EncounterInstance::new));
    public EncounterInstance {
        center = center.immutable();
        blocks = List.copyOf(blocks);
        entities = List.copyOf(entities);
    }
    public EncounterInstance transition(State next) {
        boolean valid = switch (state) {
            case DORMANT -> next == State.ACTIVE || next == State.FAILED;
            case ACTIVE -> next == State.COMPLETED || next == State.FAILED;
            case COMPLETED, FAILED -> next == State.CLEANUP;
            case CLEANUP -> false;
        };
        if (!valid) throw new IllegalStateException("Invalid encounter transition: " + state + " -> " + next);
        return new EncounterInstance(id, type, owner, dimension, center, next, blocks, entities);
    }
    EncounterInstance ownership(List<OwnedBlock> newBlocks, List<UUID> newEntities) {
        return new EncounterInstance(id, type, owner, dimension, center, state, newBlocks, newEntities);
    }
    EncounterInstance releaseEntity(UUID entityId) {
        return ownership(blocks, entities.stream().filter(id -> !id.equals(entityId)).toList());
    }
    EncounterInstance recover() {
        return switch (state) {
            case DORMANT, ACTIVE -> transition(State.FAILED).transition(State.CLEANUP);
            case COMPLETED, FAILED -> transition(State.CLEANUP);
            case CLEANUP -> this;
        };
    }
}
