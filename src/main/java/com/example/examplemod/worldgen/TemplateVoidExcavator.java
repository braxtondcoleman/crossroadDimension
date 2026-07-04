package com.example.examplemod.worldgen;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/**
 * Consumes authored Structure Void cells as excavation markers before template placement.
 * Supports both explicit palette entries and the omitted-cell representation produced by
 * Minecraft's structure save format.
 */
public final class TemplateVoidExcavator {
    private TemplateVoidExcavator() {}

    public static void excavate(ServerLevel level, StructureTemplate template, BlockPos origin, StructurePlaceSettings settings) {
        Set<BlockPos> represented = new HashSet<>();
        Set<BlockPos> excavation = new HashSet<>();

        for (Block block : BuiltInRegistries.BLOCK) {
            for (StructureTemplate.StructureBlockInfo info : template.filterBlocks(origin, settings, block)) {
                BlockPos pos = info.pos().immutable();
                represented.add(pos);
                if (block == Blocks.STRUCTURE_VOID) excavation.add(pos);
            }
        }

        // Structure Void cells are normally omitted from the serialized palette entirely.
        BoundingBox bounds = template.getBoundingBox(settings, origin);
        for (BlockPos pos : BlockPos.betweenClosed(
                new BlockPos(bounds.minX(), bounds.minY(), bounds.minZ()),
                new BlockPos(bounds.maxX(), bounds.maxY(), bounds.maxZ()))) {
            if (!represented.contains(pos)) excavation.add(pos.immutable());
        }

        excavation.forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2));
    }
}
