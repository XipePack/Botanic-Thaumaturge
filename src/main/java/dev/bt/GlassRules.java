package dev.bt;

final class GlassRules {
    enum Cell {
        OPEN(1), GLASS(2), MANA(3), ELF(4), LOG(1), DOOR(1), MISSING(1);
        final int power;
        Cell(int power){this.power=power;}
        boolean glass(){return power>1;}
    }
    interface Grid { Cell at(int x,int y,int z); }

    static int chance(int base,int power){return Math.min(1000,base*power);}

    // Coordinates are relative to the first flower. Stop at unloaded chunks.
    static int edge(Grid grid,int dx,int dz){
        for(int i=1;;i++){
            Cell bottom=grid.at(i*dx,0,i*dz);
            if(bottom==Cell.MISSING)return 0;
            if(bottom.glass() || bottom==Cell.DOOR)return i;
            if(!grid.at(i*dx,2,i*dz).glass())return 0;
        }
    }

    static int multiplier(Grid grid,int mateX,int mateZ){
        int result=grid.at(0,2,0).power;
        if(result==1)return 1;
        int left=-edge(grid,-1,0),right=edge(grid,1,0);
        if(left==0||right==0||right-left<3||mateX<=left||mateX>=right)return 1;
        int front=-edge(grid,0,-1),back=edge(grid,0,1);
        if(front==0||back==0||back-front<3||mateZ<=front||mateZ>=back)return 1;
        for(int x=left;x<=right;x++)for(int z=front;z<=back;z++){
            boolean side=x==left||x==right,end=z==front||z==back;
            if(!side&&!end){
                result=Math.min(result,grid.at(x,2,z).power);
                if(result==1)return 1;
                continue;
            }
            Cell a=grid.at(x,0,z),b=grid.at(x,1,z);
            if(a.glass()&&b.glass()){
                result=Math.min(result,Math.min(a.power,b.power));
                continue;
            }
            if(side&&end ? a==Cell.LOG&&b==Cell.LOG : a==Cell.DOOR&&b==Cell.DOOR)continue;
            return 1;
        }
        return result;
    }
}

