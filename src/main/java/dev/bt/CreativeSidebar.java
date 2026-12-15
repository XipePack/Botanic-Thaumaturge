package dev.bt;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTab;

public final class CreativeSidebar {
    private static final Identifier TAB = Identifier.fromNamespaceAndPath(Bridge.ID,"main");
    private static final CreativeGroup[] GROUPS = CreativeGroup.values();
    private static final int STEP = 12;

    public static boolean active(CreativeModeTab tab) {
        return tab != null && TAB.equals(BuiltInRegistries.CREATIVE_MODE_TAB.getKey(tab));
    }

    private static int width(int left) { return Math.min(108,Math.max(0,left-2)); }

    public static CreativeGroup hit(int left,int top,double x,double y) {
        double dy=y-top-3;
        if (x<left-width(left) || x>=left || dy<0 || dy>=STEP*GROUPS.length || dy%STEP>=12) return null;
        return GROUPS[(int)dy/STEP];
    }

    public static void draw(GuiGraphicsExtractor g, int left,int top,int mx,int my,CreativeGroup current) {
        int w=width(left);
        if(w<12) return;
        var font=Minecraft.getInstance().font;
        var hover=hit(left,top,mx,my);
        for (var group:GROUPS) {
            int y=top+3+STEP*group.ordinal();
            boolean on=current==group;
            int x=left-w+(on || group==hover?0:3);
            g.fill(x,y,left,y+12,0xff1a1524);
            g.fill(x+1,y+1,left,y+11,on?0xff493369:group==hover?0xffe6d9fd:0xffc7c3ca);
            g.fill(x+1,y+1,left,y+2,on?0xffcda0ff:0xfff8f6ff);
            g.fill(x+1,y+10,left,y+11,on?0xff30204e:0xff787480);
            if(on) g.fill(x+1,y+2,x+3,y+10,0xff9affd5);
            var label=Component.translatable(group.label());
            int len=font.width(label);
            float scale=Math.min(1f,(left-x-7f)/Math.max(1,len));
            g.pose().pushMatrix();
            g.pose().translate(left-3-len*scale,y+(12-font.lineHeight*scale)/2f+0.5f);
            g.pose().scale(scale,scale);
            g.text(font,label,0,0,on?0xffffffff:0xff201c2b,false);
            g.pose().popMatrix();
        }
    }

    public static void apply(CreativeModeInventoryScreen screen,CreativeModeTab tab,CreativeGroup group) {
        var menu=screen.getMenu();
        menu.items.clear();
        for (var stack:tab.getDisplayItems()) {
            var id=BuiltInRegistries.ITEM.getKey(stack.getItem());
            if(group==CreativeGroup.ALL || CreativeGroup.group(id.getPath())==group) menu.items.add(stack);
        }
        menu.scrollTo(0f);
    }
}
