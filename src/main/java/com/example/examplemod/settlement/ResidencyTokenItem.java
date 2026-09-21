package com.example.examplemod.settlement;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.InteractionResult;
import net.minecraft.server.level.ServerPlayer;
public final class ResidencyTokenItem extends Item {
    public ResidencyTokenItem(Properties properties){super(properties);}
    @Override public InteractionResult useOn(UseOnContext context){
        if(context.getPlayer() instanceof ServerPlayer player) ResidentHomeService.assign(player,context.getItemInHand(),context.getClickedPos());
        return InteractionResult.SUCCESS;
    }
}
