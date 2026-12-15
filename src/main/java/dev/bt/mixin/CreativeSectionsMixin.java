package dev.bt.mixin;

import dev.bt.CreativeGroup;
import dev.bt.CreativeSidebar;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.item.CreativeModeTab;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(value=CreativeModeInventoryScreen.class, remap=false)
abstract class CreativeSectionsMixin {
    @Shadow private static CreativeModeTab selectedTab;
    @Shadow private float scrollOffs;
    @Unique private CreativeGroup bt$current=CreativeGroup.ALL;

    @Inject(method={"selectTab","refreshCurrentTabContents"},at=@At("TAIL"),remap=false)
    private void bt$restore(CallbackInfo ci){
        if(CreativeSidebar.active(selectedTab) && bt$current!=null && bt$current!=CreativeGroup.ALL) {
            scrollOffs=0;
            CreativeSidebar.apply((CreativeModeInventoryScreen)(Object)this,selectedTab,bt$current);
        }
    }

    @Inject(method="extractBackground",at=@At("TAIL"),remap=false)
    private void bt$draw(GuiGraphicsExtractor graphics,int x,int y,float delta,CallbackInfo ci) {
        if(!CreativeSidebar.active(selectedTab)) return;
        var screen=(CreativeModeInventoryScreen)(Object)this;
        CreativeSidebar.draw(graphics,screen.getGuiLeft(),screen.getGuiTop(),x,y,bt$current);
    }

    @Inject(method="mouseClicked",at=@At("HEAD"),cancellable=true,remap=false)
    private void bt$select(net.minecraft.client.input.MouseButtonEvent event,boolean twice,CallbackInfoReturnable<Boolean> ci) {
        double x=event.x(),y=event.y();int button=event.button();
        if(!CreativeSidebar.active(selectedTab)) return;
        var screen=(CreativeModeInventoryScreen)(Object)this;
        var group=CreativeSidebar.hit(screen.getGuiLeft(),screen.getGuiTop(),x,y);
        if(group==null) return;
        if(button==0){
            bt$current=group;
            scrollOffs=0;
            CreativeSidebar.apply(screen,selectedTab,group);
        }
        ci.setReturnValue(true);
    }
}
