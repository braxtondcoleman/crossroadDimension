package com.example.examplemod.settlement;

import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;

/** Reads only saved claim columns. No inventory inspection or chunk loading. */
final class RoomFacilities {
    static boolean storage(BlockState state) { return state.getBlock() instanceof ChestBlock || state.is(Blocks.BARREL); }
    static boolean crafting(BlockState state) { return state.is(Blocks.CRAFTING_TABLE); }
    static boolean fixture(BlockState state) { return storage(state) || crafting(state); }
    static PartnerProgress scan(ServerLevel level, ResidentHomes.Home home) {
        var p=home.partner(); var room=home.room().orElseThrow();
        if (level==null || room.footprint().stream().anyMatch(pos -> !RoomValidator.loaded(level,pos)))
            return new PartnerProgress(p.tier(),p.trader(),p.working(),false,p.space(),p.bed(),p.storage(),p.crafting());
        int space=0; boolean storage=false,crafting=false;
        for(var pos:room.footprint()) {
            var feet=level.getBlockState(pos); var head=level.getBlockState(pos.above());
            storage |= storage(feet) || storage(head); crafting |= crafting(feet) || crafting(head);
            var floor=level.getBlockState(pos.below());
            if (!(feet.getBlock() instanceof BedBlock) && !RoomValidator.hazardous(feet) && !RoomValidator.hazardous(head)
                    && !RoomValidator.hazardous(floor) && floor.isFaceSturdy(level,pos.below(),Direction.UP)
                    && RoomValidator.floorDecorationHeight(level,pos)<=0.125 && head.getCollisionShape(level,pos.above()).isEmpty()) space++;
        }
        return new PartnerProgress(p.tier(),p.trader(),p.working(),true,space,RoomValidator.bedIntact(level,room.bed()),storage,crafting);
    }
}
