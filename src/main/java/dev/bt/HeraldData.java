package dev.bt;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.HolderLookup;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

final class HeraldData extends SavedData {
    final CompoundTag records;
    HeraldData(CompoundTag data){ records=data; }
    static final net.minecraft.world.level.saveddata.SavedDataType<HeraldData> FACTORY=new net.minecraft.world.level.saveddata.SavedDataType<>(Meteor.id("heralds"),()->new HeraldData(new CompoundTag()),CompoundTag.CODEC.xmap(HeraldData::new,v->v.records));
    static HeraldData of(ServerLevel level){
        return level.getServer().overworld().getDataStorage().computeIfAbsent(FACTORY);
    }
    public CompoundTag save(CompoundTag tag,HolderLookup.Provider lookup){return tag.merge(records);}
    static Herald.Kind kind(CompoundTag t){
        for(var k:Herald.Kind.values()) if(k.name().equals(t.getStringOr("HeraldKind","")))return k;
        return Herald.Kind.CRYSTAL;
    }
}
