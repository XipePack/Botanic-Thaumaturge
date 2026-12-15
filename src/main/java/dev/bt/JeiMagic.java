package dev.bt;

import java.util.*;
import mezz.jei.api.*;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import static dev.bt.ManaBloom.Kind.*;

@JeiPlugin
public final class JeiMagic implements IModPlugin {
    private static final RecipeType<Nexus.Rite> ALTAR=RecipeType.create(Bridge.ID,"confluence",Nexus.Rite.class);
    private static final RecipeType<Cross> BLOOMS=RecipeType.create(Bridge.ID,"hybrid",Cross.class);
    record Prism(ResonanceRules.Rite rite){}
    private static final RecipeType<Prism> PRISM=RecipeType.create(Bridge.ID,"resonance",Prism.class);
    record Cross(ItemStack first,ItemStack second,ItemStack result,int chance,String condition){}
    public Identifier getPluginUid(){return Identifier.fromNamespaceAndPath(Bridge.ID,"recipes");}
    private static ItemStack stack(String id){return new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(id)));}
    private static ItemStack flower(ManaBloom.Kind kind,boolean large){
        return new ItemStack(ManaBloom.plants.stream().map(b->b.get()).filter(p->p.kind==kind&&p.large==large).findFirst().orElseThrow());
    }
    public void registerCategories(IRecipeCategoryRegistration r){
        var gui=r.getJeiHelpers().getGuiHelper();
        r.addRecipeCategories(new Ritual(gui.createDrawableItemLike(Resonator.ALTAR.get())),new Altar(gui.createDrawableItemLike(Nexus.BLOCK.get())),
            new Garden(gui.createDrawableItemStack(flower(BOTH,false))));
    }
    public void registerRecipes(IRecipeRegistration r){
        r.addRecipes(PRISM,ResonanceRules.RITES.stream().map(Prism::new).toList());
        r.addRecipes(ALTAR,Nexus.RITES);
        List<Cross> crosses=new ArrayList<>();
        for(boolean big:new boolean[]{false,true})crosses.add(new Cross(flower(BLOOD,big),flower(XP,big),flower(BOTH,big),50,"pair"));
        crosses.add(new Cross(flower(MOON,false),flower(VIS,false),flower(STAR,false),50,"moon"));
        for(var p:Hybrids.pairs)crosses.add(new Cross(flower(p.a(),false),flower(p.b(),false),flower(p.child(),false),
            p.perThousand(),p.child()==ANCIENT?"tree":"pair"));
        r.addRecipes(BLOOMS,List.copyOf(crosses));
    }
    public void registerRecipeCatalysts(IRecipeCatalystRegistration r){
        r.addRecipeCatalyst(Resonator.ALTAR.get(),PRISM);
        r.addRecipeCatalyst(Nexus.BLOCK.get(),ALTAR);
    }

    private abstract static class Page<T> implements IRecipeCategory<T>{
        final IDrawable icon;
        Page(IDrawable icon){this.icon=icon;}
        public IDrawable getIcon(){return icon;}
        public int getWidth(){return 156;}
        public int getHeight(){return 122;}
        static void panel(GuiGraphicsExtractor g,int accent){
            g.fill(0,0,156,122,0xff161428);
            g.fillGradient(2,2,154,120,0xff302a49,0xff161625);
            g.fill(5,5,151,6,accent);
            g.fill(5,116,151,117,accent);
        }
        static void caption(GuiGraphicsExtractor g,Component text,int y,int color){
            var font=Minecraft.getInstance().font;
            float scale=Math.min(1f,144f/Math.max(1,font.width(text)));
            g.pose().pushMatrix();g.pose().translate(78,y);g.pose().scale(scale,scale);
            g.centeredText(font,text,0,0,color);g.pose().popMatrix();
        }
    }
    private static final class Ritual extends Page<Prism>{
        Ritual(IDrawable icon){super(icon);}
        public RecipeType<Prism> getRecipeType(){return PRISM;}
        public Component getTitle(){return Resonator.ALTAR.get().getName();}
        public void setRecipe(IRecipeLayoutBuilder b,Prism recipe,IFocusGroup focus){
            for(int i=0;i<8;i++){
                int[] d=ResonanceRules.RING[i];
                b.addInputSlot(40+d[0]*12,44+d[1]*12).setStandardSlotBackground().addItemStack(stack(recipe.rite().parts().get(i)));
            }
            b.addInputSlot(40,44).setStandardSlotBackground().addItemStack(stack(recipe.rite().base()));
            b.addOutputSlot(121,44).setOutputSlotBackground().addItemStack(stack(recipe.rite().result()));
        }
        public void draw(Prism recipe,IRecipeSlotsView slots,GuiGraphicsExtractor g,double mx,double my){
            panel(g,0xff65dfea);
            g.text(Minecraft.getInstance().font,"→",101,48,0xff8affee);
            caption(g,Component.translatable("bt.res.jei"),104,0xffffda97);
        }
    }
    private static final class Altar extends Page<Nexus.Rite>{
        Altar(IDrawable icon){super(icon);}
        public RecipeType<Nexus.Rite> getRecipeType(){return ALTAR;}
        public Component getTitle(){return Nexus.BLOCK.get().getName();}
        public void setRecipe(IRecipeLayoutBuilder b,Nexus.Rite recipe,IFocusGroup focus){
            int n=recipe.items().size();
            for(int i=0;i<n;i++){
                double a=2*Math.PI*i/n;
                int x=70+(int)Math.round(48*Math.sin(a)),y=37-(int)Math.round(29*Math.cos(a));
                b.addInputSlot(x,y).setStandardSlotBackground().addItemStack(stack(recipe.items().get(i)));
            }
            b.addOutputSlot(70,37).setOutputSlotBackground().addItemStack(stack(recipe.output()));
        }
        public void draw(Nexus.Rite recipe,IRecipeSlotsView slots,GuiGraphicsExtractor g,double mx,double my){
            panel(g,0xffaa83ea);
            for(int i=0;i<120;i++){
                double a=i*Math.PI/60;
                int x=78+(int)(48*Math.sin(a)),y=45-(int)(29*Math.cos(a));
                g.fill(x,y,x+2,y+2,0xff9073b2);
            }
            caption(g,Component.translatable("bt.jei.cost",recipe.mana(),recipe.vis()),90,0xff94e7ff);
            caption(g,Component.translatable("bt.jei.order"),104,0xffe6d5ff);
        }
    }
    private static final class Garden extends Page<Cross>{
        Garden(IDrawable icon){super(icon);}
        public RecipeType<Cross> getRecipeType(){return BLOOMS;}
        public Component getTitle(){return Component.translatable("bt.hybrids.title");}
        public void setRecipe(IRecipeLayoutBuilder b,Cross c,IFocusGroup f){
            b.addInputSlot(18,19).setStandardSlotBackground().addItemStack(c.first());
            b.addInputSlot(55,19).setStandardSlotBackground().addItemStack(c.second());
            b.addOutputSlot(118,19).setOutputSlotBackground().addItemStack(c.result());
        }
        public void draw(Cross c,IRecipeSlotsView slots,GuiGraphicsExtractor g,double mx,double my){
            panel(g,0xff75cfb6);
            var font=Minecraft.getInstance().font;
            g.centeredText(font,"+",44,23,0xffb9ffe1);
            g.centeredText(font,"→",94,23,0xffb9ffe1);
            caption(g,Component.translatable("bt.jei.plant"),46,0xfff0e5ff);
            caption(g,Component.translatable("bt.jei."+c.condition()),59,0xff9ce5c5);
            caption(g,Component.translatable("bt.jei.minute"),77,0xffefcf89);
            for(int m=1;m<=4;m++){
                int n=GlassRules.chance(c.chance(),m);
                int x=24+(m-1)*36;
                g.centeredText(font,"×"+m,x,90,0xffc7b9da);
                g.centeredText(font,(n/10)+(n%10==0?"":"."+n%10)+"%",x,103,0xfff5f4ff);
            }
        }
    }
}
