package net.minecraft.command;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.event.ClickEvent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.MathHelper;

public class CommandHelp extends CommandBase
{
    @Override
    public String getCommandName()
    {
        return "help";
    }

    @Override
    public int getRequiredPermissionLevel()
    {
        return 0;
    }

    @Override
    public String getCommandUsage(ICommandSender sender)
    {
        return "commands.help.usage";
    }

    @Override
    public List<String> getCommandAliases()
    {
        return Arrays.asList("?");
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) throws CommandException
    {
        List<ICommand> sortedPossibleCommands = this.getSortedPossibleCommands(sender);
        int commandsPerPage = 7;
        int lastPageIndex = (sortedPossibleCommands.size() - 1) / 7;
        int pageIndex = 0;

        try
        {
            pageIndex = args.length == 0 ? 0 : parseInt(args[0], 1, lastPageIndex + 1) - 1;
        }
        catch (NumberInvalidException numberInvalidException)
        {
            Map<String, ICommand> commands = this.getCommands();
            ICommand command = commands.get(args[0]);

            if (command != null)
            {
                throw new WrongUsageException(command.getCommandUsage(sender));
            }

            if (MathHelper.parseIntWithDefault(args[0], -1) != -1)
            {
                throw numberInvalidException;
            }

            throw new CommandNotFoundException();
        }

        int pageEndIndex = Math.min((pageIndex + 1) * 7, sortedPossibleCommands.size());
        ChatComponentTranslation chatComponentTranslation = new ChatComponentTranslation("commands.help.header", pageIndex + 1, lastPageIndex + 1);
        chatComponentTranslation.getChatStyle().setColor(EnumChatFormatting.DARK_GREEN);
        sender.addChatMessage(chatComponentTranslation);

        for (int index = pageIndex * 7; index < pageEndIndex; index++)
        {
            ICommand listedCommand = sortedPossibleCommands.get(index);
            ChatComponentTranslation usageMessage = new ChatComponentTranslation(listedCommand.getCommandUsage(sender));
            usageMessage.getChatStyle().setChatClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, "/" + listedCommand.getCommandName() + " "));
            sender.addChatMessage(usageMessage);
        }

        if (pageIndex == 0 && sender instanceof EntityPlayer)
        {
            ChatComponentTranslation footerMessage = new ChatComponentTranslation("commands.help.footer");
            footerMessage.getChatStyle().setColor(EnumChatFormatting.GREEN);
            sender.addChatMessage(footerMessage);
        }
    }

    protected List<ICommand> getSortedPossibleCommands(ICommandSender commandSender)
    {
        List<ICommand> possibleCommands = MinecraftServer.getServer().getCommandManager().getPossibleCommands(commandSender);
        Collections.sort(possibleCommands);
        return possibleCommands;
    }

    protected Map<String, ICommand> getCommands()
    {
        return MinecraftServer.getServer().getCommandManager().getCommands();
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args, BlockPos pos)
    {
        if (args.length == 1)
        {
            Set<String> set = this.getCommands().keySet();
            return getListOfStringsMatchingLastWord(args, set.toArray(new String[set.size()]));
        }
        else
        {
            return null;
        }
    }
}
