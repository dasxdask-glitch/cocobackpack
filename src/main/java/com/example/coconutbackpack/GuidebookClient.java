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
            case BASIC -> "Heals 0.5 heart when injured.";
            case BRAVE -> "Brave Strike: 1.5x attack damage.";
            case RAGE -> "Rage Strike: 1.75x attack damage; drops a token.";
            case FIRE -> "Ignites targets. Flame Burst ignites nearby monsters and drops a token.";
            case MUSIC -> "Melody: +3 player attack damage and +20% movement for 5s.";
            case DIGITAL -> "Glitch Field: +30% colorless bee damage for 8s; slows and highlights monsters.";
            case DEMON -> "Ignites and Withers enemies; Infernal Burst drops a token.";
            case PRECISE -> "Ranged burst can crit. Collect token, touch all 3 circles in 12s: +50% damage for 10s. Gifted: purple circle alone grants 5s.";
            case SPICY -> "Spicy Surge: +25% red bee damage and flame aura for 10s.";
            case BUCKO -> "Cool Breeze: nearby monsters slowed for 2s.";
            case BUBBLE -> "Bubble Pop: nearby monsters slowed for 3s.";
            case FROSTY -> "Frost Burst: Slowness II for 4s.";
            case DIAMOND -> "Diamond Splash: heal 0.5 heart and slow nearby monsters.";
            case TADPOLE -> "Bubble Heal: heal 1 heart and slow monsters for 4s.";
            case BUOYANT -> "Balloon Pop: slow nearby monsters for 5s.";
            case BABY -> "Lucky Clover: +2 Luck for 10s.";
            case PUPPY -> "First Aid: heal 1.5 hearts.";
            case FESTIVE -> "XP Gem: +3 XP.";
            case HASTY -> "Haste Run: +15% movement for 10s.";
            case LOOKER -> "Scout Vision: nearby monsters glow for 10s.";
            case STUBBORN -> "Stand Firm: 15% damage reduction for 10s.";
            case BOMBER -> "Pollen Burst: 3 damage to nearby monsters.";
            case CARPENTER -> "Workshop: +30% mining speed for 15s.";
            case NINJA -> "Swift Step: +20% movement for 10s.";
            case SHY -> "Honey Snack: restores 3 food.";
            case VECTOR -> "Triangulate: +30% mining and +10% movement for 15s.";
            case FUZZY -> "Pollination: grows up to 6 crops.";
            case HONEY -> "Fortune Gem: +1 Fortune on eligible ores for 15s.";
            case SHOCKED -> "Feather Step: half fall damage for 15s.";
            case BUMBLE -> "Guard: +2 armor for 12s.";
            case COOL -> "Cool Breeze: slows nearby monsters for 2s.";
            case RAD -> "Bee Power: +10% red bee damage for 10s.";
            case RASCAL -> "Bee Power: +10% red bee damage for 10s.";
            case COMMANDER -> "Focus: +20% mining speed for 15s.";
            case DEMO -> "Focus: +20% mining speed for 15s.";
            case EXHAUSTED -> "Energy: restores 2 food.";
            case RILEY -> "Bee Power: +10% red bee damage for 10s.";
            case LION -> "Bee Power: +10% colorless bee damage for 10s.";
            case BEAR -> "Swift Step: +15% movement for 10s.";
            case COBALT -> "Cool Breeze: slows nearby monsters for 2s.";
            case CRIMSON -> "Bee Power: +10% red bee damage for 10s.";
            case GUMMY -> "Swift Step: +15% movement for 10s.";
            case PHOTON -> "Focus: +20% mining speed for 15s.";
            case TABBY -> "Swift Step: +15% movement for 10s.";
            case VICIOUS -> "Bee Power: +10% blue bee damage for 10s.";
            case WINDY -> "Swift Step: +15% movement for 10s.";
        };
    }
    // Paginate against the actual Minecraft font, including resource-pack fonts.
    private static void add(List<FormattedText> pages,String heading,String body){
        var font=Minecraft.getInstance().font;
        var lines=font.getSplitter().splitLines(FormattedText.of(body),114,Style.EMPTY);
        for(int i=0;i<lines.size();i+=10){
            var parts=new ArrayList<FormattedText>();
            parts.add(Component.literal(heading+(i>0?" (cont.)":"")).withStyle(ChatFormatting.GOLD,ChatFormatting.BOLD));
            parts.add(FormattedText.of("\n\n"));
            for(int j=i;j<Math.min(lines.size(),i+10);j++){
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
        add(pages,"BEE SWARM GUIDE","Minecraft Forge 1.20.1\nMod v1.8.9\n\nYour field guide to companions, gifting, equipment and crafting.\n\nTurn pages or use the contents links.");
        add(pages,"Getting started","Right-click a wild bee with honeycomb to tame it. You can own 15 bees, including recalled ones. They follow your base walking speed, catch up when behind and assist against entities you attack, subject to PvP and team rules.");
        add(pages,"Managing bees","Hold honeycomb, Royal Jelly or diamonds and sneak to keep nearby companions still. Sneak + right-click a non-Basic bee with honeycomb to reset it to Basic. This removes its gifted status.");
        add(pages,"Royal Jelly","Use Royal Jelly on your own bee to reroll its type. Rare ~70%, Epic ~25%, Legendary ~4.9%, Mythic initially 0.1%. Mythic chance rises after 50 misses. Roll 250 is guaranteed at the latest.");
        add(pages,"Gifted bees","Use diamonds on your own bee. Gift chance starts at 1%, increases after 20 misses and is guaranteed by attempt 100. Gifts are lost on reroll. Identical gifted types do not stack; different types do.");
        add(pages,"Event bees","Rename a Nether Star in an anvil to an Event bee's full name, e.g. Digital Bee. Use it on your own bee. The star is consumed. Event bees are not obtained with Royal Jelly.");
        add(pages,"Portable Hive","Right-click to open the hive manager. Recall or release bees using its buttons. Select a stored bee to reroll with Royal Jelly or gift with diamonds from your inventory. Auto Jelly searches for a chosen rollable bee, using one Jelly per attempt until it finds that type or runs out. Their types, gifts and health are preserved. Recalled bees still count toward the 15-bee limit; recall clears their active buffs.");
        add(pages,"Ability tokens","Walk into floating ability tokens to collect them. Only the owner can collect them. Tokens last 10 seconds. Red and blue tokens charge matching mask stars; all collected tokens charge Coconut Combo.");
        add(pages,"Bee colors","Red gear buffs red bees. Blue gear buffs blue bees. Coconut Combo buffs colorless bees. Player utility bonuses can work with any hive. Bees have doubled health, 6 armor and 2 toughness.");
        add(pages,"Crafting key","Each recipe shows three rows of a crafting table. Letters refer to the ingredient key. A dot means an empty slot. All equipment requires netherite gear plus themed materials.");
        add(pages,"Guidebook recipe","Shapeless recipe:\n1 Book + 1 Honeycomb.\nCraft it early; no netherite required. Right-click to open it. This book is reusable.");
        int equipment=pages.size();
        add(pages,"Coconut Backpack","10 armor, 820 durability. When damage leaves you at or below 25% health, gain 10s invulnerability and +25% player damage. 30s cooldown from activation.");
        add(pages,"Coconut Belt","7 armor, 790 durability. +2 Luck, +15% mining speed, +10% movement speed. Collect 6 bee tokens to start a 3-coconut catching challenge.");
        add(pages,"Coconut Combo","Stand in each marked circle when the coconut lands (4s). Each catch gives +25% mining and colorless bee damage, +15% colorless bee flight, +10% movement, 10% damage reduction and heals 1 heart. Lasts 30s; cooldown 60s.");
        add(pages,"Perfect Combo","Catch all three: +75% mining and colorless bee damage, +45% colorless flight, +30% movement, 30% damage reduction, heal 3 hearts, +1 Fortune on eligible ores. Permanent belt stats also apply.");
        add(pages,"Demon Mask","4 armor, 650 durability, Fire Protection III. +10% player damage, +25% red bee damage. Fire X: 25 charged melee hits on hostile mobs; 8s duration, 30s cooldown. Ignites and Withers nearby hostile mobs.");
        add(pages,"Scorching Star","Collect 20 red bee ability tokens. Lasts 20s; cooldown 3 min. Resistance I, +15% red bee damage, +2% player damage per nearby burning living entity (max +30%).");
        add(pages,"Diamond Mask","4 armor, 650 durability. Refills air underwater and gives +15% blue bee damage. Has Pop Star and Diamond Drain. Both charge from collected blue bee ability tokens.");
        add(pages,"Pop Star","20 blue bee tokens. 20s duration, 3 min cooldown. +50% mining and movement speed, +50% blue bee flight speed, +10% blue bee damage, +5% player damage to slowed enemies. Slows nearby monsters.");
        add(pages,"Diamond Drain","30 blue bee tokens; 45s cooldown. Slowness III for 8s in a 10-block radius. Grants 5 XP +2 per nearby blue bee +3 per unique gifted blue type. Grows up to 10 crops +3 per nearby blue bee.");
        add(pages,"Fire Boots","4 armor, 700 durability. Fire Protection IV, +25% movement. Trail lasts 3s and ignites hostile mobs for 6s. Red bees deal +10% damage to burning enemies.");
        add(pages,"Bubble Boots","4 armor, 700 durability. Depth Strider III, +25% movement. Moving makes a bubble every 4s when none is already present. Collect for Slowness II in 5 blocks for 4s. Blue bees deal +10% damage to slowed enemies.");
        add(pages,"Dark Scythe","9 base attack damage, 1.4 attack speed, netherite tier. +75% damage to burning targets. Right-click for a 4-block flame slash that burns hostile mobs for 2s; cooldown 15s.");
        add(pages,"Tide Popper","9 base attack damage, 1.4 attack speed, netherite tier. +85% melee damage to slowed targets. Right-click: 5-block surge, 1.5 base damage, Slowness I for 3s and a collectible bubble. Cooldown 7s.");
        add(pages,"Endgame armor","Every custom armor piece has 4 toughness and 12% knockback resistance. Repair using its themed material or netherite ingots. The tools use netherite tier. Existing gear keeps its identity after updates.");
        add(pages,"HUD and synergies","Ability counters and cooldowns appear at the right of the screen. Red: Demon Mask, Fire Boots, Dark Scythe. Blue: Diamond Mask, Bubble Boots, Tide Popper. Coconut gear supports either build; Combo's bee bonus is colorless only.");
        int crafting=pages.size();
        add(pages,"Coconut Backpack recipe","O H O\nC D C\nN G N\n\nO = Obsidian\nH = Honey Block\nC = Honeycomb Block\nD = Netherite Chestplate\nN = Netherite Ingot\nG = Gold Block");
        add(pages,"Coconut Belt recipe","H G H\nN D N\nH H H\n\nH = Honeycomb Block\nG = Gold Block\nN = Netherite Ingot\nD = Netherite Leggings");
        add(pages,"Demon Mask recipe","B N B\nM H M\nR N R\n\nB = Blaze Rod\nN = Netherite Ingot\nM = Magma Cream\nH = Netherite Helmet\nR = Redstone Block");
        add(pages,"Diamond Mask recipe","N C N\nP H P\n. D .\n\nN = Netherite Ingot\nC = Heart Of The Sea\nP = Prismarine Crystals\nH = Netherite Helmet\nD = Diamond Block");
        add(pages,"Fire Boots recipe","B N B\nM D M\nR N R\n\nB = Blaze Rod\nN = Netherite Ingot\nM = Magma Cream\nD = Netherite Boots\nR = Redstone Block");
        add(pages,"Bubble Boots recipe","P N P\nD B D\nH N H\n\nP = Prismarine Crystals\nN = Netherite Ingot\nD = Diamond\nB = Netherite Boots\nH = Honeycomb Block");
        add(pages,"Dark Scythe recipe","N N B\n. B S\n. D .\n\nN = Netherite Ingot\nB = Blaze Rod\nS = Netherite Sword\nD = Diamond Block");
        add(pages,"Tide Popper recipe","N C N\n. P .\n. S .\n\nN = Netherite Ingot\nC = Heart Of The Sea\nP = Prismarine Shard\nS = Netherite Sword");
        add(pages,"Royal Jelly recipe",". H .\nH B H\n. H .\n\nH = Honeycomb\nB = Honey Bottle");
        add(pages,"Portable Hive recipe","W H W\nC B C\nW H W\n\nW = Any planks\nH = Honeycomb\nC = Honeycomb Block\nB = Beehive");
        int bees=pages.size();
        var order=List.of("Common","Rare","Epic","Legendary","Mythic","Event");
        var kinds=CompanionBee.Kind.values().clone();
        Arrays.sort(kinds,Comparator.comparingInt((CompanionBee.Kind k)->order.indexOf(k.rarity)).thenComparing(k->k.label));
        for(var kind:kinds){
            add(pages,kind.label,kind.rarity+" | "+kind.color().name()+"\nHP: "+(int)(kind.health*2)+" | Damage: "+(int)kind.damage+"\n\n"+ability(kind)+"\n\nGifted: "+BeeSpecialAbilities.bonusLabel(kind));
        }
        var contents=Component.literal("BEE SWARM GUIDE\n").withStyle(ChatFormatting.GOLD,ChatFormatting.BOLD);
        contents.append(Component.literal("\nv1.8.9 | 46 bees\n\n").withStyle(ChatFormatting.BLACK));
        link(contents,"Getting started",start);
        link(contents,"Equipment & abilities",equipment);
        link(contents,"Crafting recipes",crafting);
        link(contents,"Bee encyclopedia",bees);
        pages.set(0,contents);
        Minecraft.getInstance().setScreen(new BookViewScreen(new BookViewScreen.BookAccess(){
            @Override public int getPageCount(){return pages.size();}
            @Override public FormattedText getPageRaw(int index){return index>=0&&index<pages.size()?pages.get(index):FormattedText.EMPTY;}
        }));
    }
}
