package dev.bt;

record RelayAim(float yaw, float pitch) {
   static RelayAim towards(double var0, double var2, double var4) {
      double var6 = Math.hypot(var0, var4);
      return new RelayAim(var6 == 0.0 ? 0.0F : (float)Math.atan2(-var0, -var4), (float)Math.atan2(var2, var6));
   }
}
