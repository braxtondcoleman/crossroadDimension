package com.example.examplemod.settlement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/** Persistent readiness and earned capability; facilities are a bounded, refreshable snapshot. */
public record PartnerProgress(int tier, int trader, boolean working, boolean checked, int space,
                              boolean bed, boolean storage, boolean crafting) {
    public static final PartnerProgress INITIAL = new PartnerProgress(1,1,false,false,0,false,false,false);
    public static final Codec<PartnerProgress> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.intRange(1,100).optionalFieldOf("tier",1).forGetter(PartnerProgress::tier),
            Codec.intRange(1,2).optionalFieldOf("trader",1).forGetter(PartnerProgress::trader),
            Codec.BOOL.optionalFieldOf("working",false).forGetter(PartnerProgress::working),
            Codec.BOOL.optionalFieldOf("checked",false).forGetter(PartnerProgress::checked),
            Codec.INT.optionalFieldOf("space",0).forGetter(PartnerProgress::space),
            Codec.BOOL.optionalFieldOf("bed",false).forGetter(PartnerProgress::bed),
            Codec.BOOL.optionalFieldOf("storage",false).forGetter(PartnerProgress::storage),
            Codec.BOOL.optionalFieldOf("crafting",false).forGetter(PartnerProgress::crafting)
    ).apply(i,PartnerProgress::new));
    public PartnerProgress tier(int value) { return new PartnerProgress(value,trader,working,checked,space,bed,storage,crafting); }
    public PartnerProgress project(boolean value,int service) { return new PartnerProgress(tier,service,value,checked,space,bed,storage,crafting); }
}
