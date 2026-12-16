package dev.bt;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.*;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import velrondevs.botania.api.mana.ManaItemHandler;

final class NoctTools extends Item {
    static final List<String> KINDS=List.of("pickaxe","shovel","axe","sword","multitool");
    private static final int[] SIZES={1,3,5,10};
    private final String kind;
    private final boolean charged;
    private static final String MODE="bt_mode";
    private static final int BLOCK_COST=25, HIT_COST=100;
    static void register(){
        for(String kind:KINDS) for(boolean charged:new boolean[]{false,true})
            Bridge.ITEMS.registerItem((charged?"charged_":"")+"noctalium_"+kind,pr->new NoctTools(pr,kind,charged));
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST,NoctTools::breaking);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST,NoctTools::attacking);
        NeoForge.EVENT_BUS.addListener(NoctTools::finish);
    }
    private static ItemAttributeModifiers attributes(String kind,boolean longReach) {
        int damage=switch(kind) {
            case "sword","multitool" -> longReach?12:20;
            case "axe" -> 11;
            default -> 7;
        };
        var builder=ItemAttributeModifiers.builder()
            .add(Attributes.ATTACK_DAMAGE,new AttributeModifier(BASE_ATTACK_DAMAGE_ID,damage-1,
                AttributeModifier.Operation.ADD_VALUE),EquipmentSlotGroup.MAINHAND)
            .add(Attributes.ATTACK_SPEED,new AttributeModifier(BASE_ATTACK_SPEED_ID,kind.equals("axe")?-3:-2.4,
                AttributeModifier.Operation.ADD_VALUE),EquipmentSlotGroup.MAINHAND);
        if(longReach) builder.add(Attributes.ENTITY_INTERACTION_RANGE,new AttributeModifier(
            Identifier.fromNamespaceAndPath(Bridge.ID,"reach"),2,AttributeModifier.Operation.ADD_VALUE),
            EquipmentSlotGroup.MAINHAND);
        return builder.build();
    }
    private static Properties props(Properties pr,String kind,boolean charged){
        var rules=new ArrayList<Tool.Rule>();
        rules.add(Tool.Rule.deniesDrops(net.minecraft.core.registries.BuiltInRegistries.acquireBootstrapRegistrationLookup(net.minecraft.core.registries.BuiltInRegistries.BLOCK).getOrThrow(BlockTags.INCORRECT_FOR_NETHERITE_TOOL)));
        boolean multi=kind.equals("multitool");
        if(multi||kind.equals("pickaxe")) rules.add(Tool.Rule.minesAndDrops(net.minecraft.core.registries.BuiltInRegistries.acquireBootstrapRegistrationLookup(net.minecraft.core.registries.BuiltInRegistries.BLOCK).getOrThrow(BlockTags.MINEABLE_WITH_PICKAXE),14));
        if(multi||kind.equals("shovel")) rules.add(Tool.Rule.minesAndDrops(net.minecraft.core.registries.BuiltInRegistries.acquireBootstrapRegistrationLookup(net.minecraft.core.registries.BuiltInRegistries.BLOCK).getOrThrow(BlockTags.MINEABLE_WITH_SHOVEL),14));
        if(multi||kind.equals("axe")) rules.add(Tool.Rule.minesAndDrops(net.minecraft.core.registries.BuiltInRegistries.acquireBootstrapRegistrationLookup(net.minecraft.core.registries.BuiltInRegistries.BLOCK).getOrThrow(BlockTags.MINEABLE_WITH_AXE),14));
        if(multi||kind.equals("sword")) rules.add(Tool.Rule.minesAndDrops(net.minecraft.core.HolderSet.direct(net.minecraft.world.level.block.Blocks.COBWEB.builtInRegistryHolder()),15));
        return pr.stacksTo(1).rarity(charged?Rarity.EPIC:Rarity.RARE)
            .component(DataComponents.UNBREAKABLE,net.minecraft.util.Unit.INSTANCE)
            .component(DataComponents.TOOL,new Tool(rules,1,0,true)).attributes(attributes(kind,false));
    }
    private NoctTools(Properties pr,String kind,boolean charged){super(props(pr,kind,charged));this.kind=kind;this.charged=charged;}
    private int count(){return switch(kind){case "multitool"->6;case "sword","axe"->2;default->4;};}
    private int mode(ItemStack s) {
        return Math.floorMod(s.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getIntOr(MODE,0),count());
    }
    private boolean reach(int m){return kind.equals("sword")&&m==1 || kind.equals("multitool")&&m==5;}
    private boolean fell(int m){return kind.equals("axe")&&m==1 || kind.equals("multitool")&&m==4;}
    private Component label(int m){
        if(reach(m))return Component.translatable("bt.mode.reach");
        if(fell(m))return Component.translatable("bt.mode.fell");
        if(kind.equals("sword"))return Component.translatable("bt.mode.sword");
        int n=SIZES[m];
        return Component.translatable("bt.mode.size",n,n);
    }
    private void cycle(Player p,ItemStack s) {
        if(p.level().isClientSide())return;
        int m=(mode(s)+1)%count();
        CustomData.update(DataComponents.CUSTOM_DATA,s,tag->tag.putInt(MODE,m));
        if(kind.equals("sword")||kind.equals("multitool"))
            s.set(DataComponents.ATTRIBUTE_MODIFIERS,attributes(kind,reach(m)));
        p.sendOverlayMessage(label(m));
    }
    @Override public InteractionResult use(Level level,Player p,InteractionHand hand){
        ItemStack s=p.getItemInHand(hand);
        if(!p.isShiftKeyDown())return InteractionResult.PASS;
        cycle(p,s);
        return InteractionResult.SUCCESS;
    }
    @Override public InteractionResult useOn(UseOnContext ctx){
        if(ctx.getPlayer()==null || !ctx.getPlayer().isShiftKeyDown()) return InteractionResult.PASS;
        cycle(ctx.getPlayer(),ctx.getItemInHand());
        return InteractionResult.SUCCESS;
    }
    @Override public boolean isFoil(ItemStack s){return charged || super.isFoil(s);}
    @Override public void appendHoverText(ItemStack s,TooltipContext ctx,net.minecraft.world.item.component.TooltipDisplay td,java.util.function.Consumer<Component> lines,TooltipFlag flags){
        lines.accept(label(mode(s)));
        lines.accept(Component.translatable(charged?"bt.tool.free":"bt.tool.mana"));
        lines.accept(Component.translatable("bt.tool.switch"));
    }
    private boolean pay(ServerPlayer p,ItemStack stack,int cost) {
        if(charged || p.isCreative() || ManaItemHandler.instance().requestManaExact(stack,p,cost,true))return true;
        p.sendOverlayMessage(Component.translatable("bt.tool.empty",cost));
        return false;
    }
    private static void attacking(AttackEntityEvent event) {
        if(event.getEntity() instanceof ServerPlayer p && !event.isCanceled()){
            ItemStack s=p.getMainHandItem();
            if(s.getItem() instanceof NoctTools tool && !tool.pay(p,s,HIT_COST))event.setCanceled(true);
        }
    }

    private record Job(ServerLevel level,BlockPos origin,BlockState initial,ItemStack tool,int mode,
                       ArrayDeque<BlockPos> targets,boolean tree){}
    private static final Map<ServerPlayer,Job> jobs=new WeakHashMap<>();
    private static final Set<ServerPlayer> running=new HashSet<>();
    private static void breaking(net.neoforged.neoforge.event.level.block.BreakBlockEvent e){
        if(e.isCanceled() || !(e.getPlayer() instanceof ServerPlayer p))return;
        ItemStack s=p.getMainHandItem();
        if(!(s.getItem() instanceof NoctTools tool))return;
        if(!tool.pay(p,s,BLOCK_COST)){e.setCanceled(true);return;}
        if(running.contains(p))return;
        int m=tool.mode(s);
        if(m==0 || tool.reach(m) || p.isShiftKeyDown())return;
        BlockPos origin=e.getPos().immutable();
        var world=p.level();
        var state=e.getState();
        boolean tree=tool.fell(m);
        ArrayDeque<BlockPos> targets;
        if(tree){
            if(!state.is(BlockTags.LOGS) || state.hasBlockEntity()) return;
            targets=tree(world,origin,state);
        }else {
            if(!s.isCorrectToolForDrops(state))return;
            var hit=p.pick(p.blockInteractionRange()+1,1,false);
            var face=hit instanceof BlockHitResult bh && bh.getBlockPos().equals(origin)?
                bh.getDirection():Direction.getApproximateNearest(p.getLookAngle().x,p.getLookAngle().y,p.getLookAngle().z);
            targets=MiningPlane.plane(origin,face.getAxis(),SIZES[m]);
        }
        if(!targets.isEmpty())jobs.put(p,new Job(world,origin,state,s,m,targets,tree));
    }
    private static ArrayDeque<BlockPos> tree(ServerLevel world,BlockPos root,BlockState initial){
        var checked=new HashSet<BlockPos>();
        var search=new ArrayDeque<BlockPos>();
        var logs=new ArrayDeque<BlockPos>();
        boolean crown=false;
        checked.add(root);search.add(root);
        while(!search.isEmpty() && logs.size()<511){
            BlockPos center=search.remove();
            for(BlockPos current:BlockPos.betweenClosed(center.offset(-1,-1,-1),center.offset(1,1,1))){
                if(Math.abs(current.getX()-root.getX())>9 || Math.abs(current.getZ()-root.getZ())>9 ||
                   current.getY()<root.getY()-2 || current.getY()>root.getY()+48 || !world.hasChunkAt(current))continue;
                BlockPos q=current.immutable();
                if(!checked.add(q))continue;
                var st=world.getBlockState(q);
                if(st.is(BlockTags.LEAVES) && !st.getOptionalValue(BlockStateProperties.PERSISTENT).orElse(false))
                    crown=true;
                if(st.is(initial.getBlock()) && !st.hasBlockEntity() && logs.size()<511){
                    logs.add(q);search.add(q);
                }
            }
        }
        if(!crown)logs.clear();
        return logs;
    }
    private static void finish(PlayerTickEvent.Post e){
        if(!(e.getEntity() instanceof ServerPlayer p))return;
        Job job=jobs.remove(p);
        if(job==null || !p.isAlive() || p.isSpectator() || p.level()!=job.level ||
            p.getMainHandItem()!=job.tool || !(job.tool.getItem() instanceof NoctTools tool) ||
            tool.mode(job.tool)!=job.mode || !p.blockPosition().closerThan(job.origin,10) ||
            job.level.getBlockState(job.origin).is(job.initial.getBlock()))return;
        running.add(p);
        try{
            int limit=100;
            while(!job.targets.isEmpty() && limit-->0){
                if(p.getMainHandItem()!=job.tool) return;
                BlockPos q=job.targets.remove();
                ServerLevel world=job.level;
                if(!world.hasChunkAt(q) || !world.getWorldBorder().isWithinBounds(q) || !world.mayInteract(p,q))continue;
                var st=world.getBlockState(q);
                if(st.isAir() || st.hasBlockEntity() || st.getDestroySpeed(world,q)<0 ||
                   !(job.tool.isCorrectToolForDrops(st) || (job.tree && !st.requiresCorrectToolForDrops())) || (job.tree && !st.is(job.initial.getBlock())))continue;
                if(!tool.charged && !p.isCreative() &&
                   !ManaItemHandler.instance().requestManaExact(job.tool,p,BLOCK_COST,false))return;
                p.gameMode.destroyBlock(q);
            }
            if(!job.targets.isEmpty())jobs.put(p,job);
        }finally{running.remove(p);}
    }
}

final class MiningPlane {
    private MiningPlane(){}
    static ArrayDeque<BlockPos> plane(BlockPos origin,Direction.Axis normal,int size){
        var result=new ArrayDeque<BlockPos>();
        int lo=-(size/2);
        // Work from the centre out, so a partially funded operation stays contiguous.
        for(int ring=1;ring<=size/2;ring++)
            for(int i=lo;i<lo+size;i++) for(int j=lo;j<lo+size;j++){
                if(Math.max(Math.abs(i),Math.abs(j))!=ring)continue;
                result.add(switch(normal){
                    case X -> origin.offset(0,i,j);
                    case Y -> origin.offset(i,0,j);
                    case Z -> origin.offset(i,j,0);
                });
            }
        return result;
    }
}
