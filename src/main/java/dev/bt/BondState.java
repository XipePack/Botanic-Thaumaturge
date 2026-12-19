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

   void writeState(CompoundTag var1, int var2) {
      if (this.owner != null) {
         var1.putUUID("CrystalOwner", this.owner);
         var1.putInt("Order", this.mode);
         var1.putInt("Recharge", this.charge);
         var1.putInt("ShotInterval", this.interval);
         var1.putInt("Shots", var2);
      }
   }

   void readState(CompoundTag var1) {
      if (var1.hasUUID("CrystalOwner")) {
         this.owner = var1.getUUID("CrystalOwner");
         this.mode = Math.clamp((long)var1.getInt("Order"), 0, 2);
         this.charge = var1.getInt("Recharge");
         this.interval = var1.getInt("ShotInterval");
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
