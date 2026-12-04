package net.minecraft.scoreboard;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.WorldSavedData;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class ScoreboardSaveData extends WorldSavedData
{
    private static final Logger logger = LogManager.getLogger();
    private Scoreboard theScoreboard;
    private NBTTagCompound delayedInitNbt;

    public ScoreboardSaveData()
    {
        this("scoreboard");
    }

    public ScoreboardSaveData(String name)
    {
        super(name);
    }

    public void setScoreboard(Scoreboard scoreboardIn)
    {
        this.theScoreboard = scoreboardIn;

        if (this.delayedInitNbt != null)
        {
            this.readFromNBT(this.delayedInitNbt);
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt)
    {
        if (this.theScoreboard == null)
        {
            this.delayedInitNbt = nbt;
        }
        else
        {
            this.readObjectives(nbt.getTagList("Objectives", 10));
            this.readScores(nbt.getTagList("PlayerScores", 10));

            if (nbt.hasKey("DisplaySlots", 10))
            {
                this.readDisplayConfig(nbt.getCompoundTag("DisplaySlots"));
            }

            if (nbt.hasKey("Teams", 9))
            {
                this.readTeams(nbt.getTagList("Teams", 10));
            }
        }
    }

    protected void readTeams(NBTTagList tagList)
    {
        for (int index = 0; index < tagList.tagCount(); index++)
        {
            NBTTagCompound compoundTagAt = tagList.getCompoundTagAt(index);
            String string = compoundTagAt.getString("Name");

            if (string.length() > 16)
            {
                string = string.substring(0, 16);
            }

            ScorePlayerTeam scorePlayerTeam = this.theScoreboard.createTeam(string);
            String teamDisplayName = compoundTagAt.getString("DisplayName");

            if (teamDisplayName.length() > 32)
            {
                teamDisplayName = teamDisplayName.substring(0, 32);
            }

            scorePlayerTeam.setTeamName(teamDisplayName);

            if (compoundTagAt.hasKey("TeamColor", 8))
            {
                scorePlayerTeam.setChatFormat(EnumChatFormatting.getValueByName(compoundTagAt.getString("TeamColor")));
            }

            scorePlayerTeam.setNamePrefix(compoundTagAt.getString("Prefix"));
            scorePlayerTeam.setNameSuffix(compoundTagAt.getString("Suffix"));

            if (compoundTagAt.hasKey("AllowFriendlyFire", 99))
            {
                scorePlayerTeam.setAllowFriendlyFire(compoundTagAt.getBoolean("AllowFriendlyFire"));
            }

            if (compoundTagAt.hasKey("SeeFriendlyInvisibles", 99))
            {
                scorePlayerTeam.setSeeFriendlyInvisiblesEnabled(compoundTagAt.getBoolean("SeeFriendlyInvisibles"));
            }

            if (compoundTagAt.hasKey("NameTagVisibility", 8))
            {
                Team.EnumVisible team$enumvisible = Team.EnumVisible.getByName(compoundTagAt.getString("NameTagVisibility"));

                if (team$enumvisible != null)
                {
                    scorePlayerTeam.setNameTagVisibility(team$enumvisible);
                }
            }

            if (compoundTagAt.hasKey("DeathMessageVisibility", 8))
            {
                Team.EnumVisible team$enumvisible1 = Team.EnumVisible.getByName(compoundTagAt.getString("DeathMessageVisibility"));

                if (team$enumvisible1 != null)
                {
                    scorePlayerTeam.setDeathMessageVisibility(team$enumvisible1);
                }
            }

            this.loadTeamPlayers(scorePlayerTeam, compoundTagAt.getTagList("Players", 8));
        }
    }

    protected void loadTeamPlayers(ScorePlayerTeam playerTeam, NBTTagList tagList)
    {
        for (int index = 0; index < tagList.tagCount(); index++)
        {
            this.theScoreboard.addPlayerToTeam(tagList.getStringTagAt(index), playerTeam.getRegisteredName());
        }
    }

    protected void readDisplayConfig(NBTTagCompound compound)
    {
        for (int index = 0; index < 19; index++)
        {
            if (compound.hasKey("slot_" + index, 8))
            {
                String string = compound.getString("slot_" + index);
                ScoreObjective objective = this.theScoreboard.getObjective(string);
                this.theScoreboard.setObjectiveInDisplaySlot(index, objective);
            }
        }
    }

    protected void readObjectives(NBTTagList nbt)
    {
        for (int index = 0; index < nbt.tagCount(); index++)
        {
            NBTTagCompound compoundTagAt = nbt.getCompoundTagAt(index);
            IScoreObjectiveCriteria scoreObjectiveCriteria = IScoreObjectiveCriteria.INSTANCES.get(compoundTagAt.getString("CriteriaName"));

            if (scoreObjectiveCriteria != null)
            {
                String string = compoundTagAt.getString("Name");

                if (string.length() > 16)
                {
                    string = string.substring(0, 16);
                }

                ScoreObjective scoreObjective = this.theScoreboard.addScoreObjective(string, scoreObjectiveCriteria);
                scoreObjective.setDisplayName(compoundTagAt.getString("DisplayName"));
                scoreObjective.setRenderType(IScoreObjectiveCriteria.EnumRenderType.getByName(compoundTagAt.getString("RenderType")));
            }
        }
    }

    protected void readScores(NBTTagList nbt)
    {
        for (int index = 0; index < nbt.tagCount(); index++)
        {
            NBTTagCompound compoundTagAt = nbt.getCompoundTagAt(index);
            ScoreObjective objective = this.theScoreboard.getObjective(compoundTagAt.getString("Objective"));
            String string = compoundTagAt.getString("Name");

            if (string.length() > 40)
            {
                string = string.substring(0, 40);
            }

            Score value = this.theScoreboard.getValueFromObjective(string, objective);
            value.setScorePoints(compoundTagAt.getInteger("Score"));

            if (compoundTagAt.hasKey("Locked"))
            {
                value.setLocked(compoundTagAt.getBoolean("Locked"));
            }
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt)
    {
        if (this.theScoreboard == null)
        {
            logger.warn("Tried to save scoreboard without having a scoreboard...");
        }
        else
        {
            nbt.setTag("Objectives", this.objectivesToNbt());
            nbt.setTag("PlayerScores", this.scoresToNbt());
            nbt.setTag("Teams", this.teamsToNbt());
            this.fillInDisplaySlots(nbt);
        }
    }

    protected NBTTagList teamsToNbt()
    {
        NBTTagList nbtTagList = new NBTTagList();

        for (ScorePlayerTeam scorePlayerTeam : this.theScoreboard.getTeams())
        {
            NBTTagCompound nbtTagCompound = new NBTTagCompound();
            nbtTagCompound.setString("Name", scorePlayerTeam.getRegisteredName());
            nbtTagCompound.setString("DisplayName", scorePlayerTeam.getTeamName());

            if (scorePlayerTeam.getChatFormat().getColorIndex() >= 0)
            {
                nbtTagCompound.setString("TeamColor", scorePlayerTeam.getChatFormat().getFriendlyName());
            }

            nbtTagCompound.setString("Prefix", scorePlayerTeam.getColorPrefix());
            nbtTagCompound.setString("Suffix", scorePlayerTeam.getColorSuffix());
            nbtTagCompound.setBoolean("AllowFriendlyFire", scorePlayerTeam.getAllowFriendlyFire());
            nbtTagCompound.setBoolean("SeeFriendlyInvisibles", scorePlayerTeam.getSeeFriendlyInvisiblesEnabled());
            nbtTagCompound.setString("NameTagVisibility", scorePlayerTeam.getNameTagVisibility().internalName);
            nbtTagCompound.setString("DeathMessageVisibility", scorePlayerTeam.getDeathMessageVisibility().internalName);
            NBTTagList memberTagList = new NBTTagList();

            for (String data : scorePlayerTeam.getMembershipCollection())
            {
                memberTagList.appendTag(new NBTTagString(data));
            }

            nbtTagCompound.setTag("Players", memberTagList);
            nbtTagList.appendTag(nbtTagCompound);
        }

        return nbtTagList;
    }

    protected void fillInDisplaySlots(NBTTagCompound compound)
    {
        NBTTagCompound nbtTagCompound = new NBTTagCompound();
        boolean hasAnyDisplaySlot = false;

        for (int index = 0; index < 19; index++)
        {
            ScoreObjective objectiveInDisplaySlot = this.theScoreboard.getObjectiveInDisplaySlot(index);

            if (objectiveInDisplaySlot != null)
            {
                nbtTagCompound.setString("slot_" + index, objectiveInDisplaySlot.getName());
                hasAnyDisplaySlot = true;
            }
        }

        if (hasAnyDisplaySlot)
        {
            compound.setTag("DisplaySlots", nbtTagCompound);
        }
    }

    protected NBTTagList objectivesToNbt()
    {
        NBTTagList nbtTagList = new NBTTagList();

        for (ScoreObjective scoreObjective : this.theScoreboard.getScoreObjectives())
        {
            if (scoreObjective.getCriteria() != null)
            {
                NBTTagCompound nbtTagCompound = new NBTTagCompound();
                nbtTagCompound.setString("Name", scoreObjective.getName());
                nbtTagCompound.setString("CriteriaName", scoreObjective.getCriteria().getName());
                nbtTagCompound.setString("DisplayName", scoreObjective.getDisplayName());
                nbtTagCompound.setString("RenderType", scoreObjective.getRenderType().getRenderType());
                nbtTagList.appendTag(nbtTagCompound);
            }
        }

        return nbtTagList;
    }

    protected NBTTagList scoresToNbt()
    {
        NBTTagList nbtTagList = new NBTTagList();

        for (Score score : this.theScoreboard.getScores())
        {
            if (score.getObjective() != null)
            {
                NBTTagCompound nbtTagCompound = new NBTTagCompound();
                nbtTagCompound.setString("Name", score.getPlayerName());
                nbtTagCompound.setString("Objective", score.getObjective().getName());
                nbtTagCompound.setInteger("Score", score.getScorePoints());
                nbtTagCompound.setBoolean("Locked", score.isLocked());
                nbtTagList.appendTag(nbtTagCompound);
            }
        }

        return nbtTagList;
    }
}
