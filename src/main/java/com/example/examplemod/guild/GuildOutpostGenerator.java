package com.example.examplemod.guild;

import com.example.examplemod.CrossroadDimension;
import com.example.examplemod.worldgen.TemplateVoidExcavator;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.StructureTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.AbstractBannerBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorList;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Places one independent Guild camp beside each completed village structure start. */
public final class GuildOutpostGenerator {
    private static final Identifier TEMPLATE_ID = Identifier.fromNamespaceAndPath(CrossroadDimension.MODID, "quartermaster_outpost");
    private static final ResourceKey<StructureProcessorList> PROCESSORS = ResourceKey.create(
            Registries.PROCESSOR_LIST, Identifier.fromNamespaceAndPath(CrossroadDimension.MODID, "quartermaster_outpost"));
    private static final int MIN_EDGE_DISTANCE = 25;
    private static final int MAX_EDGE_DISTANCE = 60;
    private static final int VILLAGE_CLEARANCE = 8;
    private static final int PLACEMENT_DELAY_TICKS = 40;
    private static final int MAX_HEIGHT_DELTA = 2;
    /** The supplied template's camp floor is authored at local Y=4; local Y=0..2 is the basement. */
    private static final int TEMPLATE_GROUND_Y = 4;

    private record PendingVillage(ServerLevel level, StructureStart start, String key, long readyAt) {}
    private record Placement(BlockPos origin, Rotation rotation, BoundingBox bounds, int groundY) {}

    private final Queue<PendingVillage> pending = new ArrayDeque<>();
    private final Set<String> queued = new HashSet<>();

    @SubscribeEvent
    public void chunkLoaded(ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        var structures = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
        for (Map.Entry<Structure, StructureStart> entry : event.getChunk().getAllStarts().entrySet()) {
            StructureStart start = entry.getValue();
            Holder<Structure> holder = structures.wrapAsHolder(entry.getKey());
            if (!start.isValid() || !holder.is(StructureTags.VILLAGE)) continue;

            String key = villageKey(level, start);
            GuildOutpostSavedData saved = savedData(level);
            if (!saved.contains(key) && queued.add(key)) {
                pending.add(new PendingVillage(level, start, key, level.getGameTime() + PLACEMENT_DELAY_TICKS));
            }
        }
    }

    @SubscribeEvent
    public void serverTick(ServerTickEvent.Post event) {
        PendingVillage village = pending.peek();
        if (village == null || village.readyAt() > village.level().getGameTime()) return;
        pending.remove();
        queued.remove(village.key());

        if (savedData(village.level()).contains(village.key())) return;
        generateCompanionOutpost(village);
    }

    private void generateCompanionOutpost(PendingVillage village) {
        ServerLevel level = village.level();
        StructureTemplate template = level.getStructureManager().getOrCreate(TEMPLATE_ID);
        Optional<Placement> placement = findPlacement(level, village.start().getBoundingBox(), template,
                RandomSource.create(level.getSeed() ^ village.start().getChunkPos().pack()));
        if (placement.isEmpty()) {
            CrossroadDimension.LOGGER.warn("No safe Guild Outpost site found beside village {}", village.key());
            return;
        }

        Placement site = placement.get();
        StructurePlaceSettings settings = settings(level, site.rotation());
        List<StructureTemplate.StructureBlockInfo> deskMarkers = template.filterBlocks(site.origin(), settings, Blocks.PINK_WOOL);
        TemplateVoidExcavator.excavate(level, template, site.origin(), settings);
        if (!template.placeInWorld(level, site.origin(), site.origin(), settings,
                RandomSource.create(level.getSeed() ^ site.origin().asLong()), 2)) {
            CrossroadDimension.LOGGER.warn("Guild Outpost template placement failed beside village {}", village.key());
            return;
        }

        BlockPos desk = deskMarkers.stream().map(StructureTemplate.StructureBlockInfo::pos)
                .filter(pos -> level.getBlockState(pos).is(CrossroadDimension.CONTRACT_DESK.get())).findFirst().orElse(null);
        if (desk == null) {
            CrossroadDimension.LOGGER.error("Guild Outpost processor did not replace the Contract Desk marker at {}", site.origin());
            return;
        }

        stabilizeSupportedBlocks(level, site);
        addFoundationSupports(level, site);
        spawnQuartermaster(level, desk);
        savedData(level).add(village.key());
        CrossroadDimension.LOGGER.info("Generated Guild Outpost at {} beside village {}", site.origin(), village.key());
    }

    private Optional<Placement> findPlacement(ServerLevel level, BoundingBox village, StructureTemplate template, RandomSource random) {
        double villageCenterX = (village.minX() + village.maxX()) * 0.5;
        double villageCenterZ = (village.minZ() + village.maxZ()) * 0.5;
        Rotation[] rotations = Rotation.values();
        double angleOffset = random.nextDouble() * Math.PI * 2.0;

        // Evenly cover the perimeter, with small deterministic jitter, so every side gets a fair attempt.
        for (int attempt = 0; attempt < 64; attempt++) {
            double angle = angleOffset + attempt * (Math.PI * 2.0 / 64.0) + (random.nextDouble() - 0.5) * 0.08;
            double dx = Math.cos(angle);
            double dz = Math.sin(angle);
            double halfWidth = (village.maxX() - village.minX() + 1) * 0.5;
            double halfDepth = (village.maxZ() - village.minZ() + 1) * 0.5;
            double edgeRadius = Math.min(halfWidth / Math.max(Math.abs(dx), 0.001), halfDepth / Math.max(Math.abs(dz), 0.001));
            int separation = MIN_EDGE_DISTANCE + random.nextInt(MAX_EDGE_DISTANCE - MIN_EDGE_DISTANCE + 1);
            int centerX = (int)Math.round(villageCenterX + dx * (edgeRadius + separation));
            int centerZ = (int)Math.round(villageCenterZ + dz * (edgeRadius + separation));
            Rotation rotation = rotations[random.nextInt(rotations.length)];

            StructurePlaceSettings probeSettings = new StructurePlaceSettings().setRotation(rotation);
            BoundingBox zeroBounds = template.getBoundingBox(probeSettings, BlockPos.ZERO);
            int originX = centerX - Math.floorDiv(zeroBounds.minX() + zeroBounds.maxX(), 2);
            int originZ = centerZ - Math.floorDiv(zeroBounds.minZ() + zeroBounds.maxZ(), 2);
            BoundingBox horizontal = template.getBoundingBox(probeSettings, new BlockPos(originX, 0, originZ));
            OptionalInt ground = suitableGround(level, horizontal);
            if (ground.isEmpty()) continue;

            BlockPos origin = new BlockPos(originX, ground.getAsInt() - TEMPLATE_GROUND_Y, originZ);
            BoundingBox bounds = template.getBoundingBox(probeSettings, origin);
            if (bounds.inflatedBy(VILLAGE_CLEARANCE, 0, VILLAGE_CLEARANCE).intersects(village)) continue;
            return Optional.of(new Placement(origin, rotation, bounds, ground.getAsInt()));
        }
        return Optional.empty();
    }

    private OptionalInt suitableGround(ServerLevel level, BoundingBox footprint) {
        List<Integer> heights = new ArrayList<>();
        int stepX = Math.max(2, (footprint.maxX() - footprint.minX()) / 4);
        int stepZ = Math.max(2, (footprint.maxZ() - footprint.minZ()) / 4);
        for (int x = footprint.minX(); x <= footprint.maxX(); x += stepX) {
            for (int z = footprint.minZ(); z <= footprint.maxZ(); z += stepZ) {
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                BlockPos ground = new BlockPos(x, y - 1, z);
                if (!level.getFluidState(ground).isEmpty() || !level.getFluidState(ground.above()).isEmpty()) return OptionalInt.empty();
                if (level.getBlockState(ground).isAir()) return OptionalInt.empty();
                heights.add(y);
            }
        }
        if (heights.isEmpty()) return OptionalInt.empty();
        int min = Collections.min(heights), max = Collections.max(heights);
        if (max - min > MAX_HEIGHT_DELTA) return OptionalInt.empty();
        return OptionalInt.of((int)Math.round(heights.stream().mapToInt(Integer::intValue).average().orElseThrow()));
    }

    private StructurePlaceSettings settings(ServerLevel level, Rotation rotation) {
        StructurePlaceSettings settings = new StructurePlaceSettings().setRotation(rotation);
        level.registryAccess().lookupOrThrow(Registries.PROCESSOR_LIST).get(PROCESSORS)
                .orElseThrow(() -> new IllegalStateException("Missing Guild Outpost processor list"))
                .value().list().forEach(settings::addProcessor);
        // Authored air preserves terrain. Structure Void cells were consumed as excavation markers before placement.
        settings.addProcessor(BlockIgnoreProcessor.STRUCTURE_AND_AIR);
        return settings;
    }

    private void stabilizeSupportedBlocks(ServerLevel level, Placement site) {
        for (BlockPos pos : BlockPos.betweenClosed(
                new BlockPos(site.bounds().minX(), site.origin().getY(), site.bounds().minZ()),
                new BlockPos(site.bounds().maxX(), site.bounds().maxY(), site.bounds().maxZ()))) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof AbstractBannerBlock && !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), net.minecraft.core.Direction.UP)) {
                level.setBlock(pos.below(), Blocks.OAK_LOG.defaultBlockState(), 2);
            } else if (state.getBlock() instanceof DoorBlock && state.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER
                    && !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), net.minecraft.core.Direction.UP)) {
                level.setBlock(pos.below(), Blocks.OAK_PLANKS.defaultBlockState(), 2);
            }
        }
    }

    private void addFoundationSupports(ServerLevel level, Placement site) {
        int y = site.groundY();
        for (int x = site.bounds().minX(); x <= site.bounds().maxX(); x++) {
            for (int z = site.bounds().minZ(); z <= site.bounds().maxZ(); z++) {
                BlockPos surface = new BlockPos(x, y, z);
                if (level.getBlockState(surface).isAir() || !level.getBlockState(surface.below()).isAir()) continue;
                BlockPos support = surface.below();
                int remaining = TEMPLATE_GROUND_Y + MAX_HEIGHT_DELTA + 2;
                while (remaining-- > 0 && level.getBlockState(support).isAir()) {
                    level.setBlock(support, Blocks.OAK_LOG.defaultBlockState(), 2);
                    support = support.below();
                }
            }
        }
    }


    private void spawnQuartermaster(ServerLevel level, BlockPos desk) {
        if (level.getEntitiesOfClass(QuartermasterEntity.class, new AABB(desk).inflate(16)).stream()
                .anyMatch(quartermaster -> quartermaster.isAssignedTo(desk))) return;
        QuartermasterEntity quartermaster = CrossroadDimension.QUARTERMASTER.get().create(level, EntitySpawnReason.STRUCTURE);
        if (quartermaster != null) {
            BlockPos spawn = findSpawnPosition(level, desk);
            quartermaster.assignToDesk(desk);
            quartermaster.setPos(spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5);
            quartermaster.setYRot(level.getRandom().nextFloat() * 360.0F);
            level.addFreshEntity(quartermaster);
        }
    }

    private BlockPos findSpawnPosition(ServerLevel level, BlockPos desk) {
        for (int radius = 1; radius <= 4; radius++) {
            for (int x = -radius; x <= radius; x++) {
                for (int z = -radius; z <= radius; z++) {
                    BlockPos candidate = desk.offset(x, 0, z);
                    if (level.getBlockState(candidate).isAir() && level.getBlockState(candidate.above()).isAir()
                            && !level.getBlockState(candidate.below()).isAir()
                            && level.getFluidState(candidate).isEmpty()) return candidate;
                }
            }
        }
        return desk.above();
    }

    private GuildOutpostSavedData savedData(ServerLevel level) {
        return level.getServer().getDataStorage().computeIfAbsent(GuildOutpostSavedData.TYPE);
    }

    private String villageKey(ServerLevel level, StructureStart start) {
        return level.dimension().identifier() + ":" + start.getChunkPos().pack();
    }
}
