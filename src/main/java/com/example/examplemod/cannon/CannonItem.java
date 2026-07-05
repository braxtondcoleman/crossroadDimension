package com.example.examplemod.cannon;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.BoatItem;
import net.minecraft.world.item.Item;

/** Places a cannon using vanilla's well-tested boat placement and collision checks. */
public final class CannonItem extends BoatItem {
    public CannonItem(EntityType<CannonEntity> entityType, Item.Properties properties) {
        super(entityType, properties);
    }
}
