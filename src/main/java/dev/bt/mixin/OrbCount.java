package dev.bt.mixin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
@Mixin(net.minecraft.world.entity.ExperienceOrb.class)
public interface OrbCount {
    @Accessor("count") int bt$count();
    @Accessor("count") void bt$count(int count);
}
