package dev.bt.mixin;
import dev.bt.LivingSmelter;
import com.leclowndu93150.thaumaturge.client.render.blockentity.AdvancedAlchemicalFurnaceRenderer;
import com.leclowndu93150.thaumaturge.content.essentia.advancedfurnace.BlockEntityAdvancedAlchemicalFurnace;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.*;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(value=AdvancedAlchemicalFurnaceRenderer.class,remap=false)
abstract class AlloyRendererMixin {
    @Shadow @Final private static RenderType BASE,BASE_HOT,TANK,TANK_FILLED,TANK_TRIM;
    @Unique private static RenderType bt$alloy(String name){
        return RenderType.entityCutout(ResourceLocation.fromNamespaceAndPath("botanic_thaumaturge","textures/block/living_"+name+".png"));
    }
    @ModifyVariable(method="renderMesh",at=@At("HEAD"),argsOnly=true,ordinal=0)
    private static MultiBufferSource bt$recolor(MultiBufferSource original,boolean hot,boolean full,PoseStack pose,
                                               MultiBufferSource source,int light,BlockEntityAdvancedAlchemicalFurnace furnace){
        if(furnace==null || !furnace.getBlockState().getOptionalValue(LivingSmelter.PLATED).orElse(false))return original;
        return type->original.getBuffer(type==BASE?bt$alloy("advanced_alchemical_furnace"):
            type==BASE_HOT?bt$alloy("advanced_alchemical_furnace_on"):
            type==TANK?bt$alloy("advanced_alchemical_furnace_tank"):
            type==TANK_FILLED?bt$alloy("advanced_alchemical_furnace_tank_on"):
            type==TANK_TRIM?bt$alloy("metal_thaumium"):type);
    }
}
