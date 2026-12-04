package net.minecraft.scoreboard;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumChatFormatting;

public class Scoreboard
{
    private final Map<String, ScoreObjective> scoreObjectives = Maps.newHashMap();
    private final Map<IScoreObjectiveCriteria, List<ScoreObjective>> scoreObjectiveCriterias = Maps.newHashMap();
    private final Map<String, Map<ScoreObjective, Score>> entitiesScoreObjectives = Maps.newHashMap();
    private final ScoreObjective[] objectiveDisplaySlots = new ScoreObjective[19];
    private final Map<String, ScorePlayerTeam> teams = Maps.newHashMap();
    private final Map<String, ScorePlayerTeam> teamMemberships = Maps.newHashMap();
    private static String[] displaySlots = null;

    public ScoreObjective getObjective(String name)
    {
        return this.scoreObjectives.get(name);
    }

    public ScoreObjective addScoreObjective(String name, IScoreObjectiveCriteria criteria)
    {
        if (name.length() > 16)
        {
            throw new IllegalArgumentException("The objective name '" + name + "' is too long!");
        }

        ScoreObjective objective = this.getObjective(name);

        if (objective != null)
        {
            throw new IllegalArgumentException("An objective with the name '" + name + "' already exists!");
        }

        objective = new ScoreObjective(this, name, criteria);
        List<ScoreObjective> list = this.scoreObjectiveCriterias.get(criteria);

        if (list == null)
        {
            list = Lists.newArrayList();
            this.scoreObjectiveCriterias.put(criteria, list);
        }

        list.add(objective);
        this.scoreObjectives.put(name, objective);
        this.onScoreObjectiveAdded(objective);
        return objective;
    }

    public Collection<ScoreObjective> getObjectivesFromCriteria(IScoreObjectiveCriteria criteria)
    {
        Collection<ScoreObjective> collection = this.scoreObjectiveCriterias.get(criteria);
        return collection == null ? Lists.newArrayList() : Lists.newArrayList(collection);
    }

    public boolean entityHasObjective(String name, ScoreObjective objective)
    {
        Map<ScoreObjective, Score> map = this.entitiesScoreObjectives.get(name);

        if (map == null)
        {
            return false;
        }

        Score score = map.get(objective);
        return score != null;
    }

    public Score getValueFromObjective(String name, ScoreObjective objective)
    {
        if (name.length() > 40)
        {
            throw new IllegalArgumentException("The player name '" + name + "' is too long!");
        }

        Map<ScoreObjective, Score> map = this.entitiesScoreObjectives.get(name);

        if (map == null)
        {
            map = Maps.newHashMap();
            this.entitiesScoreObjectives.put(name, map);
        }

        Score score = map.get(objective);

        if (score == null)
        {
            score = new Score(this, objective, name);
            map.put(objective, score);
        }

        return score;
    }

    public Collection<Score> getSortedScores(ScoreObjective objective)
    {
        List<Score> list = Lists.newArrayList();

        for (Map<ScoreObjective, Score> map : this.entitiesScoreObjectives.values())
        {
            Score score = map.get(objective);

            if (score != null)
            {
                list.add(score);
            }
        }

        Collections.sort(list, Score.scoreComparator);
        return list;
    }

    public Collection<ScoreObjective> getScoreObjectives()
    {
        return this.scoreObjectives.values();
    }

    public Collection<String> getObjectiveNames()
    {
        return this.entitiesScoreObjectives.keySet();
    }

    public void removeObjectiveFromEntity(String name, ScoreObjective objective)
    {
        if (objective == null)
        {
            Map<ScoreObjective, Score> map = this.entitiesScoreObjectives.remove(name);

            if (map != null)
            {
                this.onAllScoresRemoved(name);
            }
        }
        else
        {
            Map<ScoreObjective, Score> entityScores = this.entitiesScoreObjectives.get(name);

            if (entityScores != null)
            {
                Score score = entityScores.remove(objective);

                if (entityScores.size() < 1)
                {
                    Map<ScoreObjective, Score> removedScores = this.entitiesScoreObjectives.remove(name);

                    if (removedScores != null)
                    {
                        this.onAllScoresRemoved(name);
                    }
                }
                else if (score != null)
                {
                    this.onObjectiveScoreRemoved(name, objective);
                }
            }
        }
    }

    public Collection<Score> getScores()
    {
        Collection<Map<ScoreObjective, Score>> collection = this.entitiesScoreObjectives.values();
        List<Score> list = Lists.newArrayList();

        for (Map<ScoreObjective, Score> map : collection)
        {
            list.addAll(map.values());
        }

        return list;
    }

    public Map<ScoreObjective, Score> getObjectivesForEntity(String name)
    {
        Map<ScoreObjective, Score> map = this.entitiesScoreObjectives.get(name);

        if (map == null)
        {
            map = Maps.newHashMap();
        }

        return map;
    }

    public void removeObjective(ScoreObjective objective)
    {
        this.scoreObjectives.remove(objective.getName());

        for (int index = 0; index < 19; index++)
        {
            if (this.getObjectiveInDisplaySlot(index) == objective)
            {
                this.setObjectiveInDisplaySlot(index, null);
            }
        }

        List<ScoreObjective> list = this.scoreObjectiveCriterias.get(objective.getCriteria());

        if (list != null)
        {
            list.remove(objective);
        }

        for (Map<ScoreObjective, Score> map : this.entitiesScoreObjectives.values())
        {
            map.remove(objective);
        }

        this.onScoreObjectiveRemoved(objective);
    }

    public void setObjectiveInDisplaySlot(int objectiveSlot, ScoreObjective objective)
    {
        this.objectiveDisplaySlots[objectiveSlot] = objective;
    }

    public ScoreObjective getObjectiveInDisplaySlot(int slotIn)
    {
        return this.objectiveDisplaySlots[slotIn];
    }

    public ScorePlayerTeam getTeam(String teamName)
    {
        return this.teams.get(teamName);
    }

    public ScorePlayerTeam createTeam(String name)
    {
        if (name.length() > 16)
        {
            throw new IllegalArgumentException("The team name '" + name + "' is too long!");
        }

        ScorePlayerTeam team = this.getTeam(name);

        if (team != null)
        {
            throw new IllegalArgumentException("A team with the name '" + name + "' already exists!");
        }

        team = new ScorePlayerTeam(this, name);
        this.teams.put(name, team);
        this.broadcastTeamCreated(team);
        return team;
    }

    public void removeTeam(ScorePlayerTeam playerTeam)
    {
        this.teams.remove(playerTeam.getRegisteredName());

        for (String string : playerTeam.getMembershipCollection())
        {
            this.teamMemberships.remove(string);
        }

        this.broadcastTeamRemove(playerTeam);
    }

    public boolean addPlayerToTeam(String player, String newTeam)
    {
        if (player.length() > 40)
        {
            throw new IllegalArgumentException("The player name '" + player + "' is too long!");
        }

        if (!this.teams.containsKey(newTeam))
        {
            return false;
        }

        ScorePlayerTeam team = this.getTeam(newTeam);

        if (this.getPlayersTeam(player) != null)
        {
            this.removePlayerFromTeams(player);
        }

        this.teamMemberships.put(player, team);
        team.getMembershipCollection().add(player);
        return true;
    }

    public boolean removePlayerFromTeams(String playerName)
    {
        ScorePlayerTeam playersTeam = this.getPlayersTeam(playerName);

        if (playersTeam != null)
        {
            this.removePlayerFromTeam(playerName, playersTeam);
            return true;
        }
        else
        {
            return false;
        }
    }

    public void removePlayerFromTeam(String username, ScorePlayerTeam playerTeam)
    {
        if (this.getPlayersTeam(username) != playerTeam)
        {
            throw new IllegalStateException("Player is either on another team or not on any team. Cannot remove from team '" + playerTeam.getRegisteredName() + "'.");
        }

        this.teamMemberships.remove(username);
        playerTeam.getMembershipCollection().remove(username);
    }

    public Collection<String> getTeamNames()
    {
        return this.teams.keySet();
    }

    public Collection<ScorePlayerTeam> getTeams()
    {
        return this.teams.values();
    }

    public ScorePlayerTeam getPlayersTeam(String username)
    {
        return this.teamMemberships.get(username);
    }

    public void onScoreObjectiveAdded(ScoreObjective scoreObjectiveIn)
    {
    }

    public void onObjectiveDisplayNameChanged(ScoreObjective objective)
    {
    }

    public void onScoreObjectiveRemoved(ScoreObjective objective)
    {
    }

    public void onScoreUpdated(Score scoreIn)
    {
    }

    /**
     * Called when all scores of an entity are removed.
     */
    public void onAllScoresRemoved(String scoreName)
    {
    }

    /**
     * Called when one objective's score is removed from an entity.
     */
    public void onObjectiveScoreRemoved(String scoreName, ScoreObjective objective)
    {
    }

    public void broadcastTeamCreated(ScorePlayerTeam playerTeam)
    {
    }

    public void sendTeamUpdate(ScorePlayerTeam playerTeam)
    {
    }

    public void broadcastTeamRemove(ScorePlayerTeam playerTeam)
    {
    }

    public static String getObjectiveDisplaySlot(int id)
    {
        switch (id)
        {
            case 0:
                return "list";

            case 1:
                return "sidebar";

            case 2:
                return "belowName";

            default:
                if (id >= 3 && id <= 18)
                {
                    EnumChatFormatting chatFormatting = EnumChatFormatting.fromColorIndex(id - 3);

                    if (chatFormatting != null && chatFormatting != EnumChatFormatting.RESET)
                    {
                        return "sidebar.team." + chatFormatting.getFriendlyName();
                    }
                }

                return null;
        }
    }

    public static int getObjectiveDisplaySlotNumber(String name)
    {
        if (name.equalsIgnoreCase("list"))
        {
            return 0;
        }

        if (name.equalsIgnoreCase("sidebar"))
        {
            return 1;
        }

        if (name.equalsIgnoreCase("belowName"))
        {
            return 2;
        }

        if (name.startsWith("sidebar.team."))
        {
            String friendlyName = name.substring("sidebar.team.".length());
            EnumChatFormatting value = EnumChatFormatting.getValueByName(friendlyName);

            if (value != null && value.getColorIndex() >= 0)
            {
                return value.getColorIndex() + 3;
            }
        }

        return -1;
    }

    public static String[] getDisplaySlotStrings()
    {
        if (displaySlots == null)
        {
            displaySlots = new String[19];

            for (int index = 0; index < 19; index++)
            {
                displaySlots[index] = getObjectiveDisplaySlot(index);
            }
        }

        return displaySlots;
    }

    public void removeEntity(Entity entityIn)
    {
        if (entityIn != null && !(entityIn instanceof EntityPlayer) && !entityIn.isEntityAlive())
        {
            String name = entityIn.getUniqueID().toString();
            this.removeObjectiveFromEntity(name, null);
            this.removePlayerFromTeams(name);
        }
    }
}
