package net.minecraft.command.server;

import com.google.common.base.Predicate;
import com.google.common.collect.Iterators;
import com.google.common.collect.Lists;
import java.util.List;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.stats.Achievement;
import net.minecraft.stats.AchievementList;
import net.minecraft.stats.StatBase;
import net.minecraft.stats.StatList;
import net.minecraft.util.BlockPos;

public class CommandAchievement extends CommandBase
{
    @Override
    public String getCommandName()
    {
        return "achievement";
    }

    @Override
    public int getRequiredPermissionLevel()
    {
        return 2;
    }

    @Override
    public String getCommandUsage(ICommandSender sender)
    {
        return "commands.achievement.usage";
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) throws CommandException
    {
        if (args.length < 2)
        {
            throw new WrongUsageException("commands.achievement.usage");
        }

        final StatBase oneShotStat = StatList.getOneShotStat(args[1]);

        if (oneShotStat == null && !args[1].equals("*"))
        {
            throw new CommandException("commands.achievement.unknownAchievement", args[1]);
        }

        final EntityPlayerMP entityPlayerMP = args.length >= 3 ? getPlayer(sender, args[2]) : getCommandSenderAsPlayer(sender);
        boolean isGive = args[0].equalsIgnoreCase("give");
        boolean isTake = args[0].equalsIgnoreCase("take");

        if (isGive || isTake)
        {
            if (oneShotStat == null)
            {
                if (isGive)
                {
                    for (Achievement achievementToGive : AchievementList.achievementList)
                    {
                        entityPlayerMP.triggerAchievement(achievementToGive);
                    }

                    notifyOperators(sender, this, "commands.achievement.give.success.all", entityPlayerMP.getName());
                }
                else if (isTake)
                {
                    for (Achievement achievementToRemove : Lists.reverse(AchievementList.achievementList))
                    {
                        entityPlayerMP.takeStat(achievementToRemove);
                    }

                    notifyOperators(sender, this, "commands.achievement.take.success.all", entityPlayerMP.getName());
                }
            }
            else
            {
                if (oneShotStat instanceof Achievement)
                {
                    Achievement achievement = (Achievement)oneShotStat;

                    if (isGive)
                    {
                        if (entityPlayerMP.getStatFile().hasAchievementUnlocked(achievement))
                        {
                            throw new CommandException("commands.achievement.alreadyHave", entityPlayerMP.getName(), oneShotStat.createChatComponent());
                        }

                        List<Achievement> list = Lists.newArrayList();

                        while (achievement.parentAchievement != null && !entityPlayerMP.getStatFile().hasAchievementUnlocked(achievement.parentAchievement))
                        {
                            list.add(achievement.parentAchievement);
                            achievement = achievement.parentAchievement;
                        }

                        for (Achievement missingParent : Lists.reverse(list))
                        {
                            entityPlayerMP.triggerAchievement(missingParent);
                        }
                    }
                    else if (isTake)
                    {
                        if (!entityPlayerMP.getStatFile().hasAchievementUnlocked(achievement))
                        {
                            throw new CommandException("commands.achievement.dontHave", entityPlayerMP.getName(), oneShotStat.createChatComponent());
                        }

                        List<Achievement> otherUnlocked = Lists.newArrayList(Iterators.filter(AchievementList.achievementList.iterator(), new Predicate<Achievement>()
                        {
                            public boolean apply(Achievement p_apply_1_)
                            {
                                return entityPlayerMP.getStatFile().hasAchievementUnlocked(p_apply_1_) && p_apply_1_ != oneShotStat;
                            }
                        }));
                        List<Achievement> achievementsToTake = Lists.newArrayList(otherUnlocked);

                        for (Achievement unlockedAchievement : otherUnlocked)
                        {
                            Achievement ancestor = unlockedAchievement;
                            boolean dependsOnTaken = false;

                            while (ancestor != null)
                            {
                                if (ancestor == oneShotStat)
                                {
                                    dependsOnTaken = true;
                                }

                                ancestor = ancestor.parentAchievement;
                            }

                            if (!dependsOnTaken)
                            {
                                for (Achievement chainAchievement = unlockedAchievement; chainAchievement != null; chainAchievement = chainAchievement.parentAchievement)
                                {
                                    achievementsToTake.remove(unlockedAchievement);
                                }
                            }
                        }

                        for (Achievement achievementToTake : achievementsToTake)
                        {
                            entityPlayerMP.takeStat(achievementToTake);
                        }
                    }
                }

                if (isGive)
                {
                    entityPlayerMP.triggerAchievement(oneShotStat);
                    notifyOperators(sender, this, "commands.achievement.give.success.one", entityPlayerMP.getName(), oneShotStat.createChatComponent());
                }
                else if (isTake)
                {
                    entityPlayerMP.takeStat(oneShotStat);
                    notifyOperators(sender, this, "commands.achievement.take.success.one", oneShotStat.createChatComponent(), entityPlayerMP.getName());
                }
            }
        }
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args, BlockPos pos)
    {
        if (args.length == 1)
        {
            return getListOfStringsMatchingLastWord(args, "give", "take");
        }

        if (args.length != 2)
        {
            return args.length == 3 ? getListOfStringsMatchingLastWord(args, MinecraftServer.getServer().getAllUsernames()) : null;
        }

        List<String> list = Lists.newArrayList();

        for (StatBase statBase : StatList.allStats)
        {
            list.add(statBase.statId);
        }

        return getListOfStringsMatchingLastWord(args, list);
    }

    @Override
    public boolean isUsernameIndex(String[] args, int index)
    {
        return index == 2;
    }
}
