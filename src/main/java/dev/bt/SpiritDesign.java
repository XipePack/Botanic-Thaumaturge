package dev.bt;

final class SpiritDesign extends FaunaDesign {
   SpiritDesign(String var1) {
      switch (var1) {
         case "flower_fairy":
            this.fairy();
            break;
         case "astral_deer":
            this.stag();
            break;
         case "mana_dragon":
            this.drake();
            break;
         case "flux_parasite":
            this.mite();
            break;
         case "void_watcher":
            this.watcher();
            break;
         default:
            throw new IllegalArgumentException(var1);
      }
   }

   void fairy() {
      this.joint("head", "root", 0.0F, 15.0F, 0.0F, 0.0F, 0.0F, 0.0F);
      this.b("head", 7, 0.0F, 0.0F, 0.0F, 5, 4, 4, new float[0]);
      this.b("head", 1, 0.0F, -2.0F, 0.0F, 6, 2, 5, new float[0]);
      this.b("head", 5, 0.0F, 0.0F, 2.0F, 5, 5, 1, new float[0]);
      this.b("root", 5, 0.0F, 18.0F, 0.0F, 3, 4, 3, new float[0]);
      this.b("root", 8, 0.0F, 17.8F, -1.7F, 1, 1, 1, new float[]{0.0F, 0.0F, 0.78F});

      for (int var1 = 0; var1 < 6; var1++) {
         float var2 = var1 * 1.0472F;
         float var3 = (float)Math.sin(var2);
         float var4 = (float)Math.cos(var2);
         this.b("root", 2, var3 * 2.0F, 20.0F, var4 * 2.0F, 2, 3, 1, new float[]{0.6F, var2, 0.0F});
         this.b("head", 2, var3 * 2.0F, -3.0F, var4 * 2.0F, 2, 2, 1, new float[]{-0.65F, var2, 0.0F});
      }

      this.b("head", 6, 0.0F, -3.6F, 0.0F, 2, 1, 2, new float[0]);

      for (int var9 : new int[]{-1, 1}) {
         this.b("head", 0, var9 * 1.3F, 0.2F, -2.0F, 1, 2, 1, new float[0]);
         this.b("head", 4, var9 * 1.3F, 0.6F, -2.1F, 1, 1, 1, new float[0]);
         this.b("head", 5, var9 * 2.7F, -0.5F, -1.0F, 1, 3, 2, new float[]{0.0F, 0.0F, 0.3F * var9});
         this.b("root", 7, var9 * 2.4F, 18.0F, 0.0F, 1, 3, 1, new float[]{0.0F, 0.0F, -var9 * 0.5F});
         this.b("root", 1, var9, 22.0F, 0.0F, 1, 3, 1, new float[]{-0.25F});
         String var5 = "wing" + var9;
         this.joint(var5, "root", var9, 17.0F, 1.5F, 0.0F, 0.0F, 0.0F);
         this.b(var5, 3, 3 * var9, -2.0F, 0.0F, 6, 3, 1, new float[]{0.0F, 0.0F, -0.55F * var9});
         this.b(var5, 4, 5 * var9, -4.0F, 0.0F, 3, 1, 1, new float[]{0.0F, 0.0F, -0.55F * var9});
         this.b(var5, 3, 2 * var9, 1.0F, 0.0F, 4, 2, 1, new float[]{0.0F, 0.0F, 0.45F * var9});
         this.b(var5, 8, 4 * var9, 2.0F, 0.0F, 1, 1, 1, new float[0]);
      }
   }

   void stag() {
      this.b("root", 1, 0.0F, 8.0F, 0.0F, 10, 10, 19, new float[0]);
      this.b("root", 2, 0.0F, 6.0F, 0.0F, 11, 5, 17, new float[0]);
      this.b("root", 7, 0.0F, 11.0F, -7.0F, 7, 5, 5, new float[]{0.25F});
      this.b("root", 1, 0.0F, 2.0F, -9.0F, 7, 13, 7, new float[]{0.38F});
      this.b("root", 6, 0.0F, 1.0F, -9.6F, 8, 2, 8, new float[]{0.38F});
      this.b("root", 8, 0.0F, 2.0F, -14.0F, 2, 2, 1, new float[]{0.0F, 0.0F, 0.78F});
      this.b("root", 7, 0.0F, 6.0F, 10.0F, 3, 6, 3, new float[]{-0.55F});
      this.joint("head", "root", 0.0F, -5.0F, -11.0F, 0.0F, 0.0F, 0.0F);
      this.b("head", 2, 0.0F, 0.0F, 0.0F, 7, 7, 8, new float[0]);
      this.b("head", 7, 0.0F, 2.0F, -5.0F, 5, 4, 5, new float[]{0.23F});
      this.b("head", 0, 0.0F, 1.0F, -7.0F, 4, 2, 2, new float[0]);
      this.b("head", 6, 0.0F, -1.0F, -4.0F, 2, 2, 1, new float[]{0.0F, 0.0F, 0.78F});

      for (int var4 : new int[]{-1, 1}) {
         this.b("head", 4, 3 * var4, 0.2F, -3.8F, 1, 2, 1, new float[0]);
         this.b("head", 1, 5 * var4, -2.0F, 1.0F, 5, 2, 3, new float[]{0.0F, 0.0F, -var4 * 0.48F});
         this.b("head", 3, 3 * var4, -5.0F, 0.0F, 2, 6, 2, new float[]{0.22F, 0.0F, var4 * 0.38F});
         this.b("head", 4, 6 * var4, -8.0F, 1.0F, 2, 7, 2, new float[]{-0.26F, 0.0F, var4 * 0.8F});
         this.b("head", 8, 8 * var4, -12.0F, 2.0F, 1, 5, 1, new float[]{-0.15F, 0.0F, var4 * 0.12F});

         for (int var5 = 0; var5 < 2; var5++) {
            this.b("head", 4, (4 + var5 * 2) * var4, -9 - var5, 0.0F, 1, 5, 1, new float[]{0.5F, 0.0F, -var4 * 0.22F});
            this.b("head", 8, (3.5F + var5 * 2) * var4, -11 - var5, -1.0F, 1, 1, 1, new float[0]);
         }

         for (int var10 = 0; var10 < 6; var10++) {
            double var6 = var10 * 1.5;
            this.b("root", 8, 5.55F * var4, 6.0F + (float)Math.sin(var6), var10 * 2.5F - 6.0F, 1, 1, 1, new float[0]);
            if (var10 < 5) {
               this.b(
                  "root",
                  4,
                  5.56F * var4,
                  6.0F + 0.5F * (float)(Math.sin(var6) + Math.sin(var6 + 1.5)),
                  var10 * 2.5F - 4.75F,
                  1,
                  1,
                  2,
                  new float[]{-0.46F * (float)Math.cos(var6 + 0.75)}
               );
            }
         }

         for (int var8 : new int[]{-1, 1}) {
            String var9 = "leg" + var4 + "_" + var8;
            this.joint(var9, "root", var4 * 3, 10.0F, var8 * 6, 0.0F, 0.0F, 0.0F);
            this.b(var9, 1, 0.0F, 2.0F, 0.0F, 4, 6, 5, new float[0]);
            this.b(var9, 2, 0.0F, 8.0F, 0.0F, 2, 9, 2, new float[0]);
            this.b(var9, 6, 0.0F, 10.0F, 0.0F, 3, 1, 3, new float[0]);
            this.b(var9, 0, 0.0F, 13.0F, -0.5F, 3, 2, 4, new float[0]);
         }
      }
   }

   void drake() {
      this.b("root", 1, 0.0F, 17.0F, 0.0F, 7, 7, 10, new float[0]);
      this.b("root", 7, 0.0F, 19.0F, -1.0F, 6, 4, 9, new float[0]);
      this.joint("head", "root", 0.0F, 14.0F, -5.0F, 0.0F, 0.0F, 0.0F);
      this.b("head", 2, 0.0F, 0.0F, 0.0F, 8, 7, 7, new float[0]);
      this.b("head", 1, 0.0F, 1.0F, -4.0F, 6, 3, 4, new float[0]);
      this.b("head", 7, 0.0F, 2.7F, -4.0F, 5, 1, 4, new float[0]);
      this.b("head", 8, 0.0F, -2.0F, -3.6F, 2, 2, 1, new float[]{0.0F, 0.0F, 0.78F});

      for (int var4 : new int[]{-1, 1}) {
         this.b("head", 0, 3 * var4, 0.0F, -3.5F, 2, 3, 1, new float[0]);
         this.b("head", 4, 3 * var4, 0.4F, -3.7F, 1, 2, 1, new float[0]);
         this.b("head", 6, 3 * var4, -4.0F, 2.0F, 2, 5, 2, new float[]{-0.65F, 0.0F, var4 * 0.3F});
         this.b("head", 3, 4.5F * var4, 0.0F, 1.0F, 1, 3, 5, new float[]{-0.4F, 0.0F, var4 * 0.4F});
         String var5 = "wing" + var4;
         this.joint(var5, "root", 3 * var4, 15.0F, 0.0F, 0.0F, 0.0F, 0.0F);

         for (int var6 = 0; var6 < 3; var6++) {
            this.b(var5, 3, (5 - var6) * var4, -2 + var6, 2 * var6, 9 - var6 * 2, 1, 2, new float[]{0.0F, 0.0F, -var4 * 0.45F});
            this.b(var5, 4, (9 - 2 * var6) * var4, -4 + 2 * var6, 2 * var6, 2, 1, 2, new float[0]);
         }

         this.b(var5, 6, 5 * var4, -2.3F, -1.0F, 11, 1, 1, new float[]{0.0F, 0.0F, -var4 * 0.45F});

         for (int var9 : new int[]{-1, 1}) {
            this.b("root", 2, var4 * 3, 20.0F, 3 * var9, 3, 4, 3, new float[]{-0.3F});
            this.b("root", 7, var4 * 3, 22.0F, 3 * var9, 2, 1, 3, new float[0]);
         }
      }

      for (int var10 = 0; var10 < 4; var10++) {
         this.joint("tail" + var10, var10 == 0 ? "root" : "tail" + (var10 - 1), 0.0F, var10 == 0 ? 17.0F : 0.0F, var10 == 0 ? 4.0F : 3.0F, -0.13F, 0.0F, 0.0F);
         this.b("tail" + var10, var10 == 3 ? 4 : 1, 0.0F, 0.0F, 1.5F, 4 - var10, 4 - var10, 4, new float[0]);
         this.b("tail" + var10, 4, 0.0F, -2.0F + var10 * 0.4F, 1.0F, 1, 2, 2, new float[]{0.45F});
      }
   }

   void mite() {
      this.b("root", 0, 0.0F, 18.0F, -3.0F, 9, 6, 7, new float[0]);
      this.b("root", 1, 0.0F, 16.0F, 4.0F, 11, 9, 10, new float[0]);
      this.b("root", 2, 0.0F, 12.0F, 4.0F, 9, 3, 8, new float[0]);
      this.b("root", 4, 0.0F, 11.0F, 4.0F, 4, 2, 4, new float[]{0.0F, 0.785F, 0.0F});

      for (int var4 : new int[]{-1, 1}) {
         this.b("root", 6, 2 * var4, 21.0F, -7.0F, 2, 5, 2, new float[]{0.45F, 0.0F, -var4 * 0.28F});
         this.b("root", 4, 2 * var4, 17.0F, -6.7F, 2, 2, 1, new float[0]);

         for (int var5 = 0; var5 < 3; var5++) {
            this.b("root", 8, (1 + var5) * var4, 15.5F, -6.6F, 1, 1, 1, new float[0]);
            this.b("root", 3, (3 + var5) * var4, 13 + var5, 4.0F, 1, 2, 8, new float[]{0.0F, 0.0F, var4 * 0.5F});
         }

         for (int var7 = 0; var7 < 4; var7++) {
            String var6 = "leg" + var4 + "_" + var7;
            this.joint(var6, "root", 4 * var4, 18.0F, -4 + var7 * 3, 0.0F, var4 * (0.8F - var7 * 0.53F), 0.0F);
            this.b(var6, 1, 3 * var4, -2.0F, 0.0F, 8, 2, 2, new float[]{0.0F, 0.0F, -var4 * 0.55F});
            this.b(var6, 4, 6 * var4, -4.0F, 0.0F, 2, 2, 2, new float[0]);
            this.b(var6, 0, 7.5F * var4, 1.0F, 0.0F, 2, 10, 2, new float[]{0.0F, 0.0F, -var4 * 0.29F});
         }
      }
   }

   void watcher() {
      this.joint("head", "root", 0.0F, 10.0F, 0.0F, 0.0F, 0.0F, 0.0F);
      this.b("head", 1, 0.0F, 0.0F, 0.0F, 11, 11, 8, new float[]{0.0F, 0.0F, 0.785F});
      this.b("head", 3, 0.0F, 0.0F, -4.0F, 9, 9, 1, new float[]{0.0F, 0.0F, 0.785F});
      this.b("head", 7, 0.0F, 0.0F, -4.7F, 10, 5, 1, new float[0]);
      this.b("head", 4, 0.0F, 0.0F, -5.0F, 5, 6, 1, new float[0]);
      this.b("head", 0, 0.0F, 0.0F, -5.7F, 2, 5, 1, new float[0]);
      this.b("head", 8, -1.0F, -1.0F, -6.0F, 1, 1, 1, new float[0]);
      this.joint("halo", "root", 0.0F, 10.0F, 1.0F, 0.0F, 0.0F, 0.0F);

      for (int var1 = 0; var1 < 8; var1++) {
         float var2 = var1 * 0.785398F;
         float var3 = (float)Math.sin(var2);
         float var4 = -((float)Math.cos(var2));
         this.b("halo", 6, 10.0F * var3, 10.0F * var4, 0.0F, 7, 1, 2, new float[]{0.0F, 0.0F, var2});
         this.b("halo", 2, 11.0F * var3, 11.0F * var4, 0.0F, 3, 4, 3, new float[]{0.0F, 0.0F, var2});
         this.b("halo", 8, 11.0F * var3, 11.0F * var4, -1.7F, 1, 2, 1, new float[]{0.0F, 0.0F, var2});
      }

      for (int var5 = -2; var5 <= 2; var5++) {
         String var6 = "veil" + var5;
         this.joint(var6, "root", var5 * 2.4F, 14.0F, 0.0F, 0.0F, 0.0F, 0.0F);
         this.b(var6, 1, 0.0F, 4.0F, 0.0F, 2, 10 - Math.abs(var5) * 2, 2, new float[0]);
         this.b(var6, 4, 0.0F, 9 - Math.abs(var5), 0.0F, 1, 2, 1, new float[0]);
      }
   }
}
