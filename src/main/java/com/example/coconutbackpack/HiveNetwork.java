package com.example.coconutbackpack;

import java.util.*;
import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.*;
import net.minecraftforge.network.simple.SimpleChannel;

public final class HiveNetwork {
    private static final String VERSION="2";
    private static final SimpleChannel CHANNEL=NetworkRegistry.newSimpleChannel(new ResourceLocation(CoconutBackpackMod.MODID,"hive_manager"),()->VERSION,VERSION::equals,VERSION::equals);
    static void register(){
        CHANNEL.messageBuilder(State.class,0,NetworkDirection.PLAY_TO_CLIENT).encoder(State::encode).decoder(State::decode).consumerMainThread(State::handle).add();
        CHANNEL.messageBuilder(Action.class,1,NetworkDirection.PLAY_TO_SERVER).encoder(Action::encode).decoder(Action::decode).consumerMainThread(Action::handle).add();
    }
    public record BeeRow(UUID id,String kind,boolean gifted,boolean stored){}
    public record State(boolean open,boolean recalled,int owned,int jelly,int diamonds,int mythicChance,int giftChance,String message,List<BeeRow> bees){
        void encode(FriendlyByteBuf b){
            b.writeBoolean(open);b.writeBoolean(recalled);b.writeVarInt(owned);b.writeVarInt(jelly);b.writeVarInt(diamonds);b.writeVarInt(mythicChance);b.writeVarInt(giftChance);b.writeUtf(message,256);b.writeVarInt(bees.size());
            for(BeeRow row:bees){b.writeUUID(row.id());b.writeUtf(row.kind(),32);b.writeBoolean(row.gifted());b.writeBoolean(row.stored());}
        }
        static State decode(FriendlyByteBuf b){
            boolean open=b.readBoolean(),recalled=b.readBoolean();
            int owned=b.readVarInt(),j=b.readVarInt(),d=b.readVarInt(),m=b.readVarInt(),g=b.readVarInt();
            String msg=b.readUtf(256);int n=b.readVarInt();if(n<0||n>15)throw new IllegalArgumentException("Invalid hive size");
            List<BeeRow> rows=new ArrayList<>();
            for(int i=0;i<n;i++)rows.add(new BeeRow(b.readUUID(),b.readUtf(32),b.readBoolean(),b.readBoolean()));
            return new State(open,recalled,owned,j,d,m,g,msg,List.copyOf(rows));
        }
        static void handle(State s,Supplier<NetworkEvent.Context> context){
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->()->HiveScreen.receive(s));
            context.get().setPacketHandled(true);
        }
    }
    public record Action(int operation,UUID id,String desired){
        void encode(FriendlyByteBuf b){b.writeVarInt(operation);b.writeUUID(id);b.writeUtf(desired,32);}
        static Action decode(FriendlyByteBuf b){return new Action(b.readVarInt(),b.readUUID(),b.readUtf(32));}
        static void handle(Action a,Supplier<NetworkEvent.Context> context){
            ServerPlayer p=context.get().getSender();
            if(p!=null&&p.isAlive()&&!p.isSpectator()&&holding(p))apply(p,a);
            context.get().setPacketHandled(true);
        }
    }
    static void request(int action,UUID id){CHANNEL.sendToServer(new Action(action,id==null?new UUID(0,0):id,""));}
    static void autoJelly(UUID id,CompanionBee.Kind desired){
        if(id!=null&&desired!=null)CHANNEL.sendToServer(new Action(4,id,desired.name()));
    }
    private static boolean holding(ServerPlayer p){return p.getMainHandItem().is(CoconutBackpackMod.PORTABLE_HIVE.get())||p.getOffhandItem().is(CoconutBackpackMod.PORTABLE_HIVE.get());}
    private static int quantity(ServerPlayer p,Item item){
        int n=0;for(int i=0;i<p.getInventory().getContainerSize();i++){ItemStack s=p.getInventory().getItem(i);if(s.is(item))n+=s.getCount();}return n;
    }
    private static ItemStack find(ServerPlayer p,Item item){
        for(int i=0;i<p.getInventory().getContainerSize();i++){ItemStack s=p.getInventory().getItem(i);if(s.is(item)&&!s.isEmpty())return s;}return ItemStack.EMPTY;
    }
    static void send(ServerPlayer p,boolean open,String message){
        var data=BeeOwnershipData.get(p.serverLevel());UUID owner=p.getUUID();var stored=data.stored(owner);
        List<BeeRow> rows=new ArrayList<>();
        for(UUID id:data.ids(owner).stream().sorted().limit(15).toList()){
            CompoundTag tag=stored.get(id);
            if(tag!=null){rows.add(new BeeRow(id,tag.getString("CompanionKind"),tag.getBoolean("CompanionGifted"),true));continue;}
            CompanionBee bee=null;
            for(var level:p.getServer().getAllLevels())if(level.getEntity(id) instanceof CompanionBee b&&b.ownedBy(p)&&b.isAlive()){bee=b;break;}
            rows.add(bee==null?new BeeRow(id,"UNLOADED",false,false):new BeeRow(id,bee.kind().name(),bee.gifted(),false));
        }
        CHANNEL.send(PacketDistributor.PLAYER.with(()->p),new State(open,data.recalled(owner),data.count(owner),quantity(p,CoconutBackpackMod.ROYAL_JELLY.get()),quantity(p,Items.DIAMOND),data.mythicChance(owner),data.giftedChance(owner),message,List.copyOf(rows)));
    }
    private static void apply(ServerPlayer p,Action a){
        if(a.operation()<0||a.operation()>4)return;
        if(a.operation()==0){send(p,false,"");return;}
        if(p.getCooldowns().isOnCooldown(CoconutBackpackMod.PORTABLE_HIVE.get())){send(p,false,"Please wait briefly.");return;}
        p.getCooldowns().addCooldown(CoconutBackpackMod.PORTABLE_HIVE.get(),5);
        if(a.operation()==1){PortableHiveItem.toggle(p);send(p,false,"Hive updated.");return;}
        var data=BeeOwnershipData.get(p.serverLevel());UUID owner=p.getUUID();CompoundTag tag=data.stored(owner).get(a.id());
        if(tag==null||!data.ids(owner).contains(a.id())||!data.recalled(owner)){send(p,false,"Recall this bee first.");return;}
        if(a.operation()==4){autoRoll(p,data,a,tag);return;}
        Item material=a.operation()==2?CoconutBackpackMod.ROYAL_JELLY.get():Items.DIAMOND;
        ItemStack stack=find(p,material);
        if(stack.isEmpty()&&!p.getAbilities().instabuild){send(p,false,"Not enough materials.");return;}
        CompanionBee bee=CoconutBackpackMod.COMPANION_BEE.get().create(p.serverLevel());
        if(bee==null){send(p,false,"Could not load bee.");return;}
        bee.load(tag.copy());bee.setUUID(a.id());
        if(!bee.ownedBy(p)){send(p,false,"This bee is not yours.");return;}
        if(a.operation()==3&&bee.gifted()){send(p,false,"Already gifted.");return;}
        String result;
        if(a.operation()==2){
            boolean mythic=bee.reroll(data.mythicChance(owner));
            if(!data.replaceStored(owner,a.id(),bee.saveWithoutId(new CompoundTag())))return;
            data.recordJelly(owner,mythic);BeeCompanionEvents.playHatchSound(p,bee.kind());
            result="Royal Jelly: "+bee.kind().label;
        }else{
            boolean success=p.getRandom().nextInt(100)<data.giftedChance(owner);
            if(success){
                bee.gift();if(!data.replaceStored(owner,a.id(),bee.saveWithoutId(new CompoundTag())))return;
                p.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE,SoundSource.PLAYERS,1F,1.25F);
            }
            data.recordDiamond(owner,success);result=success?"Gifted "+bee.kind().label+"!":"Not gifted. Next chance increased.";
        }
        if(!p.getAbilities().instabuild)stack.shrink(1);
        p.getInventory().setChanged();
        send(p,false,result);
    }
    private static void autoRoll(ServerPlayer p,BeeOwnershipData data,Action a,CompoundTag tag){
        CompanionBee.Kind desired;
        try{desired=CompanionBee.Kind.valueOf(a.desired());}catch(IllegalArgumentException ex){send(p,false,"Invalid bee type.");return;}
        if(desired.rarity.equals("Event")||desired.rarity.equals("Common")){send(p,false,"That bee cannot be rolled from Royal Jelly.");return;}
        CompanionBee bee=CoconutBackpackMod.COMPANION_BEE.get().create(p.serverLevel());
        if(bee==null){send(p,false,"Could not load bee.");return;}
        bee.load(tag.copy());bee.setUUID(a.id());
        if(!bee.ownedBy(p)){send(p,false,"This bee is not yours.");return;}
        if(bee.kind()==desired){send(p,false,"Already "+desired.label+". No Jelly used.");return;}
        // Bound each confirmed search to the player's actual available inventory.
        // Persist each roll, and use the exact same pity rules as manual Jelly.
        int available=quantity(p,CoconutBackpackMod.ROYAL_JELLY.get());
        int used=0;
        while(used<available&&bee.kind()!=desired){
            ItemStack stack=find(p,CoconutBackpackMod.ROYAL_JELLY.get());
            if(stack.isEmpty())break;
            boolean mythic=bee.reroll(data.mythicChance(p.getUUID()));
            if(!data.replaceStored(p.getUUID(),a.id(),bee.saveWithoutId(new CompoundTag())))break;
            data.recordJelly(p.getUUID(),mythic);
            stack.shrink(1);used++;
        }
        p.getInventory().setChanged();
        if(used>0)BeeCompanionEvents.playHatchSound(p,bee.kind());
        String result=bee.kind()==desired?"Found "+desired.label+"! Used "+used+" Jelly.":"Used "+used+" Jelly. Final: "+bee.kind().label;
        send(p,false,result);
    }
}
