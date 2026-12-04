package com.example.coconutbackpack;

import java.util.ArrayList;
import java.util.List;
import java.util.Arrays;
import java.util.Comparator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.ChatFormatting;

public final class GuidebookClient {
    private static String ability(CompanionBee.Kind kind){
        return switch(kind){
            case BASIC -> "Heal 0.5 heart.";
            case BRAVE -> "1.5x strike.";
            case RAGE -> "1.75x strike + token.";
            case FIRE -> "Ignites mobs; flame burst.";
            case MUSIC -> "+3 attack, +20% speed (5s).";
            case DIGITAL -> "+30% colorless damage (8s); slow/glow.";
            case DEMON -> "Burns, Withers; flame burst.";
            case PRECISE -> "Crits; 3 targets: +50% damage (10s). Gifted purple: 5s.";
            case SPICY -> "+25% red damage; flame aura (10s).";
            case BUCKO -> "Slow nearby mobs (2s).";
            case BUBBLE -> "Slow nearby mobs (3s).";
            case FROSTY -> "Slowness II (4s).";
            case DIAMOND -> "Heal 0.5 heart; slow mobs.";
            case TADPOLE -> "Heal 1 heart; slow mobs (4s).";
            case BUOYANT -> "Slow nearby mobs (5s).";
            case BABY -> "+2 Luck (10s).";
            case PUPPY -> "Heal 1.5 hearts.";
            case FESTIVE -> "+3 XP.";
            case HASTY -> "+15% speed (10s).";
            case LOOKER -> "Highlight mobs (10s).";
            case STUBBORN -> "15% damage reduction (10s).";
            case BOMBER -> "3 area damage.";
            case CARPENTER -> "+30% mining (15s).";
            case NINJA -> "+20% speed (10s).";
            case SHY -> "+3 food.";
            case VECTOR -> "+30% mining, +10% speed (15s).";
            case FUZZY -> "Grow 6 crops.";
            case HONEY -> "+1 ore Fortune (15s).";
            case SHOCKED -> "Half fall damage (15s).";
            case BUMBLE -> "+2 armor (12s).";
            case COOL -> "Slow mobs (2s).";
            case RAD -> "+10% red damage (10s).";
            case RASCAL -> "+10% red damage (10s).";
            case COMMANDER -> "+20% mining (15s).";
            case DEMO -> "+20% mining (15s).";
            case EXHAUSTED -> "+2 food.";
            case RILEY -> "+10% red damage (10s).";
            case LION -> "+10% colorless damage (10s).";
            case BEAR -> "+15% speed (10s).";
            case COBALT -> "Slow mobs (2s).";
            case CRIMSON -> "+10% red damage (10s).";
            case GUMMY -> "+15% speed (10s).";
            case PHOTON -> "+20% mining (15s).";
            case TABBY -> "+15% speed (10s).";
            case VICIOUS -> "+10% blue damage (10s).";
            case WINDY -> "+15% speed (10s).";
        };
    }
    // Paginate against the actual Minecraft font, including resource-pack fonts.
    private static void add(List<FormattedText> pages,String heading,String body){
        var font=Minecraft.getInstance().font;
        var lines=font.getSplitter().splitLines(FormattedText.of(body),114,Style.EMPTY);
        for(int i=0;i<lines.size();i+=11){
            var parts=new ArrayList<FormattedText>();
            parts.add(Component.literal(heading+(i>0?" (cont.)":"")).withStyle(ChatFormatting.GOLD,ChatFormatting.BOLD));
            parts.add(FormattedText.of("\n"));
            for(int j=i;j<Math.min(lines.size(),i+11);j++){
                if(j>i)parts.add(FormattedText.of("\n"));
                parts.add(lines.get(j));
            }
            pages.add(FormattedText.composite(parts));
        }
    }
    private static void link(net.minecraft.network.chat.MutableComponent c,String title,int page){
        c.append(Component.literal(title+"\n").withStyle(s->s.withColor(ChatFormatting.DARK_BLUE).withUnderlined(true).withClickEvent(new ClickEvent(ClickEvent.Action.CHANGE_PAGE,Integer.toString(page+1)))));
    }
    public static void open(){
        List<FormattedText> pages=new ArrayList<>();
        pages.add(Component.empty()); // contents, filled after pagination
        int start=pages.size();
        add(pages,"Start here","Tame: honeycomb on wild bee.\nLimit: 15 bees.\nRoyal Jelly: reroll type.\nDiamond: chance to gift.\nSneak + honeycomb: reset to Basic.\nNamed Nether Star: Event bee.");
        add(pages,"Hive manager","Right-click Portable Hive.\nRecall bees, select one.\nUse Jelly or Diamond.\nAuto Jelly: choose a bee; stops on match or no Jelly.\nRelease to restore buffs.\nJelly removes gifts.");
        add(pages,"Chances","Rare ~70%, Epic ~25%, Legendary ~4.9%, Mythic 0.1% initially.\nMythic pity: rises after 50 misses; guaranteed by 250.\nGift: 1%, rises after 20; guaranteed by 100.");
        add(pages,"Tokens & colors","Walk into tokens to collect them (10s expiry).\nRed: Scorching Star.\nBlue: Pop Star, Diamond Drain.\nAny: Coconut Combo.\nGifted bonuses stack by unique bee type.");
        int equipment=pages.size();
        add(pages,"Coconut Backpack","10 armor | 820 durability\nAt 25% HP after damage:\n10s invulnerability\n+25% player damage\nCooldown: 30s from activation.");
        add(pages,"Coconut Belt","7 armor | 790 durability\n+2 Luck, +15% mining\n+10% movement\n6 tokens: catch 3 coconuts.\nEach lands in 4s.\nCombo: 30s; cooldown 60s.");
        add(pages,"Coconut Combo","Per catch:\n+25% mining / colorless damage\n+15% colorless flight\n+10% movement\n10% damage reduction\nHeal 1 heart\n3 catches: +1 ore Fortune.");
        add(pages,"Demon Mask","4 armor | 650 durability\nFire Protection III\n+10% player damage\n+25% red bee damage\nFire X: 25 charged hits.\nBurn + Wither, 8s.\nCooldown: 30s.");
        add(pages,"Scorching Star","20 red tokens | 20s\nCooldown: 3 min\nResistance I\n+15% red bee damage\n+2% player damage per burning mob (max 30%).");
        add(pages,"Diamond Mask","4 armor | 650 durability\nRefills air underwater\n+15% blue bee damage\nPop Star + Diamond Drain.");
        add(pages,"Pop Star","20 blue tokens | 20s\nCooldown: 3 min\n+50% mining, movement, blue bee flight\n+10% blue bee damage\n+5% damage vs slowed mobs\nSlows nearby mobs.");
        add(pages,"Diamond Drain","30 blue tokens | 45s CD\nSlowness III: 8s, 10 blocks.\n5 XP +2 per blue bee +3 per gifted blue type.\nGrow up to 10 crops +3 per blue bee.");
        add(pages,"Fire Boots","4 armor | 700 durability\n+25% movement\nFire Protection IV\n3s flame trail; burn 6s\n+10% red bee damage vs burning mobs.");
        add(pages,"Bubble Boots","4 armor | 700 durability\n+25% movement\nDepth Strider III\nBubble every 4s; slow II for 4s within 5 blocks.\n+10% blue damage vs slowed mobs.");
        add(pages,"Dark Scythe","9 damage | 1.4 atk speed\n+75% vs burning mobs\nRight-click: flame slash\n4 blocks, burn 2s\nCooldown: 15s.");
        add(pages,"Tide Popper","9 damage | 1.4 atk speed\n+85% vs slowed mobs\nRight-click: 5-block surge\n1.5 dmg, slow I for 3s\nCooldown: 7s; bubble.");
        add(pages,"Gear notes","All armor: 4 toughness, 12% knockback resistance.\nGear requires netherite.\nRepair with themed materials or netherite ingots.\nHUD shows ability progress.");
        int crafting=pages.size();
        add(pages,"Crafting","Letters show ingredient slots.\n. = empty slot.\nGuidebook: Book + Honeycomb (shapeless).");
        add(pages,"Coconut Backpack","O H O\nC D C\nN G N\n\nO = Obsidian\nH = Honey Block\nC = Honeycomb Block\nD = Netherite Chestplate\nN = Netherite Ingot\nG = Gold Block");
        add(pages,"Coconut Belt","H G H\nN D N\nH H H\n\nH = Honeycomb Block\nG = Gold Block\nN = Netherite Ingot\nD = Netherite Leggings");
        add(pages,"Demon Mask","B N B\nM H M\nR N R\n\nB = Blaze Rod\nN = Netherite Ingot\nM = Magma Cream\nH = Netherite Helmet\nR = Redstone Block");
        add(pages,"Diamond Mask","N C N\nP H P\n. D .\n\nN = Netherite Ingot\nC = Heart Of The Sea\nP = Prismarine Crystals\nH = Netherite Helmet\nD = Diamond Block");
        add(pages,"Fire Boots","B N B\nM D M\nR N R\n\nB = Blaze Rod\nN = Netherite Ingot\nM = Magma Cream\nD = Netherite Boots\nR = Redstone Block");
        add(pages,"Bubble Boots","P N P\nD B D\nH N H\n\nP = Prismarine Crystals\nN = Netherite Ingot\nD = Diamond\nB = Netherite Boots\nH = Honeycomb Block");
        add(pages,"Dark Scythe","N N B\n. B S\n. D .\n\nN = Netherite Ingot\nB = Blaze Rod\nS = Netherite Sword\nD = Diamond Block");
        add(pages,"Tide Popper","N C N\n. P .\n. S .\n\nN = Netherite Ingot\nC = Heart Of The Sea\nP = Prismarine Shard\nS = Netherite Sword");
        add(pages,"Royal Jelly",". H .\nH B H\n. H .\n\nH = Honeycomb\nB = Honey Bottle");
        add(pages,"Portable Hive","W H W\nC B C\nW H W\n\nW = Any planks\nH = Honeycomb\nC = Honeycomb Block\nB = Beehive");

        int bees=pages.size();
        pages.add(Component.empty());
        var index=Component.literal("BEE INDEX\n").withStyle(ChatFormatting.GOLD,ChatFormatting.BOLD);
        var order=List.of("Common","Rare","Epic","Legendary","Mythic","Event");
        var kinds=CompanionBee.Kind.values().clone();
        Arrays.sort(kinds,Comparator.comparing(k->k.label));
        for(String rarity:order){
            link(index,rarity,pages.size());
            String body="";
            for(var k:kinds){
                if(!k.rarity.equals(rarity))continue;
                String name=k.label.replace(" Bee","");
                String entry=name+" ["+k.color().name().charAt(0)+"] "+(int)(k.health*2)+"HP/"+(int)k.damage+"dmg\n"+ability(k)+"\nGift: "+BeeSpecialAbilities.bonusLabel(k)
                    .replace("movement speed","speed").replace("running speed","speed").replace("mining speed","mining").replace("on eligible vanilla ores","on ores").replace("player damage","damage").replace("enemies","mobs");
                String next=body.isEmpty()?entry:body+"\n\n"+entry;
                if(!body.isEmpty()&&Minecraft.getInstance().font.getSplitter().splitLines(FormattedText.of(next),114,Style.EMPTY).size()>11){
                    add(pages,rarity,body);body=entry;
                }else body=next;
            }
            if(!body.isEmpty())add(pages,rarity,body);
        }
        index.append(Component.literal("\nR = Red, B = Blue\nC = Colorless\nHP = health, dmg = damage").withStyle(ChatFormatting.BLACK));
        pages.set(bees,index);
        var contents=Component.literal("BEE SWARM GUIDE\n").withStyle(ChatFormatting.GOLD,ChatFormatting.BOLD);
        contents.append(Component.literal("\nQuick reference\n\n").withStyle(ChatFormatting.BLACK));
        link(contents,"Getting started",start);
        link(contents,"Gear & abilities",equipment);
        link(contents,"Recipes",crafting);
        link(contents,"All 46 bees",bees);
        pages.set(0,contents);
        Minecraft.getInstance().setScreen(new BookViewScreen(new BookViewScreen.BookAccess(){
            @Override public int getPageCount(){return pages.size();}
            @Override public FormattedText getPageRaw(int index){return index>=0&&index<pages.size()?pages.get(index):FormattedText.EMPTY;}
        }));
    }
}
