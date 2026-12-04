package net.minecraft.stats;

import com.google.common.collect.Maps;
import java.util.Map;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.IJsonSerializable;
import net.minecraft.util.TupleIntJsonSerializable;

public class StatFileWriter
{
    protected final Map<StatBase, TupleIntJsonSerializable> statsData = Maps.newConcurrentMap();

    public boolean hasAchievementUnlocked(Achievement achievementIn)
    {
        return this.readStat(achievementIn) > 0;
    }

    public boolean canUnlockAchievement(Achievement achievementIn)
    {
        return achievementIn.parentAchievement == null || this.hasAchievementUnlocked(achievementIn.parentAchievement);
    }

    /**
     * Returns how many locked parent achievements stand between the given achievement and being unlockable, or 0 if it
     * is already unlocked.
     */
    public int countRequirementsUntilAvailable(Achievement targetAchievement)
    {
        if (this.hasAchievementUnlocked(targetAchievement))
        {
            return 0;
        }

        int lockedParentCount = 0;

        for (Achievement parentAchievement = targetAchievement.parentAchievement; parentAchievement != null && !this.hasAchievementUnlocked(parentAchievement); lockedParentCount++)
        {
            parentAchievement = parentAchievement.parentAchievement;
        }

        return lockedParentCount;
    }

    public void increaseStat(EntityPlayer player, StatBase stat, int amount)
    {
        if (!stat.isAchievement() || this.canUnlockAchievement((Achievement)stat))
        {
            this.unlockAchievement(player, stat, this.readStat(stat) + amount);
        }
    }

    public void unlockAchievement(EntityPlayer playerIn, StatBase statIn, int statValue)
    {
        TupleIntJsonSerializable tupleIntJsonSerializable = this.statsData.get(statIn);

        if (tupleIntJsonSerializable == null)
        {
            tupleIntJsonSerializable = new TupleIntJsonSerializable();
            this.statsData.put(statIn, tupleIntJsonSerializable);
        }

        tupleIntJsonSerializable.setIntegerValue(statValue);
    }

    public int readStat(StatBase stat)
    {
        TupleIntJsonSerializable tupleIntJsonSerializable = this.statsData.get(stat);
        return tupleIntJsonSerializable == null ? 0 : tupleIntJsonSerializable.getIntegerValue();
    }

    public <T extends IJsonSerializable> T getStatProgress(StatBase statBase)
    {
        TupleIntJsonSerializable tupleIntJsonSerializable = this.statsData.get(statBase);
        return tupleIntJsonSerializable != null ? tupleIntJsonSerializable.getJsonSerializableValue() : null;
    }

    public <T extends IJsonSerializable> T setStatProgress(StatBase statBase, T progress)
    {
        TupleIntJsonSerializable tupleIntJsonSerializable = this.statsData.get(statBase);

        if (tupleIntJsonSerializable == null)
        {
            tupleIntJsonSerializable = new TupleIntJsonSerializable();
            this.statsData.put(statBase, tupleIntJsonSerializable);
        }

        tupleIntJsonSerializable.setJsonSerializableValue(progress);
        return progress;
    }
}
