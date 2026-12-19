package dev.bt;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.HolderLookup;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

final class HeraldData extends SavedData {
    final CompoundTag records;
    HeraldData(CompoundTag data){ records=data; }
    static final Factory<HeraldData> FACTORY=new Factory<>(()->new HeraldData(new CompoundTag()),(tag,r)->new HeraldData(tag),null);
    static HeraldData of(ServerLevel level){
        return level.getServer().overworld().getDataStorage().computeIfAbsent(FACTORY,"botanic_thaumaturge_heralds");
    }
    public CompoundTag save(CompoundTag tag,HolderLookup.Provider lookup){return tag.merge(records);}
    static Herald.Kind kind(CompoundTag t){
        for(var k:Herald.Kind.values()) if(k.name().equals(t.getString("HeraldKind")))return k;
        return Herald.Kind.CRYSTAL;
    }
}
