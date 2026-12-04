package net.minecraft.scoreboard;

import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S3BPacketScoreboardObjective;
import net.minecraft.network.play.server.S3CPacketUpdateScore;
import net.minecraft.network.play.server.S3DPacketDisplayScoreboard;
import net.minecraft.network.play.server.S3EPacketTeams;
import net.minecraft.server.MinecraftServer;

public class ServerScoreboard extends Scoreboard
{
    private final MinecraftServer scoreboardMCServer;
    private final Set<ScoreObjective> addedObjectives = Sets.newHashSet();
    private ScoreboardSaveData scoreboardSaveData;

    public ServerScoreboard(MinecraftServer mcServer)
    {
        this.scoreboardMCServer = mcServer;
    }

    @Override
    public void onScoreUpdated(Score scoreIn)
    {
        super.onScoreUpdated(scoreIn);

        if (this.addedObjectives.contains(scoreIn.getObjective()))
        {
            this.scoreboardMCServer.getConfigurationManager().sendPacketToAllPlayers(new S3CPacketUpdateScore(scoreIn));
        }

        this.markSaveDataDirty();
    }

    @Override

    /**
     * Called when all scores of an entity are removed.
     */
    public void onAllScoresRemoved(String scoreName)
    {
        super.onAllScoresRemoved(scoreName);
        this.scoreboardMCServer.getConfigurationManager().sendPacketToAllPlayers(new S3CPacketUpdateScore(scoreName));
        this.markSaveDataDirty();
    }

    @Override

    /**
     * Called when one objective's score is removed from an entity.
     */
    public void onObjectiveScoreRemoved(String scoreName, ScoreObjective objective)
    {
        super.onObjectiveScoreRemoved(scoreName, objective);
        this.scoreboardMCServer.getConfigurationManager().sendPacketToAllPlayers(new S3CPacketUpdateScore(scoreName, objective));
        this.markSaveDataDirty();
    }

    @Override
    public void setObjectiveInDisplaySlot(int objectiveSlot, ScoreObjective objective)
    {
        ScoreObjective objectiveInDisplaySlot = this.getObjectiveInDisplaySlot(objectiveSlot);
        super.setObjectiveInDisplaySlot(objectiveSlot, objective);

        if (objectiveInDisplaySlot != objective && objectiveInDisplaySlot != null)
        {
            if (this.getObjectiveDisplaySlotCount(objectiveInDisplaySlot) > 0)
            {
                this.scoreboardMCServer.getConfigurationManager().sendPacketToAllPlayers(new S3DPacketDisplayScoreboard(objectiveSlot, objective));
            }
            else
            {
                this.sendDisplaySlotRemovalPackets(objectiveInDisplaySlot);
            }
        }

        if (objective != null)
        {
            if (this.addedObjectives.contains(objective))
            {
                this.scoreboardMCServer.getConfigurationManager().sendPacketToAllPlayers(new S3DPacketDisplayScoreboard(objectiveSlot, objective));
            }
            else
            {
                this.addObjective(objective);
            }
        }

        this.markSaveDataDirty();
    }

    @Override
    public boolean addPlayerToTeam(String player, String newTeam)
    {
        if (super.addPlayerToTeam(player, newTeam))
        {
            ScorePlayerTeam team = this.getTeam(newTeam);
            this.scoreboardMCServer.getConfigurationManager().sendPacketToAllPlayers(new S3EPacketTeams(team, Arrays.asList(player), 3));
            this.markSaveDataDirty();
            return true;
        }
        else
        {
            return false;
        }
    }

    @Override
    public void removePlayerFromTeam(String username, ScorePlayerTeam playerTeam)
    {
        super.removePlayerFromTeam(username, playerTeam);
        this.scoreboardMCServer.getConfigurationManager().sendPacketToAllPlayers(new S3EPacketTeams(playerTeam, Arrays.asList(username), 4));
        this.markSaveDataDirty();
    }

    @Override
    public void onScoreObjectiveAdded(ScoreObjective scoreObjectiveIn)
    {
        super.onScoreObjectiveAdded(scoreObjectiveIn);
        this.markSaveDataDirty();
    }

    @Override
    public void onObjectiveDisplayNameChanged(ScoreObjective objective)
    {
        super.onObjectiveDisplayNameChanged(objective);

        if (this.addedObjectives.contains(objective))
        {
            this.scoreboardMCServer.getConfigurationManager().sendPacketToAllPlayers(new S3BPacketScoreboardObjective(objective, 2));
        }

        this.markSaveDataDirty();
    }

    @Override
    public void onScoreObjectiveRemoved(ScoreObjective objective)
    {
        super.onScoreObjectiveRemoved(objective);

        if (this.addedObjectives.contains(objective))
        {
            this.sendDisplaySlotRemovalPackets(objective);
        }

        this.markSaveDataDirty();
    }

    @Override
    public void broadcastTeamCreated(ScorePlayerTeam playerTeam)
    {
        super.broadcastTeamCreated(playerTeam);
        this.scoreboardMCServer.getConfigurationManager().sendPacketToAllPlayers(new S3EPacketTeams(playerTeam, 0));
        this.markSaveDataDirty();
    }

    @Override
    public void sendTeamUpdate(ScorePlayerTeam playerTeam)
    {
        super.sendTeamUpdate(playerTeam);
        this.scoreboardMCServer.getConfigurationManager().sendPacketToAllPlayers(new S3EPacketTeams(playerTeam, 2));
        this.markSaveDataDirty();
    }

    @Override
    public void broadcastTeamRemove(ScorePlayerTeam playerTeam)
    {
        super.broadcastTeamRemove(playerTeam);
        this.scoreboardMCServer.getConfigurationManager().sendPacketToAllPlayers(new S3EPacketTeams(playerTeam, 1));
        this.markSaveDataDirty();
    }

    /**
     * Sets the save data object that is marked dirty when the scoreboard changes.
     */
    public void setSaveData(ScoreboardSaveData scoreboardSaveData)
    {
        this.scoreboardSaveData = scoreboardSaveData;
    }

    protected void markSaveDataDirty()
    {
        if (this.scoreboardSaveData != null)
        {
            this.scoreboardSaveData.markDirty();
        }
    }

    public List<Packet> getCreatePackets(ScoreObjective objective)
    {
        List<Packet> list = Lists.newArrayList();
        list.add(new S3BPacketScoreboardObjective(objective, 0));

        for (int index = 0; index < 19; index++)
        {
            if (this.getObjectiveInDisplaySlot(index) == objective)
            {
                list.add(new S3DPacketDisplayScoreboard(index, objective));
            }
        }

        for (Score score : this.getSortedScores(objective))
        {
            list.add(new S3CPacketUpdateScore(score));
        }

        return list;
    }

    public void addObjective(ScoreObjective objective)
    {
        List<Packet> createPackets = this.getCreatePackets(objective);

        for (EntityPlayerMP entityPlayerMP : this.scoreboardMCServer.getConfigurationManager().getPlayerList())
        {
            for (Packet packet : createPackets)
            {
                entityPlayerMP.playerNetServerHandler.sendPacket(packet);
            }
        }

        this.addedObjectives.add(objective);
    }

    public List<Packet> getDestroyPackets(ScoreObjective scoreObjective)
    {
        List<Packet> list = Lists.newArrayList();
        list.add(new S3BPacketScoreboardObjective(scoreObjective, 1));

        for (int index = 0; index < 19; index++)
        {
            if (this.getObjectiveInDisplaySlot(index) == scoreObjective)
            {
                list.add(new S3DPacketDisplayScoreboard(index, scoreObjective));
            }
        }

        return list;
    }

    public void sendDisplaySlotRemovalPackets(ScoreObjective scoreObjective)
    {
        List<Packet> destroyPackets = this.getDestroyPackets(scoreObjective);

        for (EntityPlayerMP entityPlayerMP : this.scoreboardMCServer.getConfigurationManager().getPlayerList())
        {
            for (Packet packet : destroyPackets)
            {
                entityPlayerMP.playerNetServerHandler.sendPacket(packet);
            }
        }

        this.addedObjectives.remove(scoreObjective);
    }

    public int getObjectiveDisplaySlotCount(ScoreObjective scoreObjective)
    {
        int slotCount = 0;

        for (int index = 0; index < 19; index++)
        {
            if (this.getObjectiveInDisplaySlot(index) == scoreObjective)
            {
                slotCount++;
            }
        }

        return slotCount;
    }
}
