package dev.bt;

import java.util.ArrayList;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

@JeiPlugin
public final class JeiMagic implements IModPlugin {
   private static final RecipeType<Nexus.Rite> ALTAR = RecipeType.create("botanic_thaumaturge", "confluence", Nexus.Rite.class);
   private static final RecipeType<JeiMagic.Cross> BLOOMS = RecipeType.create("botanic_thaumaturge", "hybrid", JeiMagic.Cross.class);
   private static final RecipeType<JeiMagic.Prism> PRISM = RecipeType.create("botanic_thaumaturge", "resonance", JeiMagic.Prism.class);

   public ResourceLocation getPluginUid() {
      return ResourceLocation.fromNamespaceAndPath("botanic_thaumaturge", "recipes");
   }

   private static ItemStack stack(String var0) {
      return new ItemStack((ItemLike)BuiltInRegistries.ITEM.get(ResourceLocation.parse(var0)));
   }

   private static ItemStack flower(ManaBloom.Kind var0, boolean var1) {
      return new ItemStack(
         (ItemLike)ManaBloom.plants
            .stream()
            .map(var0x -> (ManaBloom.Plant)var0x.get())
            .filter(var2 -> var2.kind == var0 && var2.large == var1)
            .findFirst()
            .orElseThrow()
      );
   }

   public void registerCategories(IRecipeCategoryRegistration var1) {
      IGuiHelper var2 = var1.getJeiHelpers().getGuiHelper();
      var1.addRecipeCategories(
         new IRecipeCategory[]{
            new JeiMagic.Ritual(var2.createDrawableItemLike((ItemLike)Resonator.ALTAR.get())),
            new JeiMagic.Altar(var2.createDrawableItemLike((ItemLike)Nexus.BLOCK.get())),
            new JeiMagic.Garden(var2.createDrawableItemStack(flower(ManaBloom.Kind.BOTH, false)))
         }
      );
   }

   public void registerRecipes(IRecipeRegistration var1) {
      var1.addRecipes(PRISM, ResonanceRules.RITES.stream().map(JeiMagic.Prism::new).toList());
      var1.addRecipes(ALTAR, Nexus.RITES);
      ArrayList var2 = new ArrayList();

      for (boolean var6 : new boolean[]{false, true}) {
         var2.add(new JeiMagic.Cross(flower(ManaBloom.Kind.BLOOD, var6), flower(ManaBloom.Kind.XP, var6), flower(ManaBloom.Kind.BOTH, var6), 50, "pair"));
      }

      var2.add(new JeiMagic.Cross(flower(ManaBloom.Kind.MOON, false), flower(ManaBloom.Kind.VIS, false), flower(ManaBloom.Kind.STAR, false), 50, "moon"));

      for (Hybrids.Pair var8 : Hybrids.pairs) {
         var2.add(
            new JeiMagic.Cross(
               flower(var8.a(), false),
               flower(var8.b(), false),
               flower(var8.child(), false),
               var8.perThousand(),
               var8.child() == ManaBloom.Kind.ANCIENT ? "tree" : "pair"
            )
         );
      }

      var1.addRecipes(BLOOMS, List.copyOf(var2));
   }

   public void registerRecipeCatalysts(IRecipeCatalystRegistration var1) {
      var1.addRecipeCatalyst((ItemLike)Resonator.ALTAR.get(), new RecipeType[]{PRISM});
      var1.addRecipeCatalyst((ItemLike)Nexus.BLOCK.get(), new RecipeType[]{ALTAR});
   }

   private static final class Altar extends JeiMagic.Page<Nexus.Rite> {
      Altar(IDrawable var1) {
         super(var1);
      }

      public RecipeType<Nexus.Rite> getRecipeType() {
         return JeiMagic.ALTAR;
      }

      public Component getTitle() {
         return ((Nexus.Altar)Nexus.BLOCK.get()).getName();
      }

      public void setRecipe(IRecipeLayoutBuilder var1, Nexus.Rite var2, IFocusGroup var3) {
         int var4 = var2.items().size();

         for (int var5 = 0; var5 < var4; var5++) {
            double var6 = (Math.PI * 2) * var5 / var4;
            int var8 = 70 + (int)Math.round(48.0 * Math.sin(var6));
            int var9 = 37 - (int)Math.round(29.0 * Math.cos(var6));
            var1.addInputSlot(var8, var9).setStandardSlotBackground().addItemStack(JeiMagic.stack(var2.items().get(var5)));
         }

         var1.addOutputSlot(70, 37).setOutputSlotBackground().addItemStack(JeiMagic.stack(var2.output()));
      }

      public void draw(Nexus.Rite var1, IRecipeSlotsView var2, GuiGraphics var3, double var4, double var6) {
         panel(var3, -5602326);

         for (int var8 = 0; var8 < 120; var8++) {
            double var9 = var8 * Math.PI / 60.0;
            int var11 = 78 + (int)(48.0 * Math.sin(var9));
            int var12 = 45 - (int)(29.0 * Math.cos(var9));
            var3.fill(var11, var12, var11 + 2, var12 + 2, -7310414);
         }

         caption(var3, Component.translatable("bt.jei.cost", new Object[]{var1.mana(), var1.vis()}), 90, -7018497);
         caption(var3, Component.translatable("bt.jei.order"), 104, -1649153);
      }
   }

   record Cross(ItemStack first, ItemStack second, ItemStack result, int chance, String condition) {
   }

   private static final class Garden extends JeiMagic.Page<JeiMagic.Cross> {
      Garden(IDrawable var1) {
         super(var1);
      }

      public RecipeType<JeiMagic.Cross> getRecipeType() {
         return JeiMagic.BLOOMS;
      }

      public Component getTitle() {
         return Component.translatable("bt.hybrids.title");
      }

      public void setRecipe(IRecipeLayoutBuilder var1, JeiMagic.Cross var2, IFocusGroup var3) {
         var1.addInputSlot(18, 19).setStandardSlotBackground().addItemStack(var2.first());
         var1.addInputSlot(55, 19).setStandardSlotBackground().addItemStack(var2.second());
         var1.addOutputSlot(118, 19).setOutputSlotBackground().addItemStack(var2.result());
      }

      public void draw(JeiMagic.Cross var1, IRecipeSlotsView var2, GuiGraphics var3, double var4, double var6) {
         panel(var3, -9056330);
         Font var8 = Minecraft.getInstance().font;
         var3.drawCenteredString(var8, "+", 44, 23, -4587551);
         var3.drawCenteredString(var8, "→", 94, 23, -4587551);
         caption(var3, Component.translatable("bt.jei.plant"), 46, -989697);
         caption(var3, Component.translatable("bt.jei." + var1.condition()), 59, -6494779);
         caption(var3, Component.translatable("bt.jei.minute"), 77, -1060983);

         for (int var9 = 1; var9 <= 4; var9++) {
            int var10 = GlassRules.chance(var1.chance(), var9);
            int var11 = 24 + (var9 - 1) * 36;
            var3.drawCenteredString(var8, "×" + var9, var11, 90, -3687974);
            var3.drawCenteredString(var8, var10 / 10 + (var10 % 10 == 0 ? "" : "." + var10 % 10) + "%", var11, 103, -658177);
         }
      }
   }

   private abstract static class Page<T> implements IRecipeCategory<T> {
      final IDrawable icon;

      Page(IDrawable var1) {
         this.icon = var1;
      }

      public IDrawable getIcon() {
         return this.icon;
      }

      public int getWidth() {
         return 156;
      }

      public int getHeight() {
         return 122;
      }

      static void panel(GuiGraphics var0, int var1) {
         var0.fill(0, 0, 156, 122, -15330264);
         var0.fillGradient(2, 2, 154, 120, -13620663, -15329755);
         var0.fill(5, 5, 151, 6, var1);
         var0.fill(5, 116, 151, 117, var1);
      }

      static void caption(GuiGraphics var0, Component var1, int var2, int var3) {
         Font var4 = Minecraft.getInstance().font;
         float var5 = Math.min(1.0F, 144.0F / Math.max(1, var4.width(var1)));
         var0.pose().pushPose();
         var0.pose().translate(78.0F, var2, 0.0F);
         var0.pose().scale(var5, var5, 1.0F);
         var0.drawCenteredString(var4, var1, 0, 0, var3);
         var0.pose().popPose();
      }
   }

   record Prism(ResonanceRules.Rite rite) {
   }

   private static final class Ritual extends JeiMagic.Page<JeiMagic.Prism> {
      Ritual(IDrawable var1) {
         super(var1);
      }

      public RecipeType<JeiMagic.Prism> getRecipeType() {
         return JeiMagic.PRISM;
      }

      public Component getTitle() {
         return ((Resonator.Stand)Resonator.ALTAR.get()).getName();
      }

      public void setRecipe(IRecipeLayoutBuilder var1, JeiMagic.Prism var2, IFocusGroup var3) {
         for (int var4 = 0; var4 < 8; var4++) {
            int[] var5 = ResonanceRules.RING[var4];
            var1.addInputSlot(40 + var5[0] * 12, 44 + var5[1] * 12).setStandardSlotBackground().addItemStack(JeiMagic.stack(var2.rite().parts().get(var4)));
         }

         var1.addInputSlot(40, 44).setStandardSlotBackground().addItemStack(JeiMagic.stack(var2.rite().base()));
         var1.addOutputSlot(121, 44).setOutputSlotBackground().addItemStack(JeiMagic.stack(var2.rite().result()));
      }

      public void draw(JeiMagic.Prism var1, IRecipeSlotsView var2, GuiGraphics var3, double var4, double var6) {
         panel(var3, -10100758);
         var3.drawString(Minecraft.getInstance().font, "→", 101, 48, -7667730);
         caption(var3, Component.translatable("bt.res.jei"), 104, -9577);
      }
   }
}
