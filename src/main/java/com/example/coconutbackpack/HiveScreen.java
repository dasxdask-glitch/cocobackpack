package com.example.coconutbackpack;

import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class HiveScreen extends Screen {
    private HiveNetwork.State state;
    private UUID selected;
    private int page;
    private Button jelly,diamond;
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
        var rows=state.bees();
        for(int i=0;i<PAGE_SIZE&&page*PAGE_SIZE+i<rows.size();i++){
            var row=rows.get(page*PAGE_SIZE+i);
            String name=(row.gifted()?"Gifted ":"")+label(row)+(row.stored()?" [Stored]":" [Out]");
            addRenderableWidget(Button.builder(Component.literal((row.id().equals(selected)?"> ":"")+name),b->{selected=row.id();rebuild();}).bounds(x+10,y+42+i*20,145,19).build());
        }
        addRenderableWidget(Button.builder(Component.literal("<"),b->{if(page>0){page--;rebuild();}}).bounds(x+10,y+143,22,18).build()).active=page>0;
        addRenderableWidget(Button.builder(Component.literal(">"),b->{if((page+1)*PAGE_SIZE<rows.size()){page++;rebuild();}}).bounds(x+133,y+143,22,18).build()).active=(page+1)*PAGE_SIZE<rows.size();
        addRenderableWidget(Button.builder(Component.literal(state.recalled()?"Release bees":"Recall bees"),b->HiveNetwork.request(1,null)).bounds(x+167,y+42,112,20).build());
        jelly=addRenderableWidget(Button.builder(Component.literal("Use Royal Jelly"),b->HiveNetwork.request(2,selected)).bounds(x+167,y+76,112,20).build());
        diamond=addRenderableWidget(Button.builder(Component.literal("Use Diamond"),b->HiveNetwork.request(3,selected)).bounds(x+167,y+101,112,20).build());
        addRenderableWidget(Button.builder(Component.literal("Refresh"),b->HiveNetwork.request(0,null)).bounds(x+167,y+141,55,20).build());
        addRenderableWidget(Button.builder(Component.literal("Close"),b->onClose()).bounds(x+224,y+141,55,20).build());
        var row=selectedRow();boolean stored=row!=null&&row.stored()&&state.recalled();
        boolean creative=minecraft!=null&&minecraft.player!=null&&minecraft.player.getAbilities().instabuild;
        jelly.active=stored&&(state.jelly()>0||creative);
        diamond.active=stored&&!row.gifted()&&(state.diamonds()>0||creative);
    }
    private void rebuild(){clearWidgets();init();}
    @Override public boolean isPauseScreen(){return false;}
    @Override public void render(GuiGraphics g,int mx,int my,float delta){
        renderBackground(g);int x=width/2-145,y=height/2-98;
        g.fill(x,y,x+290,y+196,0xF2221C16);g.fill(x,y,x+290,y+2,0xFFFFC45B);
        g.drawCenteredString(font,title,width/2,y+7,0xFFD065);
        g.drawString(font,"Bees: "+state.owned()+"/15",x+10,y+23,0xFFFFFF);
        g.drawString(font,"Jelly: "+state.jelly()+"  Diamonds: "+state.diamonds(),x+167,y+23,0xFFFFFF);
        g.drawCenteredString(font,(page+1)+"/"+Math.max(1,(state.bees().size()+PAGE_SIZE-1)/PAGE_SIZE),x+82,y+149,0xFFFFFF);
        g.drawString(font,String.format(java.util.Locale.ROOT,"Mythic: %.2f%%",state.mythicChance()/100.0),x+167,y+64,0xC99AFF);
        g.drawString(font,"Gift: "+state.giftChance()+"%",x+167,y+124,0x9FEAFF);
        var row=selectedRow();
        String tip=row==null?"Select a bee. Recall to edit.":row.gifted()?"Jelly rerolls type and removes gift.":"Jelly rerolls; Diamond attempts to gift.";
        g.drawString(font,tip,x+10,y+167,0xFFD065);
        g.drawString(font,font.plainSubstrByWidth(state.message(),270),x+10,y+181,0xFFFFFF);
        super.render(g,mx,my,delta);
    }
}
