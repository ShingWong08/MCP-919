package net.minecraft.stats;

import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.util.Locale;
import net.minecraft.event.HoverEvent;
import net.minecraft.scoreboard.IScoreObjectiveCriteria;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.IJsonSerializable;

public class StatBase
{
    public final String statId;
    private final IChatComponent statName;
    public boolean isIndependent;
    private final IStatType type;
    private final IScoreObjectiveCriteria objectiveCriteria;
    private Class<? extends IJsonSerializable> serializableClazz;
    private static NumberFormat numberFormat = NumberFormat.getIntegerInstance(Locale.US);
    public static IStatType simpleStatType = new IStatType()
    {
        @Override
        public String format(int number)
        {
            return StatBase.numberFormat.format(number);
        }
    };
    private static DecimalFormat decimalFormat = new DecimalFormat("########0.00");
    public static IStatType timeStatType = new IStatType()
    {
        @Override
        public String format(int number)
        {
            double seconds = number / 20.0;
            double minutes = seconds / 60.0;
            double hours = minutes / 60.0;
            double days = hours / 24.0;
            double years = days / 365.0;

            if (years > 0.5)
            {
                return StatBase.decimalFormat.format(years) + " y";
            }
            else if (days > 0.5)
            {
                return StatBase.decimalFormat.format(days) + " d";
            }
            else if (hours > 0.5)
            {
                return StatBase.decimalFormat.format(hours) + " h";
            }
            else
            {
                return minutes > 0.5 ? StatBase.decimalFormat.format(minutes) + " m" : seconds + " s";
            }
        }
    };
    public static IStatType distanceStatType = new IStatType()
    {
        @Override
        public String format(int number)
        {
            double meters = number / 100.0;
            double kilometers = meters / 1000.0;

            if (kilometers > 0.5)
            {
                return StatBase.decimalFormat.format(kilometers) + " km";
            }
            else
            {
                return meters > 0.5 ? StatBase.decimalFormat.format(meters) + " m" : number + " cm";
            }
        }
    };
    public static IStatType divideByTen = new IStatType()
    {
        @Override
        public String format(int number)
        {
            return StatBase.decimalFormat.format(number * 0.1);
        }
    };

    public StatBase(String statIdIn, IChatComponent statNameIn, IStatType typeIn)
    {
        this.statId = statIdIn;
        this.statName = statNameIn;
        this.type = typeIn;
        this.objectiveCriteria = new ObjectiveStat(this);
        IScoreObjectiveCriteria.INSTANCES.put(this.objectiveCriteria.getName(), this.objectiveCriteria);
    }

    public StatBase(String statIdIn, IChatComponent statNameIn)
    {
        this(statIdIn, statNameIn, simpleStatType);
    }

    public StatBase initIndependentStat()
    {
        this.isIndependent = true;
        return this;
    }

    public StatBase registerStat()
    {
        if (StatList.oneShotStats.containsKey(this.statId))
        {
            throw new RuntimeException(
                "Duplicate stat id: \""
                + StatList.oneShotStats.get(this.statId).statName
                + "\" and \""
                + this.statName
                + "\" at id "
                + this.statId
            );
        }

        StatList.allStats.add(this);
        StatList.oneShotStats.put(this.statId, this);
        return this;
    }

    public boolean isAchievement()
    {
        return false;
    }

    public String format(int number)
    {
        return this.type.format(number);
    }

    public IChatComponent getStatName()
    {
        IChatComponent chatComponent = this.statName.createCopy();
        chatComponent.getChatStyle().setColor(EnumChatFormatting.GRAY);
        chatComponent.getChatStyle().setChatHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_ACHIEVEMENT, new ChatComponentText(this.statId)));
        return chatComponent;
    }

    public IChatComponent createChatComponent()
    {
        IChatComponent statName = this.getStatName();
        IChatComponent chatComponent = new ChatComponentText("[").appendSibling(statName).appendText("]");
        chatComponent.setChatStyle(statName.getChatStyle());
        return chatComponent;
    }

    @Override
    public boolean equals(Object p_equals_1_)
    {
        if (this == p_equals_1_)
        {
            return true;
        }
        else if (p_equals_1_ != null && this.getClass() == p_equals_1_.getClass())
        {
            StatBase statBase = (StatBase)p_equals_1_;
            return this.statId.equals(statBase.statId);
        }
        else
        {
            return false;
        }
    }

    @Override
    public int hashCode()
    {
        return this.statId.hashCode();
    }

    @Override
    public String toString()
    {
        return "Stat{id="
               + this.statId
               + ", nameId="
               + this.statName
               + ", awardLocallyOnly="
               + this.isIndependent
               + ", formatter="
               + this.type
               + ", objectiveCriteria="
               + this.objectiveCriteria
               + '}';
    }

    public IScoreObjectiveCriteria getCriteria()
    {
        return this.objectiveCriteria;
    }

    public Class<? extends IJsonSerializable> getSerializableClazz()
    {
        return this.serializableClazz;
    }

    /**
     * Sets the IJsonSerializable class used to store extra progress data for this stat and returns the stat for
     * chaining.
     */
    public StatBase setSerializableClazz(Class<? extends IJsonSerializable> serializableClass)
    {
        this.serializableClazz = serializableClass;
        return this;
    }
}
