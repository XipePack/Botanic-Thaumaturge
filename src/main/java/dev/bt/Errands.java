package dev.bt;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.TallFlowerBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

final class Errands {
   final Herald h;
   final ErrandRules rules = new ErrandRules();
   final List<BlockPos> mines = new ArrayList<>();
   final List<BlockPos> chests = new ArrayList<>();
   final List<BlockPos> ovens = new ArrayList<>();
   final Deque<BlockPos> route = new ArrayDeque<>();
   BlockPos loan;
   BlockPos inspect;
   BlockPos focus;
   String dimension = "";
   int delay;
   int flower = 1200;
   int curious;
   int check;
   int scan;
   int attention;
   long due;
   boolean sorting;

   Errands(Herald var1) {
      this.h = var1;
   }

   ServerLevel level() {
      return (ServerLevel)this.h.level();
   }

   String here() {
      return this.h.level().dimension().location().toString();
   }

   final MineClock darkClock=new MineClock();
   void save(CompoundTag var1) {
      var1.putInt("DarkThaum",darkClock.thaum);
      var1.putInt("DarkLight",darkClock.light);
      var1.putInt("MineTicks", this.rules.worked);
      var1.putInt("FlowerTicks", this.flower);
      var1.putInt("Curiosity", this.curious);
      var1.putInt("OvenTicks", this.check);
      if (!this.h.cargo().isEmpty()) {
         var1.put("Parcel", this.h.cargo().save(this.h.registryAccess()));
         var1.putString("ParcelWorld", this.dimension);
         if (this.loan != null) {
            var1.putLong("Loan", this.loan.asLong());
            var1.putLong("Due", this.due);
         }

         if (this.sorting) {
            var1.putBoolean("Sorting", true);
            var1.putInt("InspectTicks", this.delay);
            var1.putLongArray("Route", Stream.concat(Stream.ofNullable(this.inspect), this.route.stream()).mapToLong(BlockPos::asLong).toArray());
         }
      }
   }

   void read(CompoundTag var1) {
      this.rules.worked = var1.getInt("MineTicks");
      darkClock.thaum=var1.getInt("DarkThaum");darkClock.light=var1.getInt("DarkLight");
      this.curious = var1.getInt("Curiosity");
      this.check = var1.getInt("OvenTicks");
      if (var1.contains("FlowerTicks")) {
         this.flower = var1.getInt("FlowerTicks");
      }

      if (var1.contains("Parcel")) {
         this.h.cargo(ItemStack.parseOptional(this.h.registryAccess(), var1.getCompound("Parcel")));
         this.dimension = var1.getString("ParcelWorld");
         if (var1.contains("Loan")) {
            this.loan = BlockPos.of(var1.getLong("Loan"));
            this.due = var1.getLong("Due");
         }

         this.sorting = var1.getBoolean("Sorting");
         this.delay = var1.getInt("InspectTicks");

         for (long var5 : var1.getLongArray("Route")) {
            this.route.add(BlockPos.of(var5));
         }
      }
   }

   void changed() {
      if (this.sorting && this.inspect != null) {
         this.route.addFirst(this.inspect);
      }

      this.scan = 0;
      this.rules.worked = 0;darkClock.thaum=darkClock.light=0;
      this.attention = 0;
      this.inspect = null;
      this.focus = null;
      this.flower = 1200;
   }

   ItemStack take() {
      ItemStack var1 = this.h.cargo();
      this.h.cargo(ItemStack.EMPTY);
      this.sorting = false;
      this.loan = null;
      this.inspect = null;
      this.route.clear();
      this.delay = 0;
      this.attention = 0;
      this.focus = null;
      return var1;
   }

   void give(Player var1) {
      var1.getInventory().placeItemBackInInventory(this.take());
   }

   void look(BlockPos var1, int var2) {
      this.focus = var1;
      this.attention = var2;
      if(this.h.crystal())this.h.triggerAnim("tricks", "peek");
      Lids.open(this.level(), var1, var2);
      this.h.playSound(SoundEvents.CHEST_OPEN, 0.24F, 1.35F);
   }

   Vec3 focus() {
      return this.attention > 0 && this.focus != null ? Vec3.atCenterOf(this.focus) : null;
   }

   Vec3 center() {
      return this.h.bond.mode == 0 ? this.h.bond.point : this.h.position();
   }

   boolean local(BlockPos var1) {
      return this.level().hasChunkAt(var1) && this.center().distanceToSqr(Vec3.atCenterOf(var1)) <= 25.0;
   }

   void scan() {
      this.mines.clear();
      this.chests.clear();
      this.ovens.clear();
      Vec3 var1 = this.center();
      HashSet var2 = new HashSet();

      for (BlockPos var4 : BlockPos.withinManhattan(BlockPos.containing(var1), 5, 5, 5)) {
         if (this.local(var4)) {
            BlockState var5 = this.level().getBlockState(var4);
            if (var5.getBlock() instanceof AmethystMine mine && mine.kind.matches(this.h)) {
               this.mines.add(var4.immutable());
            } else if (var5.getBlock() instanceof ChestBlock) {
               if (var2.add(var4.immutable())) {
                  if (var5.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
                     var2.add(var4.relative(ChestBlock.getConnectedDirection(var5)).immutable());
                  }

                  this.chests.add(var4.immutable());
               }
            } else if (var5.getBlock() instanceof AbstractFurnaceBlock) {
               this.ovens.add(var4.immutable());
            }
         }
      }

      this.chests.sort(Comparator.comparingDouble(var1x -> var1.distanceToSqr(Vec3.atCenterOf(var1x))));
      this.scan = 40;
   }

   boolean permitted(BlockPos var1, Player var2) {
      return this.level().hasChunkAt(var1)
         && this.level().mayInteract(var2, var1)
         && this.level().getBlockEntity(var1) instanceof ChestBlockEntity var3
         && var3.getLootTable() == null
         && var3.canOpen(var2);
   }

   Container chest(BlockPos var1, Player var2) {
      if (!this.permitted(var1, var2)) {
         return null;
      } else {
         BlockState var3 = this.level().getBlockState(var1);
         if (var3.getBlock() instanceof ChestBlock var4) {
            return var3.getValue(ChestBlock.TYPE) != ChestType.SINGLE && !this.permitted(var1.relative(ChestBlock.getConnectedDirection(var3)), var2)
               ? null
               : ChestBlock.getContainer(var4, var3, this.level(), var1, false);
         } else {
            return null;
         }
      }
   }

   static boolean insert(Container var0, ItemStack var1, boolean var2) {
      if (var0 != null && !var1.isEmpty()) {
         boolean var3 = false;

         for (int var4 = 0; var4 < var0.getContainerSize(); var4++) {
            if (ItemStack.isSameItemSameComponents(var1, var0.getItem(var4))) {
               var3 = true;
               break;
            }
         }

         if (var2 && !var3) {
            return false;
         } else {
            int var10 = 0;

            for (int var5 = 0; var5 < var0.getContainerSize(); var5++) {
               ItemStack var6 = var0.getItem(var5);
               if (var0.canPlaceItem(var5, var1) && (var6.isEmpty() || ItemStack.isSameItemSameComponents(var6, var1))) {
                  var10 += Math.max(0, var0.getMaxStackSize(var1) - var6.getCount());
               }
            }

            if (var10 < var1.getCount()) {
               return false;
            } else {
               int var11 = var1.getCount();

               for (int var12 = 0; var12 < 2; var12++) {
                  for (int var7 = 0; var7 < var0.getContainerSize() && var11 > 0; var7++) {
                     ItemStack var8 = var0.getItem(var7);
                     if (var8.isEmpty() == (var12 == 1) && var0.canPlaceItem(var7, var1) && (var8.isEmpty() || ItemStack.isSameItemSameComponents(var8, var1))) {
                        int var9 = Math.min(var11, var0.getMaxStackSize(var1) - var8.getCount());
                        if (var9 > 0) {
                           var0.setItem(var7, var1.copyWithCount(var8.getCount() + var9));
                           var11 -= var9;
                        }
                     }
                  }
               }

               var0.setChanged();
               return var11 == 0;
            }
         }
      } else {
         return false;
      }
   }

   void deposit(MineKind filter) {
      int count=(filter==null?2:1)+h.getRandom().nextInt(3);
      for(BlockPos pos:mines){
         if(!local(pos) || !(level().getBlockEntity(pos) instanceof AmethystMine.Storage box) || !box.kind().matches(h)||filter!=null&&box.kind()!=filter)continue;
         if(!insert(box,new ItemStack(box.kind().item(),count),false))continue;
         focus=pos;
         attention=30;
         h.playSound(h.chime(),.65F,1.3F);
         return;
      }
   }

   void borrow(Player var1, BlockPos var2) {
      if ((this.mines.isEmpty()) && this.local(var2) && this.h.cargo().isEmpty() && this.h.getRandom().nextBoolean()) {
         Container var3 = this.chest(var2, var1);
         if (var3 != null) {
            int var4 = -1;
            int var5 = 0;

            for (int var6 = 0; var6 < var3.getContainerSize(); var6++) {
               ItemStack var7 = var3.getItem(var6);
               if (!var7.isEmpty() && !var7.is(Meteor.LUMINARIUM.get())) {
                  if (this.h.getRandom().nextInt(++var5) == 0) {
                     var4 = var6;
                  }
               }
            }

            if (var4 >= 0) {
               ItemStack var8 = var3.removeItem(var4, 16);
               if (!var8.isEmpty()) {
                  var3.setChanged();
                  this.h.cargo(var8);
                  this.loan = var2;
                  this.dimension = this.here();
                  this.due = this.level().getGameTime() + 600L;
               }
            }
         }
      }
   }

   void pickup(Player var1) {
      for (BlockPos var3 : this.ovens) {
         if (this.local(var3)
            && this.level().mayInteract(var1, var3)
            && this.level().getBlockEntity(var3) instanceof AbstractFurnaceBlockEntity var4
            && var4.canOpen(var1)
            && !var4.getItem(2).isEmpty()) {
            ItemStack var6 = var4.removeItem(2, 16);
            if (!var6.isEmpty()) {
               var4.setChanged();
               this.h.cargo(var6);
               this.sorting = true;
               this.dimension = this.here();
               this.route.clear();
               this.route.addAll(this.chests);
               this.focus = var3;
               this.attention = this.delay = 15;
               return;
            }
         }
      }
   }

   void sort(Player var1) {
      if (--this.delay <= 0) {
         if (!this.dimension.equals(this.here())) {
            this.route.clear();
         }

         if (this.inspect != null) {
            boolean var2 = this.dimension.equals(this.here()) && this.local(this.inspect) && insert(this.chest(this.inspect, var1), this.h.cargo(), true);
            this.h.playSound(SoundEvents.CHEST_CLOSE, 0.24F, 1.35F);
            this.inspect = null;
            if (var2) {
               this.take();
               return;
            }
         }

         while (!this.route.isEmpty()) {
            BlockPos var3 = this.route.removeFirst();
            if (this.local(var3) && this.chest(var3, var1) != null) {
               this.inspect = var3;
               this.delay = 40 + this.h.getRandom().nextInt(21);
               this.look(var3, this.delay);
               return;
            }
         }

         this.give(var1);
      }
   }

   void pickFlower(Player var1) {
      if (ErrandRules.flower(this.h.getRandom().nextInt(100)) && EventHooks.canEntityGrief(this.level(), this.h)) {
         for (BlockPos var3 : BlockPos.withinManhattan(var1.blockPosition(), 3, 2, 3)) {
            if (this.level().hasChunkAt(var3) && !(var1.distanceToSqr(Vec3.atCenterOf(var3)) > 9.0)) {
               BlockState var4 = this.level().getBlockState(var3);
               if (var4.is(BlockTags.FLOWERS)
                  && (var4.getBlock() instanceof FlowerBlock || var4.getBlock() instanceof TallFlowerBlock)
                  && (!var4.hasProperty(DoublePlantBlock.HALF) || var4.getValue(DoublePlantBlock.HALF) != DoubleBlockHalf.UPPER)
                  && this.level().mayInteract(var1, var3)
                  && var1.mayBuild()
                  && var4.getBlock().asItem() != Items.AIR) {
                  ItemStack var5 = new ItemStack(var4.getBlock());
                  if (this.level().destroyBlock(var3.immutable(), false, this.h)) {
                     this.h.cargo(var5);
                     this.h.playSound(this.h.chime(), 0.45F, 1.5F);
                     return;
                  }
               }
            }
         }
      }
   }

   static int darkWork(MineClock clock,boolean thaum,boolean light,boolean bonus){
      int due=clock.tick(thaum,light);
      if(bonus)due|=clock.tick(thaum,light);
      return due;
   }
   static boolean work(ErrandRules rules,boolean stay,boolean available,boolean bonus){
      boolean due=rules.mine(stay,available);
      if(bonus)due|=rules.mine(stay,available);
      return due;
   }
   void tick(Player var1) {tick(var1,false);}
   void tick(Player var1,boolean bonus) {
      if (this.attention > 0) {
         this.attention--;
      }

      if (--this.scan <= 0
         || this.check <= 1 && !this.sorting && this.h.cargo().isEmpty() && this.inspect == null && var1 != null && var1.isAlive() && !var1.isSpectator()) {
         this.scan();
      }

      if(h.dark()){
         boolean thaum=false,light=false;
         if(h.bond.mode==0)for(var pos:mines){
            if(local(pos)&&level().getBlockEntity(pos) instanceof AmethystMine.Storage box){
               thaum|=box.kind()==MineKind.THAUM;light|=box.kind()==MineKind.LIGHT;
            }
         }
         int due=darkWork(darkClock,thaum,light,bonus);
         if((due&1)!=0)deposit(MineKind.THAUM);
         if((due&2)!=0)deposit(MineKind.LIGHT);
      }else if (work(rules,h.bond.mode==0,!mines.isEmpty(),bonus)) {
         this.deposit(null);
      }

      if (var1 != null && var1.isAlive() && !var1.isSpectator()) {
         if (this.loan != null) {
            if (this.level().getGameTime() >= this.due) {
               if (this.dimension.equals(this.here()) && insert(this.chest(this.loan, var1), this.h.cargo(), false)) {
                  this.take();
               } else {
                  this.give(var1);
               }
            }
         } else if (this.sorting) {
            this.sort(var1);
         } else if (this.h.cargo().isEmpty()) {
            if (this.inspect != null) {
               if (--this.delay <= 0) {
                  this.scan();
                  this.borrow(var1, this.inspect);
                  this.inspect = null;
                  this.h.playSound(SoundEvents.CHEST_CLOSE, 0.24F, 1.35F);
               }
            } else {
               if (this.h.bond.mode == 1 && --this.flower <= 0) {
                  this.flower = 1200;
                  this.pickFlower(var1);
                  if (!this.h.cargo().isEmpty()) {
                     return;
                  }
               }

               if (--this.check <= 0) {
                  this.check = 200;
                  this.pickup(var1);
                  if (this.sorting) {
                     return;
                  }
               }

               if (this.curious == 0) {
                  this.curious = 1800 + this.h.getRandom().nextInt(1801);
               }

               if (--this.curious == 0 && (this.mines.isEmpty()) && !this.chests.isEmpty()) {
                  BlockPos var2 = this.chests.get(this.h.getRandom().nextInt(this.chests.size()));
                  if (this.local(var2) && this.chest(var2, var1) != null) {
                     this.inspect = var2;
                     this.delay = 40 + this.h.getRandom().nextInt(21);
                     this.look(var2, this.delay);
                  }
               }
            }
         }
      }
   }
}
