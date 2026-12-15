package dev.bt;

// The aperture of the unrotated block model points north (-Z).
record RelayAim(float yaw, float pitch) {
    static RelayAim towards(double dx,double dy,double dz){
        double flat=Math.hypot(dx,dz);
        return new RelayAim(flat==0?0:(float)Math.atan2(-dx,-dz),(float)Math.atan2(dy,flat));
    }
}
