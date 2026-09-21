package com.example.examplemod.encounter;

import com.example.examplemod.CrossroadDimension;
import com.example.examplemod.tanuki.TanukiEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorList;
import java.util.*;

/** One debug-only pair of rigid bamboo huts with bounded, reversible terrain adaptation. */
public final class TanukiEncounter {
    public static final String TYPE = "crossroaddimension:tanuki_bamboo_hamlet";
    private static final Identifier HUT = Identifier.fromNamespaceAndPath(CrossroadDimension.MODID, "tanuki_village/house_4");
    private static final ResourceKey<StructureProcessorList> PROCESSORS = ResourceKey.create(Registries.PROCESSOR_LIST,
            Identifier.fromNamespaceAndPath(CrossroadDimension.MODID, "tanuki_village"));
    private static final int[] SEARCH_RADII = {10, 20, 30, 40}; // Eight sites/ring; footprint stays within 45 blocks.
    private static final int MAX_FOLIAGE_DEPTH = 48;
    private static final int MAX_HEIGHT_SPREAD = 6;
    private static final int MAX_FILL = 4;
    private static final int MAX_CUT = 3;
    private record Site(BlockPos origin, Map<BlockPos, BlockState> plan) {}
    private TanukiEncounter() {}

    public static UUID start(ServerPlayer player) {
        ServerLevel level = player.level();
        var server = level.getServer();
        if (!level.getBiome(player.blockPosition()).is(Biomes.BAMBOO_JUNGLE))
            throw new IllegalStateException("The Tanuki encounter requires minecraft:bamboo_jungle.");
        if (EncounterManager.debugFor(server, player.getUUID()) != null)
            throw new IllegalStateException("Finish your existing encounter first (revisit any pending cleanup chunks).");
        var template = level.getStructureManager().get(HUT)
                .orElseThrow(() -> new IllegalStateException("Missing Tanuki house_4 template."));
        var size = template.getSize();
        if (size.getX() != 7 || size.getY() != 4 || size.getZ() != 7)
            throw new IllegalStateException("Expected the existing 7x4x7 house_4 template; refusing an unexpected footprint.");
        // Read the existing palette once. Embedded entities are deliberately not placed: we register explicit Tanuki below.
        CompoundTag tag = template.save(new CompoundTag());
        var palette = tag.getListOrEmpty("palette");
        var relative = new LinkedHashMap<BlockPos, BlockState>();
        var templateBlocks = new ArrayList<StructureTemplate.StructureBlockInfo>();
        for (var entry : tag.getListOrEmpty("blocks").compoundStream().toList()) {
            var xyz = entry.getListOrEmpty("pos");
            var pos = new BlockPos(xyz.getIntOr(0, 0), xyz.getIntOr(1, 0), xyz.getIntOr(2, 0));
            var state = NbtUtils.readBlockState(level.registryAccess().lookupOrThrow(Registries.BLOCK),
                    palette.getCompoundOrEmpty(entry.getIntOr("state", 0)));
            templateBlocks.add(new StructureTemplate.StructureBlockInfo(pos, state, entry.getCompound("nbt").orElse(null)));
            // No usable containers (and hence no risk of removing player deposits), jigsaw recursion, or marker blocks.
            if (state.hasBlockEntity() || state.is(Blocks.STRUCTURE_VOID)) state = Blocks.AIR.defaultBlockState();
            if (pos.getX() < 0 || pos.getX() >= 7 || pos.getY() < 0 || pos.getY() >= 4 || pos.getZ() < 0 || pos.getZ() >= 7
                    || !state.getFluidState().isEmpty()) throw new IllegalStateException("Unexpected Tanuki hut palette or bounds.");
            relative.put(pos, state);
        }
        if (relative.size() != 196) throw new IllegalStateException("Incomplete Tanuki hut palette.");
        var sites = new ArrayList<Site>();
        search:
        for (int radius : SEARCH_RADII) {
            for (int direction = 0; direction < 8; direction++) {
                double angle = direction * Math.PI / 4;
                var corner = player.blockPosition().offset((int)Math.round(Math.cos(angle) * radius) - 3, 0,
                        (int)Math.round(Math.sin(angle) * radius) - 3);
                // Keep footprints separate even when their independently sampled elevations differ.
                if (sites.stream().anyMatch(site -> Math.abs(site.origin().getX() - corner.getX()) < 8
                        && Math.abs(site.origin().getZ() - corner.getZ()) < 8)) continue;
                var site = fitTerrain(level, corner, relative);
                if (site != null) sites.add(site);
                if (sites.size() == 2) break search;
            }
        }
        if (sites.size() != 2)
            throw new IllegalStateException("No two safe Tanuki sites found in loaded terrain within 45 blocks. Water, cliffs, trunks, or structures may block placement. No blocks changed.");
        var origins = sites.stream().map(Site::origin).toList();
        var plan = new LinkedHashMap<BlockPos, BlockState>();
        var settings = new StructurePlaceSettings();
        level.registryAccess().lookupOrThrow(Registries.PROCESSOR_LIST).get(PROCESSORS)
                .orElseThrow(() -> new IllegalStateException("Missing Tanuki village processor list."))
                .value().list().forEach(settings::addProcessor);
        for (var site : sites) {
            var processedPlan = new LinkedHashMap<>(site.plan());
            // Preserve terrain supports, but snapshot/place only the actual processor output for template cells.
            relative.keySet().forEach(pos -> processedPlan.remove(site.origin().offset(pos)));
            for (var block : StructureTemplate.processBlockInfos(level, site.origin(), site.origin(), settings, templateBlocks, template)) {
                if (!relative.containsKey(block.pos().subtract(site.origin())) || !block.state().getFluidState().isEmpty())
                    throw new IllegalStateException("Tanuki processor output exceeds the safe template footprint.");
                var state = block.state();
                // Preserve the existing encounter policy for containers and template markers.
                if (state.hasBlockEntity() || state.is(Blocks.STRUCTURE_VOID)) state = Blocks.AIR.defaultBlockState();
                processedPlan.put(block.pos(), state);
            }
            plan.putAll(processedPlan);
        }
        UUID id = EncounterManager.create(level, player.getUUID(), TYPE, origins.getFirst());
        try {
            EncounterManager.placePrefab(level, id, plan);
            for (var origin : origins) {
                var tanuki = CrossroadDimension.TANUKI.get().create(level, EntitySpawnReason.STRUCTURE);
                if (tanuki == null) throw new IllegalStateException("Could not create encounter Tanuki.");
                tanuki.setForm(TanukiEntity.TanukiForm.VILLAGER);
                tanuki.setMagicalTanuki(true);
                tanuki.setPersistenceRequired();
                tanuki.setPos(origin.getX() + 2.5, origin.getY(), origin.getZ() + 3.5);
                EncounterManager.registerEntity(server, id, tanuki);
                if (!level.addFreshEntity(tanuki)) {
                    EncounterManager.transferEntity(server, id, tanuki.getUUID());
                    throw new IllegalStateException("Could not spawn encounter Tanuki.");
                }
            }
            EncounterManager.activate(server, id);
            return id;
        } catch (RuntimeException error) {
            EncounterManager.finish(server, id, false);
            throw error;
        }
    }
    /** Small explicit natural-earth allowlist; crafted blocks, trunks, falling blocks and containers are excluded.
     * Vanilla BlockState cannot distinguish player-placed dirt from generated dirt; all allowed edits are snapshotted. */
    static boolean canAdaptTerrain(BlockState state) {
        return EncounterManager.canReplaceTemporary(state) || !state.hasBlockEntity() && state.getFluidState().isEmpty()
                && (state.is(Blocks.DIRT) || state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.COARSE_DIRT)
                    || state.is(Blocks.ROOTED_DIRT) || state.is(Blocks.PODZOL) || state.is(Blocks.MUD)
                    || state.is(Blocks.CLAY) || state.is(Blocks.STONE) || state.is(Blocks.ANDESITE)
                    || state.is(Blocks.DIORITE) || state.is(Blocks.GRANITE));
    }
    private static Site fitTerrain(ServerLevel level, BlockPos corner, Map<BlockPos, BlockState> relative) {
        var min = corner.offset(-1, 0, -1); var max = corner.offset(7, 0, 7);
        if (!level.getWorldBorder().isWithinBounds(min) || !level.getWorldBorder().isWithinBounds(max)) return null;
        for (int x = min.getX() >> 4; x <= max.getX() >> 4; x++)
            for (int z = min.getZ() >> 4; z <= max.getZ() >> 4; z++)
                if (level.getChunkSource().getChunkNow(x, z) == null) return null;

        int[] surfaces = new int[49];
        int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
        for (int x = 0; x < 7; x++) for (int z = 0; z < 7; z++) {
            int surface = surface(level, corner.getX() + x, corner.getZ() + z);
            if (surface == Integer.MIN_VALUE) return null;
            surfaces[x * 7 + z] = surface;
            low = Math.min(low, surface); high = Math.max(high, surface);
            if (high - low > MAX_HEIGHT_SPREAD) return null;
        }
        int[] sorted = surfaces.clone(); Arrays.sort(sorted);
        int baseY = sorted[sorted.length / 2];
        if (baseY - low > MAX_FILL || high - baseY > MAX_CUT) return null;
        var origin = new BlockPos(corner.getX(), baseY, corner.getZ());
        int bottom = Math.min(low, baseY - 1);
        if (level.isOutsideBuildHeight(origin.atY(bottom)) || level.isOutsideBuildHeight(origin.above(4))) return null;
        var volume = new AABB(origin.getX(), bottom, origin.getZ(), origin.getX()+7, baseY+4, origin.getZ()+7);
        if (!level.getEntities(null, volume).isEmpty()) return null;

        var plan = new LinkedHashMap<BlockPos, BlockState>();
        for (int x = 0; x < 7; x++) for (int z = 0; z < 7; z++) {
            // Stable natural earth avoids grass-spread/decay relinquishing foundation ownership while active.
            // Also snapshot the top support layer so shade under the hut cannot permanently kill existing grass.
            for (int y = Math.min(surfaces[x * 7 + z], baseY - 1); y < baseY; y++)
                plan.put(new BlockPos(origin.getX()+x, y, origin.getZ()+z), Blocks.COARSE_DIRT.defaultBlockState());
        }
        relative.forEach((pos, state) -> plan.put(origin.offset(pos), state));
        var data = EncounterSavedData.get(level.getServer());
        for (var pos : plan.keySet()) {
            var state = level.getBlockState(pos);
            if (!canAdaptTerrain(state) || level.getBlockEntity(pos) != null || state.getDestroySpeed(level, pos) < 0
                    || data.blockOwner(level.dimension().identifier().toString(), pos) != null) return null;
            // Refuse an exposed fluid boundary rather than drain a pond or invite a flood into the hut.
            for (Direction direction : Direction.values()) {
                var neighbor = pos.relative(direction);
                if (!plan.containsKey(neighbor) && !level.getBlockState(neighbor).getFluidState().isEmpty()) return null;
            }
        }
        return new Site(origin, plan);
    }
    private static int surface(ServerLevel level, int x, int z) {
        // Cached heightmap lookup in an already-loaded chunk, then a capped foliage-only descent.
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
        for (int depth = 0; depth < MAX_FOLIAGE_DEPTH; depth++) {
            var pos = new BlockPos(x, top - depth, z);
            if (level.isOutsideBuildHeight(pos)) return Integer.MIN_VALUE;
            var state = level.getBlockState(pos);
            if (!state.getFluidState().isEmpty() || state.hasBlockEntity() || level.getBlockEntity(pos) != null) return Integer.MIN_VALUE;
            if (EncounterManager.canReplaceTemporary(state)) continue;
            return canAdaptTerrain(state) && state.isFaceSturdy(level, pos, Direction.UP) ? pos.getY() + 1 : Integer.MIN_VALUE;
        }
        return Integer.MIN_VALUE;
    }
}
