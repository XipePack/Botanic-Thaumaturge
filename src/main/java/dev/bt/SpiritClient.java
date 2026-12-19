package dev.bt;

import java.util.*;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import static dev.bt.Spirits.*;

@EventBusSubscriber(modid=Bridge.ID,value=Dist.CLIENT)
public final class SpiritClient {
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers e){
        for(var f:Spirits.values()){
            if(f==MITE||f==EYE) e.registerEntityRenderer((net.minecraft.world.entity.EntityType<Menace>)f.type.get(),ctx->new CreatureRenderer<Menace>(ctx,f.id,f.w));
            else e.registerEntityRenderer((net.minecraft.world.entity.EntityType<Familiar>)f.type.get(),ctx->new CreatureRenderer<Familiar>(ctx,f.id,f.w));
        }
    }
}
