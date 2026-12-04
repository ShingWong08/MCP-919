package net.minecraft.stats;

import net.minecraft.item.Item;
import net.minecraft.scoreboard.IScoreObjectiveCriteria;
import net.minecraft.util.IChatComponent;

public class StatCrafting extends StatBase
{
    private final Item item;

    public StatCrafting(String string, String statIdSuffix, IChatComponent statNameIn, Item item)
    {
        super(string + statIdSuffix, statNameIn);
        this.item = item;
        int id = Item.getIdFromItem(item);

        if (id != 0)
        {
            IScoreObjectiveCriteria.INSTANCES.put(string + id, this.getCriteria());
        }
    }

    /**
     * Returns the item this crafting, mining, use or break statistic is counted for.
     */
    public Item getItem()
    {
        return this.item;
    }
}
