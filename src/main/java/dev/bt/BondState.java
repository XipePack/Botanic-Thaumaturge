package dev.bt;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;

class BondState {
   static final int STAY = 0;
   static final int FOLLOW = 1;
   static final int GUARD = 2;
   UUID owner;
   int mode = 1;
   int charge;
   int interval;

   void writeState(net.minecraft.world.level.storage.ValueOutput var1, int var2) {
      if (this.owner != null) {
         var1.store("CrystalOwner",net.minecraft.core.UUIDUtil.CODEC, this.owner);
         var1.putInt("Order", this.mode);
         var1.putInt("Recharge", this.charge);
         var1.putInt("ShotInterval", this.interval);
         var1.putInt("Shots", var2);
      }
   }

   void readState(net.minecraft.world.level.storage.ValueInput var1) {
      if (var1.read("CrystalOwner",net.minecraft.core.UUIDUtil.CODEC).isPresent()) {
         this.owner = var1.read("CrystalOwner",net.minecraft.core.UUIDUtil.CODEC).orElseThrow();
         this.mode = Math.clamp((long)var1.getIntOr("Order",0), 0, 2);
         this.charge = var1.getIntOr("Recharge",0);
         this.interval = var1.getIntOr("ShotInterval",0);
      }
   }

   void cycle() {
      this.mode = (this.mode + 1) % 3;
   }

   boolean advance() {
      if (this.interval > 0) {
         this.interval--;
      }

      return this.charge > 0 && --this.charge == 0;
   }

   void fired(int var1) {
      this.interval = 13;
      if (var1 == 0) {
         this.charge = 140;
      }
   }
}
