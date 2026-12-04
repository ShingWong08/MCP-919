package net.minecraft.stats;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.common.collect.Sets;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.block.Block;
import net.minecraft.entity.EntityList;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ResourceLocation;

public class StatList
{
    protected static Map<String, StatBase> oneShotStats = Maps.newHashMap();
    public static List<StatBase> allStats = Lists.newArrayList();
    public static List<StatBase> generalStats = Lists.newArrayList();
    public static List<StatCrafting> itemStats = Lists.newArrayList();
    public static List<StatCrafting> objectMineStats = Lists.newArrayList();
    public static StatBase leaveGameStat = new StatBasic("stat.leaveGame", new ChatComponentTranslation("stat.leaveGame")).initIndependentStat().registerStat();
    public static StatBase minutesPlayedStat = new StatBasic("stat.playOneMinute", new ChatComponentTranslation("stat.playOneMinute"), StatBase.timeStatType)
    .initIndependentStat()
    .registerStat();
    public static StatBase timeSinceDeathStat = new StatBasic("stat.timeSinceDeath", new ChatComponentTranslation("stat.timeSinceDeath"), StatBase.timeStatType)
    .initIndependentStat()
    .registerStat();
    public static StatBase distanceWalkedStat = new StatBasic("stat.walkOneCm", new ChatComponentTranslation("stat.walkOneCm"), StatBase.distanceStatType)
    .initIndependentStat()
    .registerStat();
    public static StatBase distanceCrouchedStat = new StatBasic("stat.crouchOneCm", new ChatComponentTranslation("stat.crouchOneCm"), StatBase.distanceStatType)
    .initIndependentStat()
    .registerStat();
    public static StatBase distanceSprintedStat = new StatBasic("stat.sprintOneCm", new ChatComponentTranslation("stat.sprintOneCm"), StatBase.distanceStatType)
    .initIndependentStat()
    .registerStat();
    public static StatBase distanceSwumStat = new StatBasic("stat.swimOneCm", new ChatComponentTranslation("stat.swimOneCm"), StatBase.distanceStatType)
    .initIndependentStat()
    .registerStat();
    public static StatBase distanceFallenStat = new StatBasic("stat.fallOneCm", new ChatComponentTranslation("stat.fallOneCm"), StatBase.distanceStatType)
    .initIndependentStat()
    .registerStat();
    public static StatBase distanceClimbedStat = new StatBasic("stat.climbOneCm", new ChatComponentTranslation("stat.climbOneCm"), StatBase.distanceStatType)
    .initIndependentStat()
    .registerStat();
    public static StatBase distanceFlownStat = new StatBasic("stat.flyOneCm", new ChatComponentTranslation("stat.flyOneCm"), StatBase.distanceStatType)
    .initIndependentStat()
    .registerStat();
    public static StatBase distanceDoveStat = new StatBasic("stat.diveOneCm", new ChatComponentTranslation("stat.diveOneCm"), StatBase.distanceStatType)
    .initIndependentStat()
    .registerStat();
    public static StatBase distanceByMinecartStat = new StatBasic("stat.minecartOneCm", new ChatComponentTranslation("stat.minecartOneCm"), StatBase.distanceStatType)
    .initIndependentStat()
    .registerStat();
    public static StatBase distanceByBoatStat = new StatBasic("stat.boatOneCm", new ChatComponentTranslation("stat.boatOneCm"), StatBase.distanceStatType)
    .initIndependentStat()
    .registerStat();
    public static StatBase distanceByPigStat = new StatBasic("stat.pigOneCm", new ChatComponentTranslation("stat.pigOneCm"), StatBase.distanceStatType)
    .initIndependentStat()
    .registerStat();
    public static StatBase distanceByHorseStat = new StatBasic("stat.horseOneCm", new ChatComponentTranslation("stat.horseOneCm"), StatBase.distanceStatType)
    .initIndependentStat()
    .registerStat();
    public static StatBase jumpStat = new StatBasic("stat.jump", new ChatComponentTranslation("stat.jump")).initIndependentStat().registerStat();
    public static StatBase dropStat = new StatBasic("stat.drop", new ChatComponentTranslation("stat.drop")).initIndependentStat().registerStat();
    public static StatBase damageDealtStat = new StatBasic("stat.damageDealt", new ChatComponentTranslation("stat.damageDealt"), StatBase.divideByTen)
    .registerStat();
    public static StatBase damageTakenStat = new StatBasic("stat.damageTaken", new ChatComponentTranslation("stat.damageTaken"), StatBase.divideByTen)
    .registerStat();
    public static StatBase deathsStat = new StatBasic("stat.deaths", new ChatComponentTranslation("stat.deaths")).registerStat();
    public static StatBase mobKillsStat = new StatBasic("stat.mobKills", new ChatComponentTranslation("stat.mobKills")).registerStat();
    public static StatBase animalsBredStat = new StatBasic("stat.animalsBred", new ChatComponentTranslation("stat.animalsBred")).registerStat();
    public static StatBase playerKillsStat = new StatBasic("stat.playerKills", new ChatComponentTranslation("stat.playerKills")).registerStat();
    public static StatBase fishCaughtStat = new StatBasic("stat.fishCaught", new ChatComponentTranslation("stat.fishCaught")).registerStat();
    public static StatBase junkFishedStat = new StatBasic("stat.junkFished", new ChatComponentTranslation("stat.junkFished")).registerStat();
    public static StatBase treasureFishedStat = new StatBasic("stat.treasureFished", new ChatComponentTranslation("stat.treasureFished")).registerStat();
    public static StatBase timesTalkedToVillagerStat = new StatBasic("stat.talkedToVillager", new ChatComponentTranslation("stat.talkedToVillager")).registerStat();
    public static StatBase timesTradedWithVillagerStat = new StatBasic("stat.tradedWithVillager", new ChatComponentTranslation("stat.tradedWithVillager")).registerStat();

    /** Statistic counting how many cake slices the player ate. */
    public static StatBase cakeSlicesEatenStat = new StatBasic("stat.cakeSlicesEaten", new ChatComponentTranslation("stat.cakeSlicesEaten")).registerStat();

    /** Statistic counting how many times the player filled a cauldron. */
    public static StatBase cauldronFilledStat = new StatBasic("stat.cauldronFilled", new ChatComponentTranslation("stat.cauldronFilled")).registerStat();

    /**
     * Statistic counting how many times the player took water from a cauldron.
     */
    public static StatBase cauldronUsedStat = new StatBasic("stat.cauldronUsed", new ChatComponentTranslation("stat.cauldronUsed")).registerStat();

    /**
     * Statistic counting how many times the player washed dyed leather armor in a cauldron.
     */
    public static StatBase armorCleanedStat = new StatBasic("stat.armorCleaned", new ChatComponentTranslation("stat.armorCleaned")).registerStat();

    /**
     * Statistic counting how many times the player washed a banner pattern off in a cauldron.
     */
    public static StatBase bannerCleanedStat = new StatBasic("stat.bannerCleaned", new ChatComponentTranslation("stat.bannerCleaned")).registerStat();

    /** Statistic counting how many times the player opened a brewing stand. */
    public static StatBase brewingStandInteractionStat = new StatBasic("stat.brewingstandInteraction", new ChatComponentTranslation("stat.brewingstandInteraction"))
    .registerStat();

    /** Statistic counting how many times the player opened a beacon. */
    public static StatBase beaconInteractionStat = new StatBasic("stat.beaconInteraction", new ChatComponentTranslation("stat.beaconInteraction")).registerStat();

    /** Statistic counting how many times the player opened a dropper. */
    public static StatBase dropperInspectedStat = new StatBasic("stat.dropperInspected", new ChatComponentTranslation("stat.dropperInspected")).registerStat();

    /** Statistic counting how many times the player opened a hopper. */
    public static StatBase hopperInspectedStat = new StatBasic("stat.hopperInspected", new ChatComponentTranslation("stat.hopperInspected")).registerStat();

    /** Statistic counting how many times the player opened a dispenser. */
    public static StatBase dispenserInspectedStat = new StatBasic("stat.dispenserInspected", new ChatComponentTranslation("stat.dispenserInspected")).registerStat();

    /** Statistic counting how many times the player played a note block. */
    public static StatBase noteblockPlayedStat = new StatBasic("stat.noteblockPlayed", new ChatComponentTranslation("stat.noteblockPlayed")).registerStat();

    /** Statistic counting how many times the player tuned a note block. */
    public static StatBase noteblockTunedStat = new StatBasic("stat.noteblockTuned", new ChatComponentTranslation("stat.noteblockTuned")).registerStat();

    /** Statistic counting how many flowers the player put into flower pots. */
    public static StatBase flowerPottedStat = new StatBasic("stat.flowerPotted", new ChatComponentTranslation("stat.flowerPotted")).registerStat();

    /**
     * Statistic counting how many times the player triggered a trapped chest.
     */
    public static StatBase trappedChestTriggeredStat = new StatBasic("stat.trappedChestTriggered", new ChatComponentTranslation("stat.trappedChestTriggered"))
    .registerStat();

    /** Statistic counting how many times the player opened an ender chest. */
    public static StatBase enderChestOpenedStat = new StatBasic("stat.enderchestOpened", new ChatComponentTranslation("stat.enderchestOpened")).registerStat();

    /** Statistic counting how many items the player enchanted. */
    public static StatBase itemEnchantedStat = new StatBasic("stat.itemEnchanted", new ChatComponentTranslation("stat.itemEnchanted")).registerStat();

    /**
     * Statistic counting how many music discs the player played in a jukebox.
     */
    public static StatBase recordPlayedStat = new StatBasic("stat.recordPlayed", new ChatComponentTranslation("stat.recordPlayed")).registerStat();

    /** Statistic counting how many times the player opened a furnace. */
    public static StatBase furnaceInteractionStat = new StatBasic("stat.furnaceInteraction", new ChatComponentTranslation("stat.furnaceInteraction")).registerStat();

    /** Statistic counting how many times the player opened a crafting table. */
    public static StatBase craftingTableInteractionStat = new StatBasic("stat.craftingTableInteraction", new ChatComponentTranslation("stat.workbenchInteraction"))
    .registerStat();

    /** Statistic counting how many times the player opened a chest. */
    public static StatBase chestOpenedStat = new StatBasic("stat.chestOpened", new ChatComponentTranslation("stat.chestOpened")).registerStat();
    public static final StatBase[] mineBlockStatArray = new StatBase[4096];
    public static final StatBase[] objectCraftStats = new StatBase[32000];
    public static final StatBase[] objectUseStats = new StatBase[32000];
    public static final StatBase[] objectBreakStats = new StatBase[32000];

    public static void init()
    {
        initMiningStats();
        initStats();
        initItemDepleteStats();
        initCraftableStats();
        AchievementList.init();
        EntityList.init();
    }

    private static void initCraftableStats()
    {
        Set<Item> set = Sets.newHashSet();

        for (IRecipe recipe : CraftingManager.getInstance().getRecipeList())
        {
            if (recipe.getRecipeOutput() != null)
            {
                set.add(recipe.getRecipeOutput().getItem());
            }
        }

        for (ItemStack itemStack : FurnaceRecipes.instance().getSmeltingList().values())
        {
            set.add(itemStack.getItem());
        }

        for (Item item : set)
        {
            if (item != null)
            {
                int id = Item.getIdFromItem(item);
                String itemName = getItemName(item);

                if (itemName != null)
                {
                    objectCraftStats[id] = new StatCrafting(
                        "stat.craftItem.", itemName, new ChatComponentTranslation("stat.craftItem", new ItemStack(item).getChatComponent()), item
                    )
                    .registerStat();
                }
            }
        }

        replaceAllSimilarBlocks(objectCraftStats);
    }

    private static void initMiningStats()
    {
        for (Block block : Block.blockRegistry)
        {
            Item item = Item.getItemFromBlock(block);

            if (item != null)
            {
                int id = Block.getIdFromBlock(block);
                String itemName = getItemName(item);

                if (itemName != null && block.getEnableStats())
                {
                    mineBlockStatArray[id] = new StatCrafting(
                        "stat.mineBlock.", itemName, new ChatComponentTranslation("stat.mineBlock", new ItemStack(block).getChatComponent()), item
                    )
                    .registerStat();
                    objectMineStats.add((StatCrafting)mineBlockStatArray[id]);
                }
            }
        }

        replaceAllSimilarBlocks(mineBlockStatArray);
    }

    private static void initStats()
    {
        for (Item item : Item.itemRegistry)
        {
            if (item != null)
            {
                int id = Item.getIdFromItem(item);
                String itemName = getItemName(item);

                if (itemName != null)
                {
                    objectUseStats[id] = new StatCrafting("stat.useItem.", itemName, new ChatComponentTranslation("stat.useItem", new ItemStack(item).getChatComponent()), item)
                    .registerStat();

                    if (!(item instanceof ItemBlock))
                    {
                        itemStats.add((StatCrafting)objectUseStats[id]);
                    }
                }
            }
        }

        replaceAllSimilarBlocks(objectUseStats);
    }

    private static void initItemDepleteStats()
    {
        for (Item item : Item.itemRegistry)
        {
            if (item != null)
            {
                int id = Item.getIdFromItem(item);
                String itemName = getItemName(item);

                if (itemName != null && item.isDamageable())
                {
                    objectBreakStats[id] = new StatCrafting(
                        "stat.breakItem.", itemName, new ChatComponentTranslation("stat.breakItem", new ItemStack(item).getChatComponent()), item
                    )
                    .registerStat();
                }
            }
        }

        replaceAllSimilarBlocks(objectBreakStats);
    }

    private static String getItemName(Item itemIn)
    {
        ResourceLocation name = Item.itemRegistry.getNameForObject(itemIn);
        return name != null ? name.toString().replace(':', '.') : null;
    }

    private static void replaceAllSimilarBlocks(StatBase[] stat)
    {
        mergeStatBases(stat, Blocks.water, Blocks.flowing_water);
        mergeStatBases(stat, Blocks.lava, Blocks.flowing_lava);
        mergeStatBases(stat, Blocks.lit_pumpkin, Blocks.pumpkin);
        mergeStatBases(stat, Blocks.lit_furnace, Blocks.furnace);
        mergeStatBases(stat, Blocks.lit_redstone_ore, Blocks.redstone_ore);
        mergeStatBases(stat, Blocks.powered_repeater, Blocks.unpowered_repeater);
        mergeStatBases(stat, Blocks.powered_comparator, Blocks.unpowered_comparator);
        mergeStatBases(stat, Blocks.redstone_torch, Blocks.unlit_redstone_torch);
        mergeStatBases(stat, Blocks.lit_redstone_lamp, Blocks.redstone_lamp);
        mergeStatBases(stat, Blocks.double_stone_slab, Blocks.stone_slab);
        mergeStatBases(stat, Blocks.double_wooden_slab, Blocks.wooden_slab);
        mergeStatBases(stat, Blocks.double_stone_slab2, Blocks.stone_slab2);
        mergeStatBases(stat, Blocks.grass, Blocks.dirt);
        mergeStatBases(stat, Blocks.farmland, Blocks.dirt);
    }

    private static void mergeStatBases(StatBase[] statBaseIn, Block block1, Block block2)
    {
        int id = Block.getIdFromBlock(block1);
        int otherBlockId = Block.getIdFromBlock(block2);

        if (statBaseIn[id] != null && statBaseIn[otherBlockId] == null)
        {
            statBaseIn[otherBlockId] = statBaseIn[id];
        }
        else
        {
            allStats.remove(statBaseIn[id]);
            objectMineStats.remove(statBaseIn[id]);
            generalStats.remove(statBaseIn[id]);
            statBaseIn[id] = statBaseIn[otherBlockId];
        }
    }

    public static StatBase getStatKillEntity(EntityList.EntityEggInfo eggInfo)
    {
        String string = EntityList.getStringFromID(eggInfo.spawnedID);
        return string == null
               ? null
               : new StatBase("stat.killEntity." + string, new ChatComponentTranslation("stat.entityKill", new ChatComponentTranslation("entity." + string + ".name")))
               .registerStat();
    }

    public static StatBase getStatEntityKilledBy(EntityList.EntityEggInfo eggInfo)
    {
        String string = EntityList.getStringFromID(eggInfo.spawnedID);
        return string == null
               ? null
               : new StatBase("stat.entityKilledBy." + string, new ChatComponentTranslation("stat.entityKilledBy", new ChatComponentTranslation("entity." + string + ".name")))
               .registerStat();
    }

    public static StatBase getOneShotStat(String statName)
    {
        return oneShotStats.get(statName);
    }
}
