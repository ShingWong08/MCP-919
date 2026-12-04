package net.minecraft.command;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.common.collect.Sets;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import net.minecraft.entity.Entity;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.EnumChatFormatting;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class CommandHandler implements ICommandManager
{
    private static final Logger logger = LogManager.getLogger();
    private final Map<String, ICommand> commandMap = Maps.newHashMap();
    private final Set<ICommand> commandSet = Sets.newHashSet();

    @Override
    public int executeCommand(ICommandSender sender, String rawCommand)
    {
        rawCommand = rawCommand.trim();

        if (rawCommand.startsWith("/"))
        {
            rawCommand = rawCommand.substring(1);
        }

        String[] strings = rawCommand.split(" ");
        String string = strings[0];
        strings = dropFirstString(strings);
        ICommand command = this.commandMap.get(string);
        int usernameIndex = this.getUsernameIndex(command, strings);
        int amount = 0;

        if (command == null)
        {
            ChatComponentTranslation chatComponentTranslation = new ChatComponentTranslation("commands.generic.notFound");
            chatComponentTranslation.getChatStyle().setColor(EnumChatFormatting.RED);
            sender.addChatMessage(chatComponentTranslation);
        }
        else if (command.canCommandSenderUseCommand(sender))
        {
            if (usernameIndex > -1)
            {
                List<Entity> list = PlayerSelector.matchEntities(sender, strings[usernameIndex], Entity.class);
                String originalSelector = strings[usernameIndex];
                sender.setCommandStat(CommandResultStats.Type.AFFECTED_ENTITIES, list.size());

                for (Entity entity : list)
                {
                    strings[usernameIndex] = entity.getUniqueID().toString();

                    if (this.tryExecute(sender, strings, command, rawCommand))
                    {
                        amount++;
                    }
                }

                strings[usernameIndex] = originalSelector;
            }
            else
            {
                sender.setCommandStat(CommandResultStats.Type.AFFECTED_ENTITIES, 1);

                if (this.tryExecute(sender, strings, command, rawCommand))
                {
                    amount++;
                }
            }
        }
        else
        {
            ChatComponentTranslation permissionMessage = new ChatComponentTranslation("commands.generic.permission");
            permissionMessage.getChatStyle().setColor(EnumChatFormatting.RED);
            sender.addChatMessage(permissionMessage);
        }

        sender.setCommandStat(CommandResultStats.Type.SUCCESS_COUNT, amount);
        return amount;
    }

    protected boolean tryExecute(ICommandSender sender, String[] args, ICommand command, String input)
    {
        try
        {
            command.processCommand(sender, args);
            return true;
        }
        catch (WrongUsageException wrongUsageException)
        {
            ChatComponentTranslation chatComponentTranslation = new ChatComponentTranslation(
                "commands.generic.usage", new ChatComponentTranslation(wrongUsageException.getMessage(), wrongUsageException.getErrorObjects())
            );
            chatComponentTranslation.getChatStyle().setColor(EnumChatFormatting.RED);
            sender.addChatMessage(chatComponentTranslation);
        }
        catch (CommandException commandException)
        {
            ChatComponentTranslation errorMessage = new ChatComponentTranslation(commandException.getMessage(), commandException.getErrorObjects());
            errorMessage.getChatStyle().setColor(EnumChatFormatting.RED);
            sender.addChatMessage(errorMessage);
        }
        catch (Throwable throwable)
        {
            ChatComponentTranslation exceptionMessage = new ChatComponentTranslation("commands.generic.exception");
            exceptionMessage.getChatStyle().setColor(EnumChatFormatting.RED);
            sender.addChatMessage(exceptionMessage);
            logger.warn("Couldn't process command: '" + input + "'");
        }

        return false;
    }

    public ICommand registerCommand(ICommand command)
    {
        this.commandMap.put(command.getCommandName(), command);
        this.commandSet.add(command);

        for (String string : command.getCommandAliases())
        {
            ICommand existingCommand = this.commandMap.get(string);

            if (existingCommand == null || !existingCommand.getCommandName().equals(string))
            {
                this.commandMap.put(string, command);
            }
        }

        return command;
    }

    private static String[] dropFirstString(String[] input)
    {
        String[] strings = new String[input.length - 1];
        System.arraycopy(input, 1, strings, 0, input.length - 1);
        return strings;
    }

    @Override
    public List<String> getTabCompletionOptions(ICommandSender sender, String input, BlockPos pos)
    {
        String[] strings = input.split(" ", -1);
        String original = strings[0];

        if (strings.length == 1)
        {
            List<String> list = Lists.newArrayList();

            for (Entry<String, ICommand> entry : this.commandMap.entrySet())
            {
                if (CommandBase.doesStringStartWith(original, entry.getKey()) && entry.getValue().canCommandSenderUseCommand(sender))
                {
                    list.add(entry.getKey());
                }
            }

            return list;
        }
        else
        {
            if (strings.length > 1)
            {
                ICommand command = this.commandMap.get(original);

                if (command != null && command.canCommandSenderUseCommand(sender))
                {
                    return command.addTabCompletionOptions(sender, dropFirstString(strings), pos);
                }
            }

            return null;
        }
    }

    @Override
    public List<ICommand> getPossibleCommands(ICommandSender sender)
    {
        List<ICommand> list = Lists.newArrayList();

        for (ICommand command : this.commandSet)
        {
            if (command.canCommandSenderUseCommand(sender))
            {
                list.add(command);
            }
        }

        return list;
    }

    @Override
    public Map<String, ICommand> getCommands()
    {
        return this.commandMap;
    }

    private int getUsernameIndex(ICommand command, String[] args)
    {
        if (command == null)
        {
            return -1;
        }

        for (int index = 0; index < args.length; index++)
        {
            if (command.isUsernameIndex(args, index) && PlayerSelector.matchesMultiplePlayers(args[index]))
            {
                return index;
            }
        }

        return -1;
    }
}
