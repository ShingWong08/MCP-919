package net.minecraft.scoreboard;

import java.util.List;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;

public class ScoreHealthCriteria extends ScoreDummyCriteria
{
    public ScoreHealthCriteria(String name)
    {
        super(name);
    }

    @Override
    public int setScore(List<EntityPlayer> list)
    {
        float averageHealth = 0.0F;

        for (EntityPlayer entityPlayer : list)
        {
            averageHealth += entityPlayer.getHealth() + entityPlayer.getAbsorptionAmount();
        }

        if (list.size() > 0)
        {
            averageHealth /= list.size();
        }

        return MathHelper.ceiling_float_int(averageHealth);
    }

    @Override
    public boolean isReadOnly()
    {
        return true;
    }

    @Override
    public IScoreObjectiveCriteria.EnumRenderType getRenderType()
    {
        return IScoreObjectiveCriteria.EnumRenderType.HEARTS;
    }
}
