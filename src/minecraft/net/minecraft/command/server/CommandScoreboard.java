package net.minecraft.command.server;

import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.CommandResultStats;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.SyntaxErrorException;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.JsonToNBT;
import net.minecraft.nbt.NBTException;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.scoreboard.IScoreObjectiveCriteria;
import net.minecraft.scoreboard.Score;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.scoreboard.ScorePlayerTeam;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.Team;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.EnumChatFormatting;

public class CommandScoreboard extends CommandBase
{
    @Override
    public String getCommandName()
    {
        return "scoreboard";
    }

    @Override
    public int getRequiredPermissionLevel()
    {
        return 2;
    }

    @Override
    public String getCommandUsage(ICommandSender sender)
    {
        return "commands.scoreboard.usage";
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) throws CommandException
    {
        if (!this.handleUserWildcards(sender, args))
        {
            if (args.length < 1)
            {
                throw new WrongUsageException("commands.scoreboard.usage");
            }

            if (args[0].equalsIgnoreCase("objectives"))
            {
                if (args.length == 1)
                {
                    throw new WrongUsageException("commands.scoreboard.objectives.usage");
                }

                if (args[1].equalsIgnoreCase("list"))
                {
                    this.listObjectives(sender);
                }
                else if (args[1].equalsIgnoreCase("add"))
                {
                    if (args.length < 4)
                    {
                        throw new WrongUsageException("commands.scoreboard.objectives.add.usage");
                    }

                    this.addObjective(sender, args, 2);
                }
                else if (args[1].equalsIgnoreCase("remove"))
                {
                    if (args.length != 3)
                    {
                        throw new WrongUsageException("commands.scoreboard.objectives.remove.usage");
                    }

                    this.removeObjective(sender, args[2]);
                }
                else
                {
                    if (!args[1].equalsIgnoreCase("setdisplay"))
                    {
                        throw new WrongUsageException("commands.scoreboard.objectives.usage");
                    }

                    if (args.length != 3 && args.length != 4)
                    {
                        throw new WrongUsageException("commands.scoreboard.objectives.setdisplay.usage");
                    }

                    this.setObjectiveDisplay(sender, args, 2);
                }
            }
            else if (args[0].equalsIgnoreCase("players"))
            {
                if (args.length == 1)
                {
                    throw new WrongUsageException("commands.scoreboard.players.usage");
                }

                if (args[1].equalsIgnoreCase("list"))
                {
                    if (args.length > 3)
                    {
                        throw new WrongUsageException("commands.scoreboard.players.list.usage");
                    }

                    this.listPlayers(sender, args, 2);
                }
                else if (args[1].equalsIgnoreCase("add"))
                {
                    if (args.length < 5)
                    {
                        throw new WrongUsageException("commands.scoreboard.players.add.usage");
                    }

                    this.setPlayer(sender, args, 2);
                }
                else if (args[1].equalsIgnoreCase("remove"))
                {
                    if (args.length < 5)
                    {
                        throw new WrongUsageException("commands.scoreboard.players.remove.usage");
                    }

                    this.setPlayer(sender, args, 2);
                }
                else if (args[1].equalsIgnoreCase("set"))
                {
                    if (args.length < 5)
                    {
                        throw new WrongUsageException("commands.scoreboard.players.set.usage");
                    }

                    this.setPlayer(sender, args, 2);
                }
                else if (args[1].equalsIgnoreCase("reset"))
                {
                    if (args.length != 3 && args.length != 4)
                    {
                        throw new WrongUsageException("commands.scoreboard.players.reset.usage");
                    }

                    this.resetPlayers(sender, args, 2);
                }
                else if (args[1].equalsIgnoreCase("enable"))
                {
                    if (args.length != 4)
                    {
                        throw new WrongUsageException("commands.scoreboard.players.enable.usage");
                    }

                    this.enablePlayerTrigger(sender, args, 2);
                }
                else if (args[1].equalsIgnoreCase("test"))
                {
                    if (args.length != 5 && args.length != 6)
                    {
                        throw new WrongUsageException("commands.scoreboard.players.test.usage");
                    }

                    this.testPlayerScore(sender, args, 2);
                }
                else
                {
                    if (!args[1].equalsIgnoreCase("operation"))
                    {
                        throw new WrongUsageException("commands.scoreboard.players.usage");
                    }

                    if (args.length != 7)
                    {
                        throw new WrongUsageException("commands.scoreboard.players.operation.usage");
                    }

                    this.applyPlayerOperation(sender, args, 2);
                }
            }
            else
            {
                if (!args[0].equalsIgnoreCase("teams"))
                {
                    throw new WrongUsageException("commands.scoreboard.usage");
                }

                if (args.length == 1)
                {
                    throw new WrongUsageException("commands.scoreboard.teams.usage");
                }

                if (args[1].equalsIgnoreCase("list"))
                {
                    if (args.length > 3)
                    {
                        throw new WrongUsageException("commands.scoreboard.teams.list.usage");
                    }

                    this.listTeams(sender, args, 2);
                }
                else if (args[1].equalsIgnoreCase("add"))
                {
                    if (args.length < 3)
                    {
                        throw new WrongUsageException("commands.scoreboard.teams.add.usage");
                    }

                    this.addTeam(sender, args, 2);
                }
                else if (args[1].equalsIgnoreCase("remove"))
                {
                    if (args.length != 3)
                    {
                        throw new WrongUsageException("commands.scoreboard.teams.remove.usage");
                    }

                    this.removeTeam(sender, args, 2);
                }
                else if (args[1].equalsIgnoreCase("empty"))
                {
                    if (args.length != 3)
                    {
                        throw new WrongUsageException("commands.scoreboard.teams.empty.usage");
                    }

                    this.emptyTeam(sender, args, 2);
                }
                else if (args[1].equalsIgnoreCase("join"))
                {
                    if (args.length < 4 && (args.length != 3 || !(sender instanceof EntityPlayer)))
                    {
                        throw new WrongUsageException("commands.scoreboard.teams.join.usage");
                    }

                    this.joinTeam(sender, args, 2);
                }
                else if (args[1].equalsIgnoreCase("leave"))
                {
                    if (args.length < 3 && !(sender instanceof EntityPlayer))
                    {
                        throw new WrongUsageException("commands.scoreboard.teams.leave.usage");
                    }

                    this.leaveTeam(sender, args, 2);
                }
                else
                {
                    if (!args[1].equalsIgnoreCase("option"))
                    {
                        throw new WrongUsageException("commands.scoreboard.teams.usage");
                    }

                    if (args.length != 4 && args.length != 5)
                    {
                        throw new WrongUsageException("commands.scoreboard.teams.option.usage");
                    }

                    this.setTeamOption(sender, args, 2);
                }
            }
        }
    }

    /**
     * Expands a "*" in a username argument by running the command once for every tracked score holder; returns whether
     * it did so.
     */
    private boolean handleUserWildcards(ICommandSender commandSender, String[] strings) throws CommandException
    {
        int wildcardIndex = -1;

        for (int index = 0; index < strings.length; index++)
        {
            if (this.isUsernameIndex(strings, index) && "*".equals(strings[index]))
            {
                if (wildcardIndex >= 0)
                {
                    throw new CommandException("commands.scoreboard.noMultiWildcard");
                }

                wildcardIndex = index;
            }
        }

        if (wildcardIndex < 0)
        {
            return false;
        }

        List<String> trackedNames = Lists.newArrayList(this.getScoreboard().getObjectiveNames());
        String string = strings[wildcardIndex];
        List<String> list = Lists.newArrayList();

        for (String trackedName : trackedNames)
        {
            strings[wildcardIndex] = trackedName;

            try
            {
                this.processCommand(commandSender, strings);
                list.add(trackedName);
            }
            catch (CommandException commandException)
            {
                ChatComponentTranslation chatComponentTranslation = new ChatComponentTranslation(commandException.getMessage(), commandException.getErrorObjects());
                chatComponentTranslation.getChatStyle().setColor(EnumChatFormatting.RED);
                commandSender.addChatMessage(chatComponentTranslation);
            }
        }

        strings[wildcardIndex] = string;
        commandSender.setCommandStat(CommandResultStats.Type.AFFECTED_ENTITIES, list.size());

        if (list.size() == 0)
        {
            throw new WrongUsageException("commands.scoreboard.allMatchesFailed");
        }
        else
        {
            return true;
        }
    }

    protected Scoreboard getScoreboard()
    {
        return MinecraftServer.getServer().worldServerForDimension(0).getScoreboard();
    }

    protected ScoreObjective getObjective(String name, boolean edit) throws CommandException
    {
        Scoreboard scoreboard = this.getScoreboard();
        ScoreObjective objective = scoreboard.getObjective(name);

        if (objective == null)
        {
            throw new CommandException("commands.scoreboard.objectiveNotFound", name);
        }
        else if (edit && objective.getCriteria().isReadOnly())
        {
            throw new CommandException("commands.scoreboard.objectiveReadOnly", name);
        }
        else
        {
            return objective;
        }
    }

    protected ScorePlayerTeam getTeam(String name) throws CommandException
    {
        Scoreboard scoreboard = this.getScoreboard();
        ScorePlayerTeam team = scoreboard.getTeam(name);

        if (team == null)
        {
            throw new CommandException("commands.scoreboard.teamNotFound", name);
        }
        else
        {
            return team;
        }
    }

    protected void addObjective(ICommandSender sender, String[] args, int index) throws CommandException
    {
        String name = args[index++];
        String replacements = args[index++];
        Scoreboard scoreboard = this.getScoreboard();
        IScoreObjectiveCriteria scoreObjectiveCriteria = IScoreObjectiveCriteria.INSTANCES.get(replacements);

        if (scoreObjectiveCriteria == null)
        {
            throw new WrongUsageException("commands.scoreboard.objectives.add.wrongType", replacements);
        }

        if (scoreboard.getObjective(name) != null)
        {
            throw new CommandException("commands.scoreboard.objectives.add.alreadyExists", name);
        }

        if (name.length() > 16)
        {
            throw new SyntaxErrorException("commands.scoreboard.objectives.add.tooLong", name, 16);
        }

        if (name.length() == 0)
        {
            throw new WrongUsageException("commands.scoreboard.objectives.add.usage");
        }

        if (args.length > index)
        {
            String unformattedText = getChatComponentFromNthArg(sender, args, index).getUnformattedText();

            if (unformattedText.length() > 32)
            {
                throw new SyntaxErrorException("commands.scoreboard.objectives.add.displayTooLong", unformattedText, 32);
            }

            if (unformattedText.length() > 0)
            {
                scoreboard.addScoreObjective(name, scoreObjectiveCriteria).setDisplayName(unformattedText);
            }
            else
            {
                scoreboard.addScoreObjective(name, scoreObjectiveCriteria);
            }
        }
        else
        {
            scoreboard.addScoreObjective(name, scoreObjectiveCriteria);
        }

        notifyOperators(sender, this, "commands.scoreboard.objectives.add.success", name);
    }

    protected void addTeam(ICommandSender sender, String[] args, int index) throws CommandException
    {
        String teamName = args[index++];
        Scoreboard scoreboard = this.getScoreboard();

        if (scoreboard.getTeam(teamName) != null)
        {
            throw new CommandException("commands.scoreboard.teams.add.alreadyExists", teamName);
        }

        if (teamName.length() > 16)
        {
            throw new SyntaxErrorException("commands.scoreboard.teams.add.tooLong", teamName, 16);
        }

        if (teamName.length() == 0)
        {
            throw new WrongUsageException("commands.scoreboard.teams.add.usage");
        }

        if (args.length > index)
        {
            String unformattedText = getChatComponentFromNthArg(sender, args, index).getUnformattedText();

            if (unformattedText.length() > 32)
            {
                throw new SyntaxErrorException("commands.scoreboard.teams.add.displayTooLong", unformattedText, 32);
            }

            if (unformattedText.length() > 0)
            {
                scoreboard.createTeam(teamName).setTeamName(unformattedText);
            }
            else
            {
                scoreboard.createTeam(teamName);
            }
        }
        else
        {
            scoreboard.createTeam(teamName);
        }

        notifyOperators(sender, this, "commands.scoreboard.teams.add.success", teamName);
    }

    protected void setTeamOption(ICommandSender sender, String[] args, int index) throws CommandException
    {
        ScorePlayerTeam team = this.getTeam(args[index++]);

        if (team != null)
        {
            String replacements = args[index++].toLowerCase();

            if (!replacements.equalsIgnoreCase("color")
                    && !replacements.equalsIgnoreCase("friendlyfire")
                    && !replacements.equalsIgnoreCase("seeFriendlyInvisibles")
                    && !replacements.equalsIgnoreCase("nametagVisibility")
                    && !replacements.equalsIgnoreCase("deathMessageVisibility"))
            {
                throw new WrongUsageException("commands.scoreboard.teams.option.usage");
            }

            if (args.length == 4)
            {
                if (replacements.equalsIgnoreCase("color"))
                {
                    throw new WrongUsageException("commands.scoreboard.teams.option.noValue", replacements, joinNiceStringFromCollection(EnumChatFormatting.getValidValues(true, false)));
                }
                else if (replacements.equalsIgnoreCase("friendlyfire") || replacements.equalsIgnoreCase("seeFriendlyInvisibles"))
                {
                    throw new WrongUsageException("commands.scoreboard.teams.option.noValue", replacements, joinNiceStringFromCollection(Arrays.asList("true", "false")));
                }
                else if (!replacements.equalsIgnoreCase("nametagVisibility") && !replacements.equalsIgnoreCase("deathMessageVisibility"))
                {
                    throw new WrongUsageException("commands.scoreboard.teams.option.usage");
                }
                else
                {
                    throw new WrongUsageException("commands.scoreboard.teams.option.noValue", replacements, joinNiceString(Team.EnumVisible.getNames()));
                }
            }
            else
            {
                String friendlyName = args[index];

                if (replacements.equalsIgnoreCase("color"))
                {
                    EnumChatFormatting value = EnumChatFormatting.getValueByName(friendlyName);

                    if (value == null || value.isFancyStyling())
                    {
                        throw new WrongUsageException("commands.scoreboard.teams.option.noValue", replacements, joinNiceStringFromCollection(EnumChatFormatting.getValidValues(true, false)));
                    }

                    team.setChatFormat(value);
                    team.setNamePrefix(value.toString());
                    team.setNameSuffix(EnumChatFormatting.RESET.toString());
                }
                else if (replacements.equalsIgnoreCase("friendlyfire"))
                {
                    if (!friendlyName.equalsIgnoreCase("true") && !friendlyName.equalsIgnoreCase("false"))
                    {
                        throw new WrongUsageException("commands.scoreboard.teams.option.noValue", replacements, joinNiceStringFromCollection(Arrays.asList("true", "false")));
                    }

                    team.setAllowFriendlyFire(friendlyName.equalsIgnoreCase("true"));
                }
                else if (replacements.equalsIgnoreCase("seeFriendlyInvisibles"))
                {
                    if (!friendlyName.equalsIgnoreCase("true") && !friendlyName.equalsIgnoreCase("false"))
                    {
                        throw new WrongUsageException("commands.scoreboard.teams.option.noValue", replacements, joinNiceStringFromCollection(Arrays.asList("true", "false")));
                    }

                    team.setSeeFriendlyInvisiblesEnabled(friendlyName.equalsIgnoreCase("true"));
                }
                else if (replacements.equalsIgnoreCase("nametagVisibility"))
                {
                    Team.EnumVisible team$enumvisible = Team.EnumVisible.getByName(friendlyName);

                    if (team$enumvisible == null)
                    {
                        throw new WrongUsageException("commands.scoreboard.teams.option.noValue", replacements, joinNiceString(Team.EnumVisible.getNames()));
                    }

                    team.setNameTagVisibility(team$enumvisible);
                }
                else if (replacements.equalsIgnoreCase("deathMessageVisibility"))
                {
                    Team.EnumVisible team$enumvisible1 = Team.EnumVisible.getByName(friendlyName);

                    if (team$enumvisible1 == null)
                    {
                        throw new WrongUsageException("commands.scoreboard.teams.option.noValue", replacements, joinNiceString(Team.EnumVisible.getNames()));
                    }

                    team.setDeathMessageVisibility(team$enumvisible1);
                }

                notifyOperators(sender, this, "commands.scoreboard.teams.option.success", replacements, team.getRegisteredName(), friendlyName);
            }
        }
    }

    protected void removeTeam(ICommandSender commandSender, String[] strings, int index) throws CommandException
    {
        Scoreboard scoreboard = this.getScoreboard();
        ScorePlayerTeam team = this.getTeam(strings[index]);

        if (team != null)
        {
            scoreboard.removeTeam(team);
            notifyOperators(commandSender, this, "commands.scoreboard.teams.remove.success", team.getRegisteredName());
        }
    }

    protected void listTeams(ICommandSender commandSender, String[] strings, int index) throws CommandException
    {
        Scoreboard scoreboard = this.getScoreboard();

        if (strings.length > index)
        {
            ScorePlayerTeam team = this.getTeam(strings[index]);

            if (team == null)
            {
                return;
            }

            Collection<String> membershipCollection = team.getMembershipCollection();
            commandSender.setCommandStat(CommandResultStats.Type.QUERY_RESULT, membershipCollection.size());

            if (membershipCollection.size() <= 0)
            {
                throw new CommandException("commands.scoreboard.teams.list.player.empty", team.getRegisteredName());
            }

            ChatComponentTranslation chatComponentTranslation = new ChatComponentTranslation(
                "commands.scoreboard.teams.list.player.count", membershipCollection.size(), team.getRegisteredName()
            );
            chatComponentTranslation.getChatStyle().setColor(EnumChatFormatting.DARK_GREEN);
            commandSender.addChatMessage(chatComponentTranslation);
            commandSender.addChatMessage(new ChatComponentText(joinNiceString(membershipCollection.toArray())));
        }
        else
        {
            Collection<ScorePlayerTeam> teams = scoreboard.getTeams();
            commandSender.setCommandStat(CommandResultStats.Type.QUERY_RESULT, teams.size());

            if (teams.size() <= 0)
            {
                throw new CommandException("commands.scoreboard.teams.list.empty");
            }

            ChatComponentTranslation teamCountMessage = new ChatComponentTranslation("commands.scoreboard.teams.list.count", teams.size());
            teamCountMessage.getChatStyle().setColor(EnumChatFormatting.DARK_GREEN);
            commandSender.addChatMessage(teamCountMessage);

            for (ScorePlayerTeam scorePlayerTeam : teams)
            {
                commandSender.addChatMessage(
                    new ChatComponentTranslation(
                        "commands.scoreboard.teams.list.entry",
                        scorePlayerTeam.getRegisteredName(),
                        scorePlayerTeam.getTeamName(),
                        scorePlayerTeam.getMembershipCollection().size()
                    )
                );
            }
        }
    }

    protected void joinTeam(ICommandSender commandSender, String[] strings, int index) throws CommandException
    {
        Scoreboard scoreboard = this.getScoreboard();
        String newTeam = strings[index++];
        Set<String> set = Sets.newHashSet();
        Set<String> failedNames = Sets.newHashSet();

        if (commandSender instanceof EntityPlayer && index == strings.length)
        {
            String name = getCommandSenderAsPlayer(commandSender).getName();

            if (scoreboard.addPlayerToTeam(name, newTeam))
            {
                set.add(name);
            }
            else
            {
                failedNames.add(name);
            }
        }
        else
        {
            while (index < strings.length)
            {
                String string = strings[index++];

                if (string.startsWith("@"))
                {
                    for (Entity entity : getEntityList(commandSender, string))
                    {
                        String entityName = getEntityName(commandSender, entity.getUniqueID().toString());

                        if (scoreboard.addPlayerToTeam(entityName, newTeam))
                        {
                            set.add(entityName);
                        }
                        else
                        {
                            failedNames.add(entityName);
                        }
                    }
                }
                else
                {
                    String targetName = getEntityName(commandSender, string);

                    if (scoreboard.addPlayerToTeam(targetName, newTeam))
                    {
                        set.add(targetName);
                    }
                    else
                    {
                        failedNames.add(targetName);
                    }
                }
            }
        }

        if (!set.isEmpty())
        {
            commandSender.setCommandStat(CommandResultStats.Type.AFFECTED_ENTITIES, set.size());
            notifyOperators(commandSender, this, "commands.scoreboard.teams.join.success", set.size(), newTeam, joinNiceString(set.toArray(new String[set.size()])));
        }

        if (!failedNames.isEmpty())
        {
            throw new CommandException("commands.scoreboard.teams.join.failure", failedNames.size(), newTeam, joinNiceString(failedNames.toArray(new String[failedNames.size()])));
        }
    }

    protected void leaveTeam(ICommandSender commandSender, String[] strings, int index) throws CommandException
    {
        Scoreboard scoreboard = this.getScoreboard();
        Set<String> set = Sets.newHashSet();
        Set<String> failedNames = Sets.newHashSet();

        if (commandSender instanceof EntityPlayer && index == strings.length)
        {
            String name = getCommandSenderAsPlayer(commandSender).getName();

            if (scoreboard.removePlayerFromTeams(name))
            {
                set.add(name);
            }
            else
            {
                failedNames.add(name);
            }
        }
        else
        {
            while (index < strings.length)
            {
                String string = strings[index++];

                if (string.startsWith("@"))
                {
                    for (Entity entity : getEntityList(commandSender, string))
                    {
                        String entityName = getEntityName(commandSender, entity.getUniqueID().toString());

                        if (scoreboard.removePlayerFromTeams(entityName))
                        {
                            set.add(entityName);
                        }
                        else
                        {
                            failedNames.add(entityName);
                        }
                    }
                }
                else
                {
                    String targetName = getEntityName(commandSender, string);

                    if (scoreboard.removePlayerFromTeams(targetName))
                    {
                        set.add(targetName);
                    }
                    else
                    {
                        failedNames.add(targetName);
                    }
                }
            }
        }

        if (!set.isEmpty())
        {
            commandSender.setCommandStat(CommandResultStats.Type.AFFECTED_ENTITIES, set.size());
            notifyOperators(commandSender, this, "commands.scoreboard.teams.leave.success", set.size(), joinNiceString(set.toArray(new String[set.size()])));
        }

        if (!failedNames.isEmpty())
        {
            throw new CommandException("commands.scoreboard.teams.leave.failure", failedNames.size(), joinNiceString(failedNames.toArray(new String[failedNames.size()])));
        }
    }

    protected void emptyTeam(ICommandSender commandSender, String[] strings, int index) throws CommandException
    {
        Scoreboard scoreboard = this.getScoreboard();
        ScorePlayerTeam team = this.getTeam(strings[index]);

        if (team != null)
        {
            Collection<String> collection = Lists.newArrayList(team.getMembershipCollection());
            commandSender.setCommandStat(CommandResultStats.Type.AFFECTED_ENTITIES, collection.size());

            if (collection.isEmpty())
            {
                throw new CommandException("commands.scoreboard.teams.empty.alreadyEmpty", team.getRegisteredName());
            }

            for (String username : collection)
            {
                scoreboard.removePlayerFromTeam(username, team);
            }

            notifyOperators(commandSender, this, "commands.scoreboard.teams.empty.success", collection.size(), team.getRegisteredName());
        }
    }

    protected void removeObjective(ICommandSender commandSender, String name) throws CommandException
    {
        Scoreboard scoreboard = this.getScoreboard();
        ScoreObjective objective = this.getObjective(name, false);
        scoreboard.removeObjective(objective);
        notifyOperators(commandSender, this, "commands.scoreboard.objectives.remove.success", name);
    }

    protected void listObjectives(ICommandSender commandSender) throws CommandException
    {
        Scoreboard scoreboard = this.getScoreboard();
        Collection<ScoreObjective> scoreObjectives = scoreboard.getScoreObjectives();

        if (scoreObjectives.size() <= 0)
        {
            throw new CommandException("commands.scoreboard.objectives.list.empty");
        }

        ChatComponentTranslation chatComponentTranslation = new ChatComponentTranslation("commands.scoreboard.objectives.list.count", scoreObjectives.size());
        chatComponentTranslation.getChatStyle().setColor(EnumChatFormatting.DARK_GREEN);
        commandSender.addChatMessage(chatComponentTranslation);

        for (ScoreObjective scoreObjective : scoreObjectives)
        {
            commandSender.addChatMessage(
                new ChatComponentTranslation(
                    "commands.scoreboard.objectives.list.entry",
                    scoreObjective.getName(),
                    scoreObjective.getDisplayName(),
                    scoreObjective.getCriteria().getName()
                )
            );
        }
    }

    protected void setObjectiveDisplay(ICommandSender commandSender, String[] strings, int index) throws CommandException
    {
        Scoreboard scoreboard = this.getScoreboard();
        String name = strings[index++];
        int objectiveDisplaySlotNumber = Scoreboard.getObjectiveDisplaySlotNumber(name);
        ScoreObjective scoreObjective = null;

        if (strings.length == 4)
        {
            scoreObjective = this.getObjective(strings[index], false);
        }

        if (objectiveDisplaySlotNumber < 0)
        {
            throw new CommandException("commands.scoreboard.objectives.setdisplay.invalidSlot", name);
        }

        scoreboard.setObjectiveInDisplaySlot(objectiveDisplaySlotNumber, scoreObjective);

        if (scoreObjective != null)
        {
            notifyOperators(commandSender, this, "commands.scoreboard.objectives.setdisplay.successSet", Scoreboard.getObjectiveDisplaySlot(objectiveDisplaySlotNumber), scoreObjective.getName());
        }
        else
        {
            notifyOperators(commandSender, this, "commands.scoreboard.objectives.setdisplay.successCleared", Scoreboard.getObjectiveDisplaySlot(objectiveDisplaySlotNumber));
        }
    }

    protected void listPlayers(ICommandSender commandSender, String[] strings, int index) throws CommandException
    {
        Scoreboard scoreboard = this.getScoreboard();

        if (strings.length > index)
        {
            String entityName = getEntityName(commandSender, strings[index]);
            Map<ScoreObjective, Score> objectives = scoreboard.getObjectivesForEntity(entityName);
            commandSender.setCommandStat(CommandResultStats.Type.QUERY_RESULT, objectives.size());

            if (objectives.size() <= 0)
            {
                throw new CommandException("commands.scoreboard.players.list.player.empty", entityName);
            }

            ChatComponentTranslation chatComponentTranslation = new ChatComponentTranslation("commands.scoreboard.players.list.player.count", objectives.size(), entityName);
            chatComponentTranslation.getChatStyle().setColor(EnumChatFormatting.DARK_GREEN);
            commandSender.addChatMessage(chatComponentTranslation);

            for (Score score : objectives.values())
            {
                commandSender.addChatMessage(
                    new ChatComponentTranslation(
                        "commands.scoreboard.players.list.player.entry",
                        score.getScorePoints(),
                        score.getObjective().getDisplayName(),
                        score.getObjective().getName()
                    )
                );
            }
        }
        else
        {
            Collection<String> objectiveNames = scoreboard.getObjectiveNames();
            commandSender.setCommandStat(CommandResultStats.Type.QUERY_RESULT, objectiveNames.size());

            if (objectiveNames.size() <= 0)
            {
                throw new CommandException("commands.scoreboard.players.list.empty");
            }

            ChatComponentTranslation playerCountMessage = new ChatComponentTranslation("commands.scoreboard.players.list.count", objectiveNames.size());
            playerCountMessage.getChatStyle().setColor(EnumChatFormatting.DARK_GREEN);
            commandSender.addChatMessage(playerCountMessage);
            commandSender.addChatMessage(new ChatComponentText(joinNiceString(objectiveNames.toArray())));
        }
    }

    protected void setPlayer(ICommandSender commandSender, String[] strings, int startPos) throws CommandException
    {
        String string = strings[startPos - 1];
        int targetArgIndex = startPos;
        String entityName = getEntityName(commandSender, strings[startPos++]);

        if (entityName.length() > 40)
        {
            throw new SyntaxErrorException("commands.scoreboard.players.name.tooLong", entityName, 40);
        }

        ScoreObjective objective = this.getObjective(strings[startPos++], true);
        int points = string.equalsIgnoreCase("set") ? parseInt(strings[startPos++]) : parseInt(strings[startPos++], 0);

        if (strings.length > startPos)
        {
            Entity entity = getEntity(commandSender, strings[targetArgIndex]);

            try
            {
                NBTTagCompound tag = JsonToNBT.getTagFromJson(buildString(strings, startPos));
                NBTTagCompound nbtTagCompound = new NBTTagCompound();
                entity.writeToNBT(nbtTagCompound);

                if (!NBTUtil.areNBTEquals(tag, nbtTagCompound, true))
                {
                    throw new CommandException("commands.scoreboard.players.set.tagMismatch", entityName);
                }
            }
            catch (NBTException nbtException)
            {
                throw new CommandException("commands.scoreboard.players.set.tagError", nbtException.getMessage());
            }
        }

        Scoreboard scoreboard = this.getScoreboard();
        Score value = scoreboard.getValueFromObjective(entityName, objective);

        if (string.equalsIgnoreCase("set"))
        {
            value.setScorePoints(points);
        }
        else if (string.equalsIgnoreCase("add"))
        {
            value.increseScore(points);
        }
        else
        {
            value.decreaseScore(points);
        }

        notifyOperators(commandSender, this, "commands.scoreboard.players.set.success", objective.getName(), entityName, value.getScorePoints());
    }

    protected void resetPlayers(ICommandSender commandSender, String[] strings, int index) throws CommandException
    {
        Scoreboard scoreboard = this.getScoreboard();
        String entityName = getEntityName(commandSender, strings[index++]);

        if (strings.length > index)
        {
            ScoreObjective objective = this.getObjective(strings[index++], false);
            scoreboard.removeObjectiveFromEntity(entityName, objective);
            notifyOperators(commandSender, this, "commands.scoreboard.players.resetscore.success", objective.getName(), entityName);
        }
        else
        {
            scoreboard.removeObjectiveFromEntity(entityName, null);
            notifyOperators(commandSender, this, "commands.scoreboard.players.reset.success", entityName);
        }
    }

    /**
     * Handles "players enable": unlocks a trigger objective's score for a player so they can use /trigger.
     */
    protected void enablePlayerTrigger(ICommandSender commandSender, String[] strings, int index) throws CommandException
    {
        Scoreboard scoreboard = this.getScoreboard();
        String playerName = getPlayerName(commandSender, strings[index++]);

        if (playerName.length() > 40)
        {
            throw new SyntaxErrorException("commands.scoreboard.players.name.tooLong", playerName, 40);
        }

        ScoreObjective objective = this.getObjective(strings[index], false);

        if (objective.getCriteria() != IScoreObjectiveCriteria.TRIGGER)
        {
            throw new CommandException("commands.scoreboard.players.enable.noTrigger", objective.getName());
        }

        Score value = scoreboard.getValueFromObjective(playerName, objective);
        value.setLocked(false);
        notifyOperators(commandSender, this, "commands.scoreboard.players.enable.success", objective.getName(), playerName);
    }

    /**
     * Handles "players test": checks that an entity's score lies within the given minimum and maximum.
     */
    protected void testPlayerScore(ICommandSender commandSender, String[] strings, int index) throws CommandException
    {
        Scoreboard scoreboard = this.getScoreboard();
        String entityName = getEntityName(commandSender, strings[index++]);

        if (entityName.length() > 40)
        {
            throw new SyntaxErrorException("commands.scoreboard.players.name.tooLong", entityName, 40);
        }

        ScoreObjective objective = this.getObjective(strings[index++], false);

        if (!scoreboard.entityHasObjective(entityName, objective))
        {
            throw new CommandException("commands.scoreboard.players.test.notFound", objective.getName(), entityName);
        }

        int min = strings[index].equals("*") ? Integer.MIN_VALUE : parseInt(strings[index]);
        index++;
        int msgParams = index < strings.length && !strings[index].equals("*") ? parseInt(strings[index], min) : Integer.MAX_VALUE;
        Score value = scoreboard.getValueFromObjective(entityName, objective);

        if (value.getScorePoints() >= min && value.getScorePoints() <= msgParams)
        {
            notifyOperators(commandSender, this, "commands.scoreboard.players.test.success", value.getScorePoints(), min, msgParams);
        }
        else
        {
            throw new CommandException("commands.scoreboard.players.test.failed", value.getScorePoints(), min, msgParams);
        }
    }

    /**
     * Handles "players operation": applies an arithmetic or comparison operator between two entities' scores.
     */
    protected void applyPlayerOperation(ICommandSender commandSender, String[] strings, int index) throws CommandException
    {
        Scoreboard scoreboard = this.getScoreboard();
        String entityName = getEntityName(commandSender, strings[index++]);
        ScoreObjective objective = this.getObjective(strings[index++], true);
        String objects = strings[index++];
        String sourceName = getEntityName(commandSender, strings[index++]);
        ScoreObjective sourceObjective = this.getObjective(strings[index], false);

        if (entityName.length() > 40)
        {
            throw new SyntaxErrorException("commands.scoreboard.players.name.tooLong", entityName, 40);
        }

        if (sourceName.length() > 40)
        {
            throw new SyntaxErrorException("commands.scoreboard.players.name.tooLong", sourceName, 40);
        }

        Score value = scoreboard.getValueFromObjective(entityName, objective);

        if (!scoreboard.entityHasObjective(sourceName, sourceObjective))
        {
            throw new CommandException("commands.scoreboard.players.operation.notFound", sourceObjective.getName(), sourceName);
        }

        Score sourceScore = scoreboard.getValueFromObjective(sourceName, sourceObjective);

        if (objects.equals("+="))
        {
            value.setScorePoints(value.getScorePoints() + sourceScore.getScorePoints());
        }
        else if (objects.equals("-="))
        {
            value.setScorePoints(value.getScorePoints() - sourceScore.getScorePoints());
        }
        else if (objects.equals("*="))
        {
            value.setScorePoints(value.getScorePoints() * sourceScore.getScorePoints());
        }
        else if (objects.equals("/="))
        {
            if (sourceScore.getScorePoints() != 0)
            {
                value.setScorePoints(value.getScorePoints() / sourceScore.getScorePoints());
            }
        }
        else if (objects.equals("%="))
        {
            if (sourceScore.getScorePoints() != 0)
            {
                value.setScorePoints(value.getScorePoints() % sourceScore.getScorePoints());
            }
        }
        else if (objects.equals("="))
        {
            value.setScorePoints(sourceScore.getScorePoints());
        }
        else if (objects.equals("<"))
        {
            value.setScorePoints(Math.min(value.getScorePoints(), sourceScore.getScorePoints()));
        }
        else if (objects.equals(">"))
        {
            value.setScorePoints(Math.max(value.getScorePoints(), sourceScore.getScorePoints()));
        }
        else
        {
            if (!objects.equals("><"))
            {
                throw new CommandException("commands.scoreboard.players.operation.invalidOperation", objects);
            }

            int scorePoints = value.getScorePoints();
            value.setScorePoints(sourceScore.getScorePoints());
            sourceScore.setScorePoints(scorePoints);
        }

        notifyOperators(commandSender, this, "commands.scoreboard.players.operation.success");
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args, BlockPos pos)
    {
        if (args.length == 1)
        {
            return getListOfStringsMatchingLastWord(args, "objectives", "players", "teams");
        }

        if (args[0].equalsIgnoreCase("objectives"))
        {
            if (args.length == 2)
            {
                return getListOfStringsMatchingLastWord(args, "list", "add", "remove", "setdisplay");
            }

            if (args[1].equalsIgnoreCase("add"))
            {
                if (args.length == 4)
                {
                    Set<String> set = IScoreObjectiveCriteria.INSTANCES.keySet();
                    return getListOfStringsMatchingLastWord(args, set);
                }
            }
            else if (args[1].equalsIgnoreCase("remove"))
            {
                if (args.length == 3)
                {
                    return getListOfStringsMatchingLastWord(args, this.getObjectiveNames(false));
                }
            }
            else if (args[1].equalsIgnoreCase("setdisplay"))
            {
                if (args.length == 3)
                {
                    return getListOfStringsMatchingLastWord(args, Scoreboard.getDisplaySlotStrings());
                }

                if (args.length == 4)
                {
                    return getListOfStringsMatchingLastWord(args, this.getObjectiveNames(false));
                }
            }
        }
        else if (args[0].equalsIgnoreCase("players"))
        {
            if (args.length == 2)
            {
                return getListOfStringsMatchingLastWord(args, "set", "add", "remove", "reset", "list", "enable", "test", "operation");
            }

            if (!args[1].equalsIgnoreCase("set")
                    && !args[1].equalsIgnoreCase("add")
                    && !args[1].equalsIgnoreCase("remove")
                    && !args[1].equalsIgnoreCase("reset"))
            {
                if (args[1].equalsIgnoreCase("enable"))
                {
                    if (args.length == 3)
                    {
                        return getListOfStringsMatchingLastWord(args, MinecraftServer.getServer().getAllUsernames());
                    }

                    if (args.length == 4)
                    {
                        return getListOfStringsMatchingLastWord(args, this.getTriggerObjectiveNames());
                    }
                }
                else if (!args[1].equalsIgnoreCase("list") && !args[1].equalsIgnoreCase("test"))
                {
                    if (args[1].equalsIgnoreCase("operation"))
                    {
                        if (args.length == 3)
                        {
                            return getListOfStringsMatchingLastWord(args, this.getScoreboard().getObjectiveNames());
                        }

                        if (args.length == 4)
                        {
                            return getListOfStringsMatchingLastWord(args, this.getObjectiveNames(true));
                        }

                        if (args.length == 5)
                        {
                            return getListOfStringsMatchingLastWord(args, "+=", "-=", "*=", "/=", "%=", "=", "<", ">", "><");
                        }

                        if (args.length == 6)
                        {
                            return getListOfStringsMatchingLastWord(args, MinecraftServer.getServer().getAllUsernames());
                        }

                        if (args.length == 7)
                        {
                            return getListOfStringsMatchingLastWord(args, this.getObjectiveNames(false));
                        }
                    }
                }
                else
                {
                    if (args.length == 3)
                    {
                        return getListOfStringsMatchingLastWord(args, this.getScoreboard().getObjectiveNames());
                    }

                    if (args.length == 4 && args[1].equalsIgnoreCase("test"))
                    {
                        return getListOfStringsMatchingLastWord(args, this.getObjectiveNames(false));
                    }
                }
            }
            else
            {
                if (args.length == 3)
                {
                    return getListOfStringsMatchingLastWord(args, MinecraftServer.getServer().getAllUsernames());
                }

                if (args.length == 4)
                {
                    return getListOfStringsMatchingLastWord(args, this.getObjectiveNames(true));
                }
            }
        }
        else if (args[0].equalsIgnoreCase("teams"))
        {
            if (args.length == 2)
            {
                return getListOfStringsMatchingLastWord(args, "add", "remove", "join", "leave", "empty", "list", "option");
            }

            if (args[1].equalsIgnoreCase("join"))
            {
                if (args.length == 3)
                {
                    return getListOfStringsMatchingLastWord(args, this.getScoreboard().getTeamNames());
                }

                if (args.length >= 4)
                {
                    return getListOfStringsMatchingLastWord(args, MinecraftServer.getServer().getAllUsernames());
                }
            }
            else
            {
                if (args[1].equalsIgnoreCase("leave"))
                {
                    return getListOfStringsMatchingLastWord(args, MinecraftServer.getServer().getAllUsernames());
                }

                if (!args[1].equalsIgnoreCase("empty") && !args[1].equalsIgnoreCase("list") && !args[1].equalsIgnoreCase("remove"))
                {
                    if (args[1].equalsIgnoreCase("option"))
                    {
                        if (args.length == 3)
                        {
                            return getListOfStringsMatchingLastWord(args, this.getScoreboard().getTeamNames());
                        }

                        if (args.length == 4)
                        {
                            return getListOfStringsMatchingLastWord(args, "color", "friendlyfire", "seeFriendlyInvisibles", "nametagVisibility", "deathMessageVisibility");
                        }

                        if (args.length == 5)
                        {
                            if (args[3].equalsIgnoreCase("color"))
                            {
                                return getListOfStringsMatchingLastWord(args, EnumChatFormatting.getValidValues(true, false));
                            }

                            if (args[3].equalsIgnoreCase("nametagVisibility") || args[3].equalsIgnoreCase("deathMessageVisibility"))
                            {
                                return getListOfStringsMatchingLastWord(args, Team.EnumVisible.getNames());
                            }

                            if (args[3].equalsIgnoreCase("friendlyfire") || args[3].equalsIgnoreCase("seeFriendlyInvisibles"))
                            {
                                return getListOfStringsMatchingLastWord(args, "true", "false");
                            }
                        }
                    }
                }
                else if (args.length == 3)
                {
                    return getListOfStringsMatchingLastWord(args, this.getScoreboard().getTeamNames());
                }
            }
        }

        return null;
    }

    protected List<String> getObjectiveNames(boolean writableOnly)
    {
        Collection<ScoreObjective> scoreObjectives = this.getScoreboard().getScoreObjectives();
        List<String> list = Lists.newArrayList();

        for (ScoreObjective scoreObjective : scoreObjectives)
        {
            if (!writableOnly || !scoreObjective.getCriteria().isReadOnly())
            {
                list.add(scoreObjective.getName());
            }
        }

        return list;
    }

    protected List<String> getTriggerObjectiveNames()
    {
        Collection<ScoreObjective> scoreObjectives = this.getScoreboard().getScoreObjectives();
        List<String> list = Lists.newArrayList();

        for (ScoreObjective scoreObjective : scoreObjectives)
        {
            if (scoreObjective.getCriteria() == IScoreObjectiveCriteria.TRIGGER)
            {
                list.add(scoreObjective.getName());
            }
        }

        return list;
    }

    @Override
    public boolean isUsernameIndex(String[] args, int index)
    {
        if (!args[0].equalsIgnoreCase("players"))
        {
            return args[0].equalsIgnoreCase("teams") ? index == 2 : false;
        }
        else
        {
            return args.length > 1 && args[1].equalsIgnoreCase("operation") ? index == 2 || index == 5 : index == 2;
        }
    }
}
