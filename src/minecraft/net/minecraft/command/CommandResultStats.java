package net.minecraft.command;

import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.scoreboard.Score;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.util.BlockPos;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

public class CommandResultStats
{
    private static final int NUM_RESULT_TYPES = CommandResultStats.Type.values().length;
    private static final String[] STRING_RESULT_TYPES = new String[NUM_RESULT_TYPES];
    private String[] entitiesID = STRING_RESULT_TYPES;
    private String[] objectives = STRING_RESULT_TYPES;

    public void setCommandStatScore(final ICommandSender sender, CommandResultStats.Type resultTypeIn, int scorePoint)
    {
        String string = this.entitiesID[resultTypeIn.getTypeID()];

        if (string != null)
        {
            ICommandSender commandSender = new ICommandSender()
            {
                @Override
                public String getName()
                {
                    return sender.getName();
                }
                @Override
                public IChatComponent getDisplayName()
                {
                    return sender.getDisplayName();
                }
                @Override
                public void addChatMessage(IChatComponent component)
                {
                    sender.addChatMessage(component);
                }
                @Override
                public boolean canCommandSenderUseCommand(int permLevel, String commandName)
                {
                    return true;
                }
                @Override
                public BlockPos getPosition()
                {
                    return sender.getPosition();
                }
                @Override
                public Vec3 getPositionVector()
                {
                    return sender.getPositionVector();
                }
                @Override
                public World getEntityWorld()
                {
                    return sender.getEntityWorld();
                }
                @Override
                public Entity getCommandSenderEntity()
                {
                    return sender.getCommandSenderEntity();
                }
                @Override
                public boolean sendCommandFeedback()
                {
                    return sender.sendCommandFeedback();
                }
                @Override
                public void setCommandStat(CommandResultStats.Type type, int amount)
                {
                    sender.setCommandStat(type, amount);
                }
            };
            String name;

            try
            {
                name = CommandBase.getEntityName(commandSender, string);
            }
            catch (EntityNotFoundException entityNotFoundException)
            {
                return;
            }

            String objectiveName = this.objectives[resultTypeIn.getTypeID()];

            if (objectiveName != null)
            {
                Scoreboard scoreboard = sender.getEntityWorld().getScoreboard();
                ScoreObjective objective = scoreboard.getObjective(objectiveName);

                if (objective != null)
                {
                    if (scoreboard.entityHasObjective(name, objective))
                    {
                        Score value = scoreboard.getValueFromObjective(name, objective);
                        value.setScorePoints(scorePoint);
                    }
                }
            }
        }
    }

    public void readStatsFromNBT(NBTTagCompound tagcompound)
    {
        if (tagcompound.hasKey("CommandStats", 10))
        {
            NBTTagCompound compoundTag = tagcompound.getCompoundTag("CommandStats");

            for (CommandResultStats.Type commandresultstats$type : CommandResultStats.Type.values())
            {
                String key = commandresultstats$type.getTypeName() + "Name";
                String objectiveKey = commandresultstats$type.getTypeName() + "Objective";

                if (compoundTag.hasKey(key, 8) && compoundTag.hasKey(objectiveKey, 8))
                {
                    String string = compoundTag.getString(key);
                    String objectiveName = compoundTag.getString(objectiveKey);
                    setScoreBoardStat(this, commandresultstats$type, string, objectiveName);
                }
            }
        }
    }

    public void writeStatsToNBT(NBTTagCompound tagcompound)
    {
        NBTTagCompound nbtTagCompound = new NBTTagCompound();

        for (CommandResultStats.Type commandresultstats$type : CommandResultStats.Type.values())
        {
            String value = this.entitiesID[commandresultstats$type.getTypeID()];
            String objectiveName = this.objectives[commandresultstats$type.getTypeID()];

            if (value != null && objectiveName != null)
            {
                nbtTagCompound.setString(commandresultstats$type.getTypeName() + "Name", value);
                nbtTagCompound.setString(commandresultstats$type.getTypeName() + "Objective", objectiveName);
            }
        }

        if (!nbtTagCompound.hasNoTags())
        {
            tagcompound.setTag("CommandStats", nbtTagCompound);
        }
    }

    public static void setScoreBoardStat(CommandResultStats stats, CommandResultStats.Type resultType, String entityID, String objectiveName)
    {
        if (entityID != null && entityID.length() != 0 && objectiveName != null && objectiveName.length() != 0)
        {
            if (stats.entitiesID == STRING_RESULT_TYPES || stats.objectives == STRING_RESULT_TYPES)
            {
                stats.entitiesID = new String[NUM_RESULT_TYPES];
                stats.objectives = new String[NUM_RESULT_TYPES];
            }

            stats.entitiesID[resultType.getTypeID()] = entityID;
            stats.objectives[resultType.getTypeID()] = objectiveName;
        }
        else
        {
            removeScoreBoardStat(stats, resultType);
        }
    }

    private static void removeScoreBoardStat(CommandResultStats resultStatsIn, CommandResultStats.Type resultTypeIn)
    {
        if (resultStatsIn.entitiesID != STRING_RESULT_TYPES && resultStatsIn.objectives != STRING_RESULT_TYPES)
        {
            resultStatsIn.entitiesID[resultTypeIn.getTypeID()] = null;
            resultStatsIn.objectives[resultTypeIn.getTypeID()] = null;
            boolean allCleared = true;

            for (CommandResultStats.Type commandresultstats$type : CommandResultStats.Type.values())
            {
                if (resultStatsIn.entitiesID[commandresultstats$type.getTypeID()] != null
                        && resultStatsIn.objectives[commandresultstats$type.getTypeID()] != null)
                {
                    allCleared = false;
                    break;
                }
            }

            if (allCleared)
            {
                resultStatsIn.entitiesID = STRING_RESULT_TYPES;
                resultStatsIn.objectives = STRING_RESULT_TYPES;
            }
        }
    }

    public void addAllStats(CommandResultStats resultStatsIn)
    {
        for (CommandResultStats.Type commandresultstats$type : CommandResultStats.Type.values())
        {
            setScoreBoardStat(
                this,
                commandresultstats$type,
                resultStatsIn.entitiesID[commandresultstats$type.getTypeID()],
                resultStatsIn.objectives[commandresultstats$type.getTypeID()]
            );
        }
    }

    public enum Type
    {
        SUCCESS_COUNT(0, "SuccessCount"),
        AFFECTED_BLOCKS(1, "AffectedBlocks"),
        AFFECTED_ENTITIES(2, "AffectedEntities"),
        AFFECTED_ITEMS(3, "AffectedItems"),
        QUERY_RESULT(4, "QueryResult");

        final int typeID;
        final String typeName;

        Type(int id, String name)
        {
            this.typeID = id;
            this.typeName = name;
        }

        public int getTypeID()
        {
            return this.typeID;
        }

        public String getTypeName()
        {
            return this.typeName;
        }

        public static String[] getTypeNames()
        {
            String[] strings = new String[values().length];
            int nameIndex = 0;

            for (CommandResultStats.Type commandresultstats$type : values())
            {
                strings[nameIndex++] = commandresultstats$type.getTypeName();
            }

            return strings;
        }

        public static CommandResultStats.Type getTypeByName(String name)
        {
            for (CommandResultStats.Type commandresultstats$type : values())
            {
                if (commandresultstats$type.getTypeName().equals(name))
                {
                    return commandresultstats$type;
                }
            }

            return null;
        }
    }
}
