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
import static dev.bt.Fauna.*;

@EventBusSubscriber(modid=Bridge.ID,value=Dist.CLIENT)
public final class FaunaClient {
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers e){
        for(var f:Fauna.values())e.registerEntityRenderer(f.type.get(),ctx->new CreatureRenderer<WildMob>(ctx,f.id,f.width));
    }
}
