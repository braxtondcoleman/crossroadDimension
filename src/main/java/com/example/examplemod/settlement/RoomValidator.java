package com.example.examplemod.settlement;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import java.util.*;

/** One bounded floor-plane flood fill, with vertical clearance/enclosure checks. Never changes blocks. */
public final class RoomValidator {
    public static final int MIN_USABLE_AREA = 16, MAX_FLOOR_CELLS = 64, MAX_INTERIOR_CELLS = 256;
    public static final int MAX_RADIUS = 10, MIN_HEADROOM = 2, MAX_CEILING_HEIGHT = 5, MOVE_DELAY_TICKS = 60;
    private RoomValidator() {}
    public static boolean loaded(ServerLevel level, BlockPos pos) { return level.getChunkSource().getChunkNow(pos.getX()>>4,pos.getZ()>>4) != null; }
    public static BlockPos bedHead(ServerLevel level, BlockPos pos) {
        if (!loaded(level,pos)) throw new IllegalStateException("The bed chunk is not loaded.");
        var state=level.getBlockState(pos);
        if (!(state.getBlock() instanceof BedBlock)) throw new IllegalStateException("Use the token on a bed.");
        BlockPos head=state.getValue(BedBlock.PART)==BedPart.HEAD ? pos : pos.relative(state.getValue(BedBlock.FACING));
        if (!bedIntact(level,head)) throw new IllegalStateException("The complete bed must be loaded and intact.");
        return head;
    }
    public static boolean bedIntact(ServerLevel level, BlockPos head) {
        if (!loaded(level,head)) return false;
        var state=level.getBlockState(head);
        if (!(state.getBlock() instanceof BedBlock) || state.getValue(BedBlock.PART)!=BedPart.HEAD) return false;
        var foot=head.relative(state.getValue(BedBlock.FACING).getOpposite());
        if (!loaded(level,foot)) return false;
        var other=level.getBlockState(foot);
        return other.is(state.getBlock()) && other.getValue(BedBlock.PART)==BedPart.FOOT && other.getValue(BedBlock.FACING)==state.getValue(BedBlock.FACING);
    }
    static boolean hazardous(BlockState state) {
        return !state.getFluidState().isEmpty() || state.is(BlockTags.FIRE) || state.is(Blocks.CACTUS)
                || state.is(Blocks.MAGMA_BLOCK) || state.is(Blocks.SWEET_BERRY_BUSH) || state.getBlock() instanceof CampfireBlock;
    }
    static double floorDecorationHeight(ServerLevel level,BlockPos pos) {
        var shape=level.getBlockState(pos).getCollisionShape(level,pos);
        return shape.isEmpty() ? 0 : shape.max(Direction.Axis.Y);
    }
    private static BlockState read(ServerLevel level,BlockPos pos) {
        if (!loaded(level,pos)) throw new IllegalStateException("The room reaches unloaded chunks. Move closer and try again.");
        if (level.isOutsideBuildHeight(pos) || !level.getWorldBorder().isWithinBounds(pos)) throw new IllegalStateException("The room reaches the world boundary.");
        return level.getBlockState(pos);
    }
    public static ResidentHomes.Room validate(ServerLevel level,BlockPos bed) {
        bed=bedHead(level,bed);
        Set<BlockPos> visited=new HashSet<>(), footprint=new LinkedHashSet<>();
        ArrayDeque<BlockPos> queue=new ArrayDeque<>(); queue.add(bed);
        int usable=0, volume=0;
        while (!queue.isEmpty()) {
            var pos=queue.removeFirst(); if (!visited.add(pos)) continue;
            var feet=read(level,pos); var head=read(level,pos.above());
            if (hazardous(feet) || hazardous(head)) throw new IllegalStateException("The room contains water, fire, or another hazard.");
            boolean isBed=feet.getBlock() instanceof BedBlock;
            boolean fixture=RoomFacilities.fixture(feet) && head.getCollisionShape(level,pos.above()).isEmpty();
            if (feet.getBlock() instanceof DoorBlock || head.getBlock() instanceof DoorBlock) continue;
            if (!isBed && !fixture && (floorDecorationHeight(level,pos)>0.125 || !head.getCollisionShape(level,pos.above()).isEmpty())) continue;
            if (Math.abs(pos.getX()-bed.getX())>MAX_RADIUS || Math.abs(pos.getZ()-bed.getZ())>MAX_RADIUS)
                throw new IllegalStateException("Room opens outdoors or exceeds the bounded room radius. Add walls/doors.");
            var floor=read(level,pos.below());
            if (hazardous(floor) || !floor.isFaceSturdy(level,pos.below(),Direction.UP))
                throw new IllegalStateException("Room has an unsafe floor or an opening into a drop.");
            int roof=1;
            while (roof<=MAX_CEILING_HEIGHT) {
                var above=read(level,pos.above(roof));
                if (hazardous(above)) throw new IllegalStateException("Unsafe room headroom.");
                if (!above.getCollisionShape(level,pos.above(roof)).isEmpty()) break;
                roof++;
            }
            if (roof>MAX_CEILING_HEIGHT) throw new IllegalStateException("Room is open to the sky or the ceiling is too high (maximum 5 interior blocks).");
            if (roof<MIN_HEADROOM) throw new IllegalStateException("Room needs at least two blocks of headroom; three is recommended.");
            footprint.add(pos.immutable()); volume+=roof;
            if (footprint.size()>MAX_FLOOR_CELLS || volume>MAX_INTERIOR_CELLS)
                throw new IllegalStateException("Room is too large or not enclosed (maximum 64 floor positions / 256 interior cells).");
            if (!isBed && !fixture) usable++;
            if (fixture) continue; // Claim furniture reached from the interior; never traverse a furniture wall.
            for (Direction direction:Direction.Plane.HORIZONTAL) queue.add(pos.relative(direction));
        }
        if (usable<MIN_USABLE_AREA) throw new IllegalStateException("Room is too small: " + usable + " usable floor positions; need at least " + MIN_USABLE_AREA + " (excluding beds/furniture).");
        return new ResidentHomes.Room(level.dimension().identifier().toString(),bed,List.copyOf(footprint),usable,true);
    }
}
