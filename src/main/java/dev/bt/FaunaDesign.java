package dev.bt;

import java.util.ArrayList;
import java.util.List;

class FaunaDesign {
   final List<FaunaDesign.Joint> joints = new ArrayList<>();
   final List<FaunaDesign.Box> boxes = new ArrayList<>();
   int u;
   int v;
   int row;
   static final String R = "root";

   void joint(String var1, String var2, float var3, float var4, float var5, float var6, float var7, float var8) {
      this.joints.add(new FaunaDesign.Joint(var1, var2, var3, var4, var5, var6, var7, var8));
   }

   void b(String var1, int var2, float var3, float var4, float var5, int var6, int var7, int var8, float... var9) {
      int var10 = 2 * (var6 + var8);
      int var11 = var7 + var8;
      if (this.u + var10 > 256) {
         this.u = 0;
         this.v = this.v + this.row + 1;
         this.row = 0;
      }

      if (this.v + var11 > 256) {
         throw new IllegalStateException("Atlas overflow");
      } else {
         this.boxes
            .add(
               new FaunaDesign.Box(
                  var1,
                  this.u,
                  this.v,
                  var2,
                  var3,
                  var4,
                  var5,
                  var6,
                  var7,
                  var8,
                  var9.length > 0 ? var9[0] : 0.0F,
                  var9.length > 1 ? var9[1] : 0.0F,
                  var9.length > 2 ? var9[2] : 0.0F
               )
            );
         this.row = Math.max(this.row, var11);
         this.u += var10 + 1;
      }
   }

   FaunaDesign() {
   }

   FaunaDesign(String var1) {
      switch (var1) {
         case "mana_eater":
            this.medusa();
            break;
         case "tainted_ent":
            this.elder();
            break;
         case "astral_guardian":
            this.owl();
            break;
         case "blood_maw":
            this.bloom();
            break;
         case "void_wanderer":
            this.shade();
            break;
         default:
            throw new IllegalArgumentException(var1);
      }
   }

   void medusa() {
      this.b("root", 0, 0.0F, 13.0F, 0.0F, 12, 5, 10);
      this.b("root", 1, 0.0F, 10.0F, 0.0F, 10, 3, 9);
      this.b("root", 2, 0.0F, 8.0F, 0.0F, 6, 2, 6);
      this.b("root", 6, 0.0F, 15.0F, 0.0F, 13, 1, 11);
      this.b("root", 3, 0.0F, 16.0F, 0.0F, 9, 2, 8);
      this.b("root", 4, 0.0F, 13.0F, -5.24F, 5, 5, 2, 0.0F, 0.0F, 0.785F);
      this.b("root", 8, 0.0F, 13.0F, -6.12F, 3, 3, 1, 0.0F, 0.0F, 0.785F);
      this.b("root", 0, 0.0F, 13.0F, -6.74F, 1, 3, 1);

      for (int var4 : new int[]{-1, 1}) {
         this.joint("fin" + var4, "root", 5 * var4, 12.0F, 0.0F, 0.0F, 0.0F, 0.35F * var4);
         String var5 = "fin" + var4;

         for (int var6 = 0; var6 < 3; var6++) {
            this.b(var5, var6 == 0 ? 6 : 2, var4 * (4 - var6), -1 + var6, 2 * var6 - 3, 9 - 2 * var6, 2, 2, 0.0F, 0.0F, -var4 * 0.2F);
            this.b(var5, 4, var4 * (8 - 2 * var6), -2 + var6, 2 * var6 - 3, 2, 1, 2);
         }

         this.b("root", 6, var4 * 4, 11.0F, -4.18F, 4, 1, 2, 0.0F, 0.0F, -var4 * 0.42F);
         this.b("root", 3, var4 * 3, 7.0F, -1.0F, 1, 5, 1, 0.0F, 0.0F, var4 * 0.48F);
         this.b("root", 8, var4 * 4, 5.0F, -1.0F, 1, 1, 1);
      }

      for (int var7 = 0; var7 < 6; var7++) {
         float var8 = (float)(var7 * Math.PI / 3.0);
         String var9 = "tail" + var7;
         this.joint(var9, "root", 3.0F * (float)Math.cos(var8), 16.0F, 3.0F * (float)Math.sin(var8), 0.0F, 0.0F, 0.0F);
         this.b(var9, 1, 0.0F, 2.0F, 0.0F, 2, 4, 2);
         this.b(var9, 3, 0.0F, 4.0F, 0.0F, 1, 2 + var7 % 3, 1);
         this.b(var9, 4, 0.0F, 5 + var7 % 3, 0.0F, 1, 2, 1);
      }
   }

   void elder() {
      this.b("root", 0, 0.0F, 5.0F, 1.0F, 13, 10, 10, -0.18F);
      this.b("root", 1, 0.0F, -3.0F, 0.0F, 18, 14, 12, 0.26F);
      this.b("root", 2, 0.0F, -7.0F, 4.0F, 21, 8, 12, 0.32F);

      for (int var1 = -2; var1 <= 2; var1++) {
         this.b("root", var1 % 2 == 0 ? 1 : 0, var1 * 3, 0.0F, -6.0F, 3, 14 - Math.abs(var1) * 2, 3, 0.2F, 0.0F, -var1 * 0.13F);
         this.b("root", 5, var1 * 4, -11.0F, 4.0F, 6, 4 + (var1 + 2) % 3, 9, 0.0F, 0.0F, var1 * 0.16F);
      }

      this.b("root", 3, 0.0F, 0.0F, -8.0F, 4, 4, 2, 0.0F, 0.0F, 0.785F);
      this.b("root", 8, 0.0F, 0.0F, -9.0F, 2, 2, 1, 0.0F, 0.0F, 0.785F);
      this.joint("head", "root", 0.0F, -5.0F, -6.0F, 0.0F, 0.0F, 0.0F);
      String var9 = "head";
      this.b(var9, 0, 0.0F, -2.0F, -2.0F, 11, 9, 7);
      this.b(var9, 1, 0.0F, -5.0F, -3.0F, 13, 4, 7);
      this.b(var9, 2, 0.0F, -2.0F, -6.0F, 2, 6, 3);
      this.b(var9, 0, 0.0F, 1.0F, -6.0F, 7, 2, 1);

      for (int var5 : new int[]{-1, 1}) {
         this.b(var9, 4, 2.7F * var5, -2.0F, -6.0F, 3, 2, 1, 0.0F, 0.0F, -var5 * 0.3F);
         this.b(var9, 2, 3 * var5, -3.5F, -7.0F, 6, 2, 2, 0.0F, 0.0F, -var5 * 0.32F);
         this.b(var9, 1, 5 * var5, -1.0F, -5.0F, 2, 7, 3, 0.0F, 0.0F, var5 * 0.16F);
         this.b(var9, 7, 3 * var5, 1.0F, -7.0F, 1, 3, 1, 0.0F, 0.0F, var5 * 0.22F);
         this.b(var9, 1, var5 * 6, -8.0F, 0.0F, 3, 8, 3, 0.0F, 0.0F, var5 * 0.55F);
         this.b(var9, 2, var5 * 8, -13.0F, 0.0F, 2, 5, 2, 0.0F, 0.0F, -var5 * 0.1F);
         this.b(var9, 1, var5 * 10, -11.0F, 0.0F, 5, 2, 2, 0.0F, 0.0F, -var5 * 0.5F);
         this.b(var9, 5, var5 * 10, -13.0F, 0.0F, 6, 3, 5);
         this.b(var9, 5, var5 * 6, -15.0F, 0.0F, 4, 2, 4);

         for (int var6 = 0; var6 < 2; var6++) {
            this.b(var9, var6 == 0 ? 5 : 1, var5 * (1 + 2 * var6), 4 - var6, -5.0F, 2, 6 - 2 * var6, 2, 0.22F, 0.0F, -var5 * 0.18F);
         }

         String var10 = "arm" + var5;
         String var7 = "leg" + var5;
         this.joint(var10, "root", var5 * 11, -6.0F, 0.0F, 0.0F, 0.0F, -var5 * 0.14F);
         this.b(var10, 1, 0.0F, 4.0F, 0.0F, 6, 13, 7);
         this.b(var10, 0, 0.0F, 13.0F, -1.0F, 8, 10, 8, 0.15F);
         this.b(var10, 2, 0.0F, 15.0F, -2.0F, 9, 3, 9, 0.15F);

         for (int var8 = -1; var8 <= 1; var8++) {
            this.b(var10, 1, var8 * 3, 20.0F, -3.0F, 2, 6 - Math.abs(var8), 4, 0.24F);
         }

         this.b(var10, 5, 0.0F, -1.0F, 1.0F, 10, 5, 10, 0.0F, 0.0F, var5 * 0.2F);
         if (var5 == 1) {
            for (int var12 = 0; var12 < 3; var12++) {
               this.b(var10, 3, 2 * var12 - 2, -5 - var12, 0.0F, 2, 6 + 2 * var12, 3, 0.0F, 0.0F, var12 * 0.3F);
               this.b(var10, 4, 3 * var12 - 2, -8 - 2 * var12, 0.0F, 2, 1, 2);
            }
         } else {
            for (int var11 = 0; var11 < 3; var11++) {
               this.b(var10, 7, -4.0F, -1 - 2 * var11, -2 + var11, 2, 3 + var11, 2);
               this.b(var10, 6, -5.0F, -3 - 2 * var11, -2 + var11, 6 - var11, 2, 5);
            }
         }

         this.joint(var7, "root", 5 * var5, 9.0F, 1.0F, 0.0F, 0.0F, 0.0F);
         this.b(var7, 0, 0.0F, 6.0F, 0.0F, 6, 13, 7);
         this.b(var7, 1, 0.0F, 11.0F, -1.0F, 8, 6, 9);

         for (int var13 = -1; var13 <= 1; var13++) {
            this.b(var7, 2, 3 * var13, 13.0F, -4.0F, 3, 4, 7, 0.16F, var13 * -0.2F, 0.0F);
         }
      }
   }

   void owl() {
      this.b("root", 0, 0.0F, 6.0F, 0.0F, 9, 11, 6);
      this.b("root", 1, 0.0F, 2.0F, 0.0F, 12, 6, 8);
      this.b("root", 6, 0.0F, 8.0F, 0.0F, 10, 2, 7);
      this.b("root", 6, 0.0F, 3.0F, -5.0F, 5, 5, 2, 0.0F, 0.0F, 0.785F);
      this.b("root", 4, 0.0F, 3.0F, -6.0F, 3, 3, 1, 0.0F, 0.0F, 0.785F);
      this.joint("head", "root", 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
      this.joint("halo", "root", 0.0F, -3.0F, 6.0F, 0.0F, 0.0F, 0.0F);
      String var1 = "head";
      this.b(var1, 0, 0.0F, -4.0F, 0.0F, 10, 8, 8);
      this.b(var1, 6, 0.0F, -2.0F, -5.0F, 2, 4, 3, 0.28F, 0.0F, 0.0F);
      this.b(var1, 8, 0.0F, -7.0F, -5.0F, 2, 2, 1, 0.0F, 0.0F, 0.785F);

      for (int var2 = 0; var2 < 12; var2++) {
         float var3 = var2 * 0.523599F;
         this.b(
            "halo", var2 % 3 == 0 ? 4 : 6, (float)Math.cos(var3) * 10.0F, (float)Math.sin(var3) * 10.0F, 0.0F, 1, var2 % 3 == 0 ? 3 : 5, 1, 0.0F, 0.0F, var3
         );
      }

      for (int var5 : new int[]{-1, 1}) {
         this.b(var1, 7, var5 * 3, -4.0F, -4.0F, 5, 5, 2, 0.0F, 0.0F, 0.45F * var5);
         this.b(var1, 0, var5 * 3, -4.0F, -5.0F, 4, 3, 1, 0.0F, 0.0F, -0.28F * var5);
         this.b(var1, 4, var5 * 3, -4.0F, -5.7F, 2, 2, 1);
         this.b(var1, 6, var5 * 4, -6.0F, -6.0F, 8, 1, 1, 0.0F, 0.0F, -var5 * 0.46F);
         this.b(var1, 1, var5 * 5, -8.0F, 0.0F, 3, 7, 4, 0.0F, 0.0F, var5 * 0.48F);
         this.b(var1, 3, var5 * 7, -11.0F, 0.0F, 2, 3, 2, 0.0F, 0.0F, var5 * 0.48F);
         String var6 = "arm" + var5;
         String var7 = "wing" + var5;
         String var8 = "leg" + var5;
         this.joint(var6, "root", var5 * 7, 1.0F, 0.0F, 0.0F, 0.0F, 0.0F);
         this.b(var6, 1, 0.0F, 4.0F, 0.0F, 3, 10, 4);
         this.b(var6, 6, 0.0F, 1.0F, 0.0F, 5, 2, 6);
         this.b(var6, 7, 0.0F, 8.0F, -1.0F, 4, 5, 5);
         this.b(var6, 6, 0.0F, 10.0F, -1.0F, 5, 1, 6);
         this.b(var6, 0, 0.0F, 12.0F, -2.0F, 3, 3, 3);
         this.joint(var7, "root", 5 * var5, 3.0F, 4.0F, 0.0F, 0.0F, var5 * 0.2F);
         this.b(var7, 6, var5 * 6, -3.0F, 0.0F, 15, 2, 2, 0.0F, 0.0F, -var5 * 0.63F);

         for (int var9 = 0; var9 < 5; var9++) {
            this.b(var7, var9 % 2 == 0 ? 7 : 2, var5 * (3 + 3 * var9), 4 - var9 * 2, 1.0F + var9 * 0.36F, 3, 15 - var9, 2, 0.0F, 0.0F, -var5 * 0.31F);
            this.b(var7, 3, var5 * (5 + 3 * var9), 11.0F - var9 * 2.5F, 1.0F + var9 * 0.36F, 2, 3, 2, 0.0F, 0.0F, -var5 * 0.31F);
         }

         this.joint(var8, "root", 2.6F * var5, 10.0F, 0.0F, 0.0F, 0.0F, 0.0F);
         this.b(var8, 1, 0.0F, 5.0F, 0.0F, 4, 10, 4);
         this.b(var8, 6, 0.0F, 10.0F, 0.0F, 4, 2, 5);
         this.b(var8, 0, 0.0F, 12.0F, -1.0F, 4, 4, 6);
         this.b("root", 2, var5 * 4, 12.0F, 0.1F, 4, 7, 7, 0.0F, 0.0F, -var5 * 0.21F);
         this.b("root", 6, var5 * 5, 15.0F, -0.09F, 4, 1, 7, 0.0F, 0.0F, -var5 * 0.21F);
      }
   }

   void bloom() {
      this.b("root", 1, 0.0F, 19.0F, 0.0F, 2, 10, 2);
      this.b("root", 5, 0.0F, 21.0F, 0.0F, 5, 4, 5);
      this.joint("bud", "root", 0.0F, 13.0F, 0.0F, 0.0F, 0.0F, 0.0F);
      this.joint("mouth", "root", 0.0F, 14.0F, 0.0F, 0.0F, 0.0F, 0.0F);
      this.b("bud", 6, 0.0F, -1.0F, 0.0F, 5, 3, 5);
      this.b("bud", 7, 0.0F, -3.0F, 0.0F, 3, 2, 3);
      this.b("mouth", 0, 0.0F, 0.0F, 0.0F, 9, 7, 6);
      this.b("mouth", 4, 0.0F, 0.0F, -4.0F, 4, 3, 2);
      this.b("mouth", 0, 0.0F, 0.0F, -5.0F, 1, 3, 1);

      for (int var1 = 0; var1 < 8; var1++) {
         float var2 = var1 * 0.785398F;
         String var3 = "leaf" + var1;
         String var4 = "petal" + var1;
         String var5 = "lip" + var1;
         this.joint(var3, "root", 0.0F, 23.0F, 0.0F, 0.0F, var2, 0.0F);
         this.b(var3, var1 % 2 == 0 ? 1 : 5, 0.0F, -2.0F, -4.0F, 3, 2, 7, -0.45F);
         this.b(var3, 5, 0.0F, -4.0F, -7.0F, 2, 1, 3, -0.6F);
         this.joint(var4, "bud", 0.0F, 0.0F, 0.0F, 0.0F, var2, 0.0F);
         this.b(var4, var1 % 2 == 0 ? 2 : 6, 0.0F, -1.0F, -3.0F, 3, 4, 2, 0.36F);
         this.b(var4, 2, 0.0F, -3.0F, -4.0F, 2, 2, 1, 0.44F);
         this.joint(var5, "mouth", 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, var2);
         this.b(var5, var1 % 2 == 0 ? 6 : 2, 0.0F, -5.0F, -1.0F, 4, 6, 3, -0.5F);
         this.b(var5, 2, 0.0F, -8.0F, 1.0F, 2, 3, 2, -0.55F);
      }

      for (int var10 : new int[]{-1, 1}) {
         String var11 = "jaw" + var10;
         this.joint(var11, "mouth", 0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F);
         this.b(var11, 2, 0.0F, var10 * 3, -5.0F, 11, 4, 9);
         this.b(var11, 0, 0.0F, var10 * 1.3F, -5.0F, 10, 1, 8);
         this.b(var11, 6, 0.0F, var10 * 3, -10.0F, 10, 2, 2);

         for (int var6 = -2; var6 <= 2; var6++) {
            this.b(var11, 7, 2 * var6 + (var10 == 1 ? 0.5F : 0.0F), var10 * 0.1F, -9.0F, 1, Math.abs(var6) == 2 ? 4 : 2, 1, 0.0F, 0.0F, var6 * var10 * 0.15F);
         }
      }
   }

   void shade() {
      this.b("root", 0, 0.0F, 0.0F, 0.0F, 8, 15, 5);
      this.b("root", 1, 0.0F, -5.0F, 0.0F, 12, 6, 6);
      this.b("root", 2, 0.0F, -7.0F, 0.0F, 14, 3, 8);
      this.b("root", 6, 0.0F, -5.0F, -4.0F, 4, 4, 1, 0.0F, 0.0F, 0.785F);
      this.b("root", 4, 0.0F, -5.0F, -5.0F, 2, 2, 1, 0.0F, 0.0F, 0.785F);
      this.joint("head", "root", 0.0F, -8.0F, 0.0F, 0.0F, 0.0F, 0.0F);
      String var1 = "head";
      this.b(var1, 0, 0.0F, -4.0F, 0.0F, 8, 9, 8);
      this.b(var1, 1, 0.0F, -8.0F, 0.0F, 10, 3, 10);
      this.b(var1, 2, 0.0F, -10.0F, 1.0F, 6, 2, 7);
      this.b(var1, 7, 0.0F, -4.0F, -5.0F, 5, 7, 2);
      this.b(var1, 7, 0.0F, 0.0F, -5.0F, 3, 2, 2);
      this.b(var1, 0, 0.0F, -4.0F, -6.0F, 2, 6, 1);
      this.b(var1, 8, 0.0F, -4.0F, -6.7F, 1, 4, 1);

      for (int var2 = 0; var2 < 7; var2++) {
         float var3 = var2 * 0.8976F;
         String var4 = "strip" + var2;
         this.joint(var4, "root", 4.0F * (float)Math.sin(var3), 4.0F, 3.0F * (float)Math.cos(var3), 0.0F, var3, 0.0F);
         int var5 = 11 + var2 * 7 % 8;
         this.b(var4, var2 % 2 == 0 ? 1 : 0, 0.0F, var5 * 0.5F, 1.0F, 4, var5, 2, 0.15F);
         this.b(var4, 2, 0.0F, var5, 2.0F, 3, 3, 2, 0.15F);
         this.b(var4, 3, 0.0F, var5 + 2, 2.0F, 1, 2, 1);
      }

      for (int var12 : new int[]{-1, 1}) {
         this.b(var1, 1, var12 * 4, -4.0F, -3.0F, 2, 9, 6, 0.0F, 0.0F, -var12 * 0.13F);
         this.b(var1, 6, var12 * 4, -7.0F, -5.0F, 2, 6, 2, 0.0F, 0.0F, var12 * 0.65F);
         this.b(var1, 7, var12 * 7, -10.0F, -4.0F, 2, 6, 2, 0.0F, 0.0F, var12 * 0.38F);
         this.b(var1, 7, var12 * 8, -14.0F, -4.0F, 1, 4, 1, 0.0F, 0.0F, -var12 * 0.12F);
         String var6 = "arm" + var12;
         this.joint(var6, "root", 7 * var12, -6.0F, 0.0F, 0.0F, 0.0F, 0.0F);
         this.b(var6, 2, 0.0F, 0.0F, 0.0F, 5, 3, 6, 0.0F, 0.0F, var12 * 0.38F);
         this.b(var6, 0, 0.0F, 4.0F, 0.0F, 2, 8, 3);
         this.b(var6, 6, 0.0F, 8.0F, 0.0F, 4, 2, 4);
         this.b(var6, 1, 0.0F, 13.0F, -1.0F, 3, 8, 3, 0.2F);
         this.b(var6, 3, 0.0F, 16.0F, -2.0F, 4, 1, 4);

         for (int var7 = -1; var7 <= 1; var7++) {
            this.b(var6, 7, var7 * 1.5F, 19.0F, -3.0F, 1, 5 - Math.abs(var7), 1, 0.38F, 0.0F, -var7 * 0.13F);
         }

         for (int var13 = 0; var13 < 3; var13++) {
            String var8 = "shard" + var12 + "_" + var13;
            this.joint(var8, "root", var12 * (11 + var13), -7 + var13 * 5, 1.0F, 0.0F, 0.0F, var12 * 0.65F);
            this.b(var8, var13 == 0 ? 3 : 2, 0.0F, 0.0F, 0.0F, 3, 3, 2);
            this.b(var8, 4, 0.0F, 0.0F, -1.0F, 1, 1, 1);
         }
      }
   }

   record Box(String parent, int u, int v, int material, float x, float y, float z, int w, int h, int d, float pitch, float yaw, float roll) {
   }

   record Joint(String name, String parent, float x, float y, float z, float pitch, float yaw, float roll) {
   }
}
