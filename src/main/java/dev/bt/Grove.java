package dev.bt;

import java.util.*;
import com.leclowndu93150.thaumaturge.api.aura.AuraHelper;
import com.leclowndu93150.thaumaturge.api.wands.WandRod;
import com.leclowndu93150.thaumaturge.content.wands.ItemWand;
import com.leclowndu93150.thaumaturge.registry.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.*;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.neoforge.registries.DeferredBlock;
import velrondevs.botania.api.mana.ManaPool;

enum Grove {
    MANA("mana_tree",150,"thalassite","ice",0x3feafa),
    WILLOW("astral_willow",200,"aurite","silverwood",0xcebbff),
    BALANCE("balance_tree",250,"aurite","greatwood",0x71efaa),
    VOID("void_oak",300,"thalassite","obsidian",0xc863ff);
    static final TagKey<Biome> TAINT=TagKey.create(Registries.BIOME,Identifier.fromNamespaceAndPath("thaumaturge","is_tainted"));
    final String id,cap,texture;
    final int vis,color;
    DeferredBlock<RotatedPillarBlock> log;
    DeferredBlock<LeavesBlock> leaves;
    DeferredBlock<SaplingBlock> sapling;
    Grove(String id,int vis,String cap,String texture,int color){
        this.id=id;this.vis=vis;this.cap=cap;this.texture=texture;this.color=color;
    }
    Identifier key(String suffix){return Identifier.fromNamespaceAndPath(Bridge.ID,id+suffix);}
    static void register(){for(var tree:values())tree.setup();}
    void setup(){
        var grower=new TreeGrower(key("").toString(),Optional.empty(),
            Optional.of(ResourceKey.create(Registries.CONFIGURED_FEATURE,key(""))),Optional.empty());
        log=Bridge.BLOCKS.registerBlock(id+"_log",props->new RotatedPillarBlock(props){
            @Override protected void tick(BlockState state,ServerLevel l,BlockPos p,RandomSource random){
                pulse(l,p);
            }
        },()->Block.Properties.ofFullCopy(Blocks.OAK_LOG));
        leaves=Bridge.BLOCKS.registerBlock(id+"_leaves",p->new net.minecraft.world.level.block.TintedParticleLeavesBlock(.01f,p),()->Block.Properties.ofFullCopy(Blocks.OAK_LEAVES));
        sapling=Bridge.BLOCKS.registerBlock(id+"_sapling",props->new SaplingBlock(grower,props){
            @Override protected boolean mayPlaceOn(BlockState s,BlockGetter l,BlockPos p){
                return super.mayPlaceOn(s,l,p) || Grove.this==VOID && tainted(s);
            }
            @Override protected boolean canSurvive(BlockState s,LevelReader l,BlockPos p){
                return soil(l,p);
            }
        },()->Block.Properties.ofFullCopy(Blocks.OAK_SAPLING));
        Bridge.ITEMS.registerSimpleBlockItem(log);
        Bridge.ITEMS.registerSimpleBlockItem(leaves);
        Bridge.ITEMS.registerSimpleBlockItem(sapling);
        Bridge.ITEMS.registerSimpleItem(id+"_branch");
        Bridge.RODS.register(id+"_wand",()->new WandRod(vis,20,Bridge.texture("rod_"+texture),(stack,player)->{},true,false,true));
        Wildflowers.FEATURES.register(id,()->new Feature<NoneFeatureConfiguration>(NoneFeatureConfiguration.CODEC){
            public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> c){return grow(c.level(),c.origin(),c.random());}
        });
    }
    ItemStack wand(){
        var item=ItemWand.create(TTItems.WAND.get(),TTWandParts.caps().getValue(Identifier.fromNamespaceAndPath(Bridge.ID,cap)),
            TTWandParts.rods().getValue(key("_wand")),false);
        item.set(net.minecraft.core.component.DataComponents.ITEM_NAME,Component.translatable("item."+Bridge.ID+"."+id+"_wand"));
        return item;
    }
    boolean tainted(BlockState s){return s.getBlock() instanceof com.leclowndu93150.thaumaturge.content.taint.block.BlockTaintSoil;}
    boolean soil(LevelReader l,BlockPos p){
        var s=l.getBlockState(p.below());
        if(this==VOID)return tainted(s) || s.is(BlockTags.SUBSTRATE_OVERWORLD) && l.getBiome(p).is(TAINT);
        return s.is(BlockTags.SUBSTRATE_OVERWORLD) && !l.getBiome(p).is(TAINT);
    }
    boolean grow(WorldGenLevel l,BlockPos p,RandomSource r){
        if(p.getY()<=l.getMinY() || !soil(l,p) || p.getY()+10>=l.getMaxY())return false;
        int h=(this==WILLOW?7:this==VOID?5:6)+r.nextInt(2);
        Map<BlockPos,Integer> canopy=new LinkedHashMap<>();
        for(int y=h-3;y<=h+1;y++){
            int rad=y==h+1?1:y==h?2:this==WILLOW?3:2;
            for(int x=-rad;x<=rad;x++)for(int z=-rad;z<=rad;z++){
                int dist=Math.abs(x)+Math.abs(z);
                if(dist==0 && y<h || dist>rad+1 || dist==rad+1 && r.nextInt(4)==0)continue;
                var q=p.offset(x,y,z);
                canopy.put(q,dist+Math.max(0,y-h+1));
                if(this==WILLOW && y==h-3 && dist==3 && r.nextBoolean()){
                    int length=1+r.nextInt(3);
                    for(int i=1;i<=length;i++)canopy.put(q.below(i),dist+i);
                }
            }
        }
        for(int y=0;y<h;y++)if(!free(l,p.above(y)))return false;
        for(var q:canopy.keySet())if(!free(l,q))return false;
        for(int y=0;y<h;y++)l.setBlock(p.above(y),log.get().defaultBlockState(),3);
        canopy.forEach((q,d)->l.setBlock(q,leaves.get().defaultBlockState().setValue(LeavesBlock.DISTANCE,d),3));
        if(this!=VOID)l.scheduleTick(p,log.get(),100);
        return true;
    }
    boolean free(WorldGenLevel l,BlockPos p){
        var s=l.getBlockState(p);
        return s.isAir() || s.is(Blocks.SHORT_GRASS) || s.is(Blocks.SNOW) ||
            this==VOID && s.getBlock() instanceof com.leclowndu93150.thaumaturge.content.taint.block.BlockTaintFibre;
    }
    void pulse(ServerLevel l,BlockPos p){
        int h=1;
        while(h<10 && l.getBlockState(p.above(h)).is(log.get()))h++;
        if(h<5 || !l.getBlockState(p.above(h)).is(leaves.get()))return;
        l.scheduleTick(p,log.get(),100);
        if(l.hasNeighborSignal(p))return;
        if(this==WILLOW){
            for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++){
                var q=p.offset(x*16,0,z*16);
                if(l.hasChunkAt(q) && AuraHelper.canAcceptVis(l,q,1))AuraHelper.addVis(l,q,1);
            }
        }else{
            if(this==BALANCE)AuraHelper.drainFlux(l,p,1,false);
            for(var q:BlockPos.betweenClosed(p.offset(-5,-2,-5),p.offset(5,2,5))){
                if(!l.hasChunkAt(q) || !l.getBlockState(q).hasBlockEntity())continue;
                var be=l.getBlockEntity(q);
                if(this==MANA && be instanceof ManaPool pool && !pool.isFull()){
                    pool.receiveMana(Math.min(250,pool.getMaxMana()-pool.getCurrentMana()));
                    be.setChanged();
                }
                if(this==BALANCE && be instanceof ManaBloom bloom)bloom.balanceUntil=l.getGameTime()+105;
            }
        }
        l.sendParticles(FlowerDust.dust(color,1f),p.getX()+.5,p.getY()+h-.5,p.getZ()+.5,6,1,.6,1,.03);
    }
}


