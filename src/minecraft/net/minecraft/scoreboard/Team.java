package net.minecraft.scoreboard;

import com.google.common.collect.Maps;
import java.util.Collection;
import java.util.Map;

public abstract class Team
{
    public boolean isSameTeam(Team other)
    {
        return other == null ? false : this == other;
    }

    public abstract String getRegisteredName();

    public abstract String formatString(String input);

    public abstract boolean getSeeFriendlyInvisiblesEnabled();

    public abstract boolean getAllowFriendlyFire();

    public abstract Team.EnumVisible getNameTagVisibility();

    public abstract Collection<String> getMembershipCollection();

    public abstract Team.EnumVisible getDeathMessageVisibility();

    public enum EnumVisible
    {
        ALWAYS("always", 0),
        NEVER("never", 1),
        HIDE_FOR_OTHER_TEAMS("hideForOtherTeams", 2),
        HIDE_FOR_OWN_TEAM("hideForOwnTeam", 3);

        private static Map<String, Team.EnumVisible> nameToVisibility = Maps.newHashMap();
        public final String internalName;
        public final int id;

        public static String[] getNames()
        {
            return nameToVisibility.keySet().toArray(new String[nameToVisibility.size()]);
        }

        public static Team.EnumVisible getByName(String nameIn)
        {
            return nameToVisibility.get(nameIn);
        }

        EnumVisible(String nameIn, int idIn)
        {
            this.internalName = nameIn;
            this.id = idIn;
        }

        static {
            for (Team.EnumVisible team$enumvisible : values())
            {
                nameToVisibility.put(team$enumvisible.internalName, team$enumvisible);
            }
        }
    }
}
