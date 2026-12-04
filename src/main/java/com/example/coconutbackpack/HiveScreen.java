package com.example.coconutbackpack;

import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.gui.components.EditBox;
import java.util.List;
import java.util.Locale;
import java.util.Arrays;
import java.util.Comparator;

public final class HiveScreen extends Screen {
    private HiveNetwork.State state;
    private UUID selected;
    private int page;
    private Button jelly,diamond;
    private boolean choosing=false,confirm=false;
    private CompanionBee.Kind desired;
    private EditBox search;
    private String filter="";
    private int choicePage;
    private List<CompanionBee.Kind> choices(){return Arrays.stream(CompanionBee.Kind.values()).filter(k->!k.rarity.equals("Event")&&!k.rarity.equals("Common")&&k.label.toLowerCase(Locale.ROOT).contains(filter.toLowerCase(Locale.ROOT))).sorted(Comparator.comparing(k->k.label)).toList();}
    private static final int PAGE_SIZE=5;
    private HiveScreen(HiveNetwork.State state){super(Component.literal("Portable Hive"));this.state=state;}
    public static void receive(HiveNetwork.State s){
        Minecraft mc=Minecraft.getInstance();
        if(s.open())mc.setScreen(new HiveScreen(s));
        else if(mc.screen instanceof HiveScreen screen){screen.state=s;screen.page=Math.min(screen.page,Math.max(0,(s.bees().size()-1)/PAGE_SIZE));screen.rebuild();}
    }
    private HiveNetwork.BeeRow selectedRow(){return state.bees().stream().filter(b->b.id().equals(selected)).findFirst().orElse(null);}
    private static String label(HiveNetwork.BeeRow b){
        try{return CompanionBee.Kind.valueOf(b.kind()).label;}catch(IllegalArgumentException ex){return "Unloaded bee";}
    }
    @Override protected void init(){
        int x=width/2-145,y=height/2-98;
        if(choosing){initChoice(x,y);return;}
        var rows=state.bees();
        for(int i=0;i<PAGE_SIZE&&page*PAGE_SIZE+i<rows.size();i++){
            var row=rows.get(page*PAGE_SIZE+i);
            String name=(row.gifted()?"Gifted ":"")+label(row)+(row.stored()?" [Stored]":" [Out]");
            addRenderableWidget(Button.builder(Component.literal((row.id().equals(selected)?"> ":"")+name),b->{selected=row.id();rebuild();}).bounds(x+32,y+42+i*20,123,19).build());
        }
        addRenderableWidget(Button.builder(Component.literal("<"),b->{if(page>0){page--;rebuild();}}).bounds(x+10,y+143,22,18).build()).active=page>0;
        addRenderableWidget(Button.builder(Component.literal(">"),b->{if((page+1)*PAGE_SIZE<rows.size()){page++;rebuild();}}).bounds(x+133,y+143,22,18).build()).active=(page+1)*PAGE_SIZE<rows.size();
        addRenderableWidget(Button.builder(Component.literal(state.recalled()?"Release bees":"Recall bees"),b->HiveNetwork.request(1,null)).bounds(x+167,y+42,112,20).build());
        jelly=addRenderableWidget(Button.builder(Component.literal("Use Royal Jelly"),b->HiveNetwork.request(2,selected)).bounds(x+167,y+76,112,20).build());
        diamond=addRenderableWidget(Button.builder(Component.literal("Use Diamond"),b->HiveNetwork.request(3,selected)).bounds(x+167,y+103,112,18).build());
        var auto=addRenderableWidget(Button.builder(Component.literal("Auto Jelly..."),b->{choosing=true;confirm=false;desired=null;filter="";choicePage=0;rebuild();}).bounds(x+167,y+122,112,18).build());
        addRenderableWidget(Button.builder(Component.literal("Refresh"),b->HiveNetwork.request(0,null)).bounds(x+167,y+141,55,20).build());
        addRenderableWidget(Button.builder(Component.literal("Close"),b->onClose()).bounds(x+224,y+141,55,20).build());
        var row=selectedRow();boolean stored=row!=null&&row.stored()&&state.recalled();
        boolean creative=minecraft!=null&&minecraft.player!=null&&minecraft.player.getAbilities().instabuild;
        jelly.active=stored&&(state.jelly()>0||creative);
        diamond.active=stored&&!row.gifted()&&(state.diamonds()>0||creative);
        auto.active=stored&&state.jelly()>0;
    }
    private void initChoice(int x,int y){
        if(confirm&&desired!=null){
            addRenderableWidget(Button.builder(Component.literal("Start Auto Jelly"),b->{HiveNetwork.autoJelly(selected,desired);choosing=false;confirm=false;rebuild();}).bounds(x+22,y+133,120,20).build());
            addRenderableWidget(Button.builder(Component.literal("Cancel"),b->{confirm=false;rebuild();}).bounds(x+148,y+133,120,20).build());
            return;
        }
        search=new EditBox(font,x+12,y+30,266,20,Component.literal("Search bees"));
        search.setMaxLength(32);search.setValue(filter);addRenderableWidget(search);
        search.setResponder(v->{filter=v;choicePage=0;rebuild();setFocused(search);});
        var list=choices();
        for(int i=0;i<5&&choicePage*5+i<list.size();i++){
            var k=list.get(choicePage*5+i);
            addRenderableWidget(Button.builder(Component.literal(k.label+" ["+k.rarity+"]"),b->{desired=k;confirm=true;rebuild();}).bounds(x+34,y+54+i*20,244,19).build());
        }
        addRenderableWidget(Button.builder(Component.literal("<"),b->{choicePage--;rebuild();}).bounds(x+12,y+157,26,20).build()).active=choicePage>0;
        addRenderableWidget(Button.builder(Component.literal(">"),b->{choicePage++;rebuild();}).bounds(x+42,y+157,26,20).build()).active=(choicePage+1)*5<list.size();
        addRenderableWidget(Button.builder(Component.literal("Back"),b->{choosing=false;rebuild();}).bounds(x+208,y+157,70,20).build());
    }
    private static void portrait(GuiGraphics g,String kind,boolean gifted,int x,int y){
        CompanionBee.Kind k;
        try{k=CompanionBee.Kind.valueOf(kind);}catch(IllegalArgumentException ex){return;}
        g.fill(x-1,y-1,x+17,y+17,gifted?0xFFFFCF52:0xFF685642);
        // Vanilla BeeModel's front face is the 7x7 region beginning at (14,7).
        ResourceLocation skin=new ResourceLocation(CoconutBackpackMod.MODID,"textures/entity/bee/"+k.name().toLowerCase(Locale.ROOT)+".png");
        g.blit(skin,x,y,16,16,14F,7F,7,7,64,64);
    }
    private void rebuild(){clearWidgets();init();}
    @Override public boolean isPauseScreen(){return false;}
    @Override public void render(GuiGraphics g,int mx,int my,float delta){
        renderBackground(g);int x=width/2-145,y=height/2-98;
        g.fill(x,y,x+290,y+196,0xF2221C16);g.fill(x,y,x+290,y+2,0xFFFFC45B);
        if(choosing){
            g.drawCenteredString(font,confirm?"Confirm Auto Jelly":"Choose a bee",width/2,y+8,0xFFD065);
            if(confirm&&desired!=null){
                portrait(g,desired.name(),false,x+20,y+36);
                g.drawString(font,desired.label,x+44,y+40,0xFFFFFF);
                g.drawString(font,"Uses up to "+state.jelly()+" Royal Jelly.",x+20,y+66,0xFFFFFF);
                g.drawString(font,"Stops at your target or when Jelly runs out.",x+20,y+82,0xFFFFFF);
                g.drawString(font,"Rerolls remove the current gifted status.",x+20,y+98,0xFFCF72);
            }else{
                var list=choices();
                for(int i=0;i<5&&choicePage*5+i<list.size();i++)portrait(g,list.get(choicePage*5+i).name(),false,x+13,y+56+i*20);
                g.drawString(font,(choicePage+1)+"/"+Math.max(1,(list.size()+4)/5),x+80,y+163,0xFFFFFF);
            }
            super.render(g,mx,my,delta);return;
        }
        g.drawCenteredString(font,title,width/2,y+7,0xFFD065);
        for(int i=0;i<PAGE_SIZE&&page*PAGE_SIZE+i<state.bees().size();i++){
            var b=state.bees().get(page*PAGE_SIZE+i);portrait(g,b.kind(),b.gifted(),x+11,y+44+i*20);
        }
        g.drawString(font,"Bees: "+state.owned()+"/"+BeeCompanionEvents.MAX_BEES,x+10,y+23,0xFFFFFF);
        g.drawString(font,"Jelly: "+state.jelly()+"  Diamonds: "+state.diamonds(),x+167,y+23,0xFFFFFF);
        g.drawCenteredString(font,(page+1)+"/"+Math.max(1,(state.bees().size()+PAGE_SIZE-1)/PAGE_SIZE),x+82,y+149,0xFFFFFF);
        g.drawString(font,String.format(java.util.Locale.ROOT,"Mythic: %.2f%%",state.mythicChance()/100.0),x+167,y+64,0xC99AFF);
        g.drawString(font,"Gift: "+state.giftChance()+"%",x+167,y+97,0x9FEAFF);
        var row=selectedRow();
        String tip=row==null?"Select a bee. Recall to edit.":row.gifted()?"Jelly rerolls type and removes gift.":"Jelly rerolls; Diamond attempts to gift.";
        g.drawString(font,tip,x+10,y+167,0xFFD065);
        g.drawString(font,font.plainSubstrByWidth(state.message(),270),x+10,y+181,0xFFFFFF);
        super.render(g,mx,my,delta);
    }
}
