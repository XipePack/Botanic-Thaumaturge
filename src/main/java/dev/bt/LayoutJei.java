package dev.bt;
import java.util.*;
import mezz.jei.api.*;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.*;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.*;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.level.ItemLike;

@JeiPlugin
public final class LayoutJei implements IModPlugin {
    enum Plan {ALTAR,GUARDIAN}
    static final RecipeType<Plan> TYPE=RecipeType.create(Bridge.ID,"structures",Plan.class);
    public ResourceLocation getPluginUid(){return Meteor.id("structures");}
    public void registerCategories(IRecipeCategoryRegistration r){
        r.addRecipeCategories(new Page(r.getJeiHelpers().getGuiHelper().createDrawableItemLike(Lunar.BLOCK.get())));
    }
    public void registerRecipes(IRecipeRegistration r){r.addRecipes(TYPE,List.of(Plan.ALTAR,Plan.GUARDIAN));}
    public void onRuntimeAvailable(IJeiRuntime runtime){
        var m=runtime.getRecipeManager();
        var type=com.leclowndu93150.thaumaturge.compat.jei.category.MultiblockCategory.RECIPE_TYPE;
        var list=m.createRecipeLookup(type).get().filter(h->h.id().equals(Meteor.id("dust_trigger/prism_layout"))).toList();
        if(!list.isEmpty())m.hideRecipes(type,list);
    }
    record Page(IDrawable icon) implements IRecipeCategory<Plan>{
        public RecipeType<Plan> getRecipeType(){return TYPE;}
        public Component getTitle(){return Component.translatable("bt.lunar.layout");}
        public IDrawable getIcon(){return icon;}
        public int getWidth(){return 164;}
        public int getHeight(){return 152;}
        void input(IRecipeLayoutBuilder b,int x,ItemLike item,int n){
            b.addInputSlot(x,130).setStandardSlotBackground().addItemStack(new ItemStack(item,n));
        }
        public void setRecipe(IRecipeLayoutBuilder b,Plan plan,IFocusGroup f){
            if(plan==Plan.ALTAR){
                input(b,5,Resonator.BASE.get(),8);input(b,30,Resonator.GUIDE.get(),1);input(b,55,Resonator.GEM.get(),4);
                input(b,80,Items.QUARTZ_BRICKS,4);input(b,105,Items.QUARTZ_PILLAR,8);
                b.addInputSlot(140,130).setStandardSlotBackground().addItemStack(new ItemStack(Resonator.ALTAR.get()));
                b.addInvisibleIngredients(mezz.jei.api.recipe.RecipeIngredientRole.OUTPUT).addItemStack(new ItemStack(Resonator.ALTAR.get()));
            }else{
                input(b,22,Items.QUARTZ_BLOCK,28);input(b,53,Lunar.BLOCK.get(),4);input(b,84,Meteor.LUMINARIUM.get(),1);
                b.addOutputSlot(126,130).setOutputSlotBackground().addItemStack(new ItemStack(Bridge.ITEMS.getEntries().stream().filter(x->x.getId().getPath().equals("portrait_lunar_guardian")).findFirst().orElseThrow().get()));
            }
        }
        void drawBlock(GuiGraphics g,ItemLike item,int x,int y,int z){
            g.pose().pushPose();g.pose().translate(75+(x-z)*10,73+(x+z)*5-y*11,0);g.pose().scale(.9f,.9f,.9f);
            g.renderItem(new ItemStack(item),0,0);g.pose().popPose();
        }
        public void draw(Plan plan,IRecipeSlotsView slots,GuiGraphics g,double mx,double my){
            var font=net.minecraft.client.Minecraft.getInstance().font;
            g.fill(0,0,164,119,0xff292437);
            g.drawCenteredString(font,Component.translatable(plan==Plan.ALTAR?"block.botanic_thaumaturge.prism_altar":"bt.lunar.summon"),82,4,0xfff6dfb4);
            if(plan==Plan.ALTAR){
                for(int d=-5;d<=5;d++)for(int x=-5;x<=5;x++){
                    int z=d-x;
                    if(Math.abs(x)+Math.abs(z)==5&&x*z==0){
                        drawBlock(g,Items.QUARTZ_BRICKS,x,0,z);
                        drawBlock(g,Items.QUARTZ_PILLAR,x,1,z);drawBlock(g,Items.QUARTZ_PILLAR,x,2,z);
                        drawBlock(g,Resonator.GEM.get(),x,3,z);
                    }
                    if(x==0&&z==0){drawBlock(g,Resonator.ALTAR.get(),0,0,0);drawBlock(g,Resonator.GUIDE.get(),0,4,0);}
                    for(var pair:ResonanceRules.RING)if(pair[0]==x&&pair[1]==z)drawBlock(g,Resonator.BASE.get(),x,0,z);
                }
            }else for(int x=0;x<6;x++)for(int z=0;z<6;z++){
                int cell=MineClock.cell(x,z);
                if(cell!=0)g.renderItem(new ItemStack(cell==2?Lunar.BLOCK.get().asItem():Items.QUARTZ_BLOCK),34+x*16,16+z*16);
            }
        }
    }
}

