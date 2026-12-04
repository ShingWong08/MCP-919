package net.minecraft.command;

import java.util.List;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;

public class CommandXP extends CommandBase
{
    @Override
    public String getCommandName()
    {
        return "xp";
    }

    @Override
    public int getRequiredPermissionLevel()
    {
        return 2;
    }

    @Override
    public String getCommandUsage(ICommandSender sender)
    {
        return "commands.xp.usage";
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) throws CommandException
    {
        if (args.length <= 0)
        {
            throw new WrongUsageException("commands.xp.usage");
        }

        String input = args[0];
        boolean isLevels = input.endsWith("l") || input.endsWith("L");

        if (isLevels && input.length() > 1)
        {
            input = input.substring(0, input.length() - 1);
        }

        int msgParams = parseInt(input);
        boolean isNegative = msgParams < 0;

        if (isNegative)
        {
            msgParams *= -1;
        }

        EntityPlayer entityPlayer = args.length > 1 ? getPlayer(sender, args[1]) : getCommandSenderAsPlayer(sender);

        if (isLevels)
        {
            sender.setCommandStat(CommandResultStats.Type.QUERY_RESULT, entityPlayer.experienceLevel);

            if (isNegative)
            {
                entityPlayer.addExperienceLevel(-msgParams);
                notifyOperators(sender, this, "commands.xp.success.negative.levels", msgParams, entityPlayer.getName());
            }
            else
            {
                entityPlayer.addExperienceLevel(msgParams);
                notifyOperators(sender, this, "commands.xp.success.levels", msgParams, entityPlayer.getName());
            }
        }
        else
        {
            sender.setCommandStat(CommandResultStats.Type.QUERY_RESULT, entityPlayer.experienceTotal);

            if (isNegative)
            {
                throw new CommandException("commands.xp.failure.widthdrawXp");
            }

            entityPlayer.addExperience(msgParams);
            notifyOperators(sender, this, "commands.xp.success", msgParams, entityPlayer.getName());
        }
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args, BlockPos pos)
    {
        return args.length == 2 ? getListOfStringsMatchingLastWord(args, this.getAllUsernames()) : null;
    }

    protected String[] getAllUsernames()
    {
        return MinecraftServer.getServer().getAllUsernames();
    }

    @Override
    public boolean isUsernameIndex(String[] args, int index)
    {
        return index == 1;
    }
}
