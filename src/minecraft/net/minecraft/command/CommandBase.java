package net.minecraft.command;

import com.google.common.base.Functions;
import com.google.common.collect.Iterables;
import com.google.common.collect.Lists;
import com.google.common.primitives.Doubles;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.ResourceLocation;

public abstract class CommandBase implements ICommand
{
    private static IAdminCommand theAdmin;

    public int getRequiredPermissionLevel()
    {
        return 4;
    }

    @Override
    public List<String> getCommandAliases()
    {
        return Collections.emptyList();
    }

    @Override
    public boolean canCommandSenderUseCommand(ICommandSender sender)
    {
        return sender.canCommandSenderUseCommand(this.getRequiredPermissionLevel(), this.getCommandName());
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args, BlockPos pos)
    {
        return null;
    }

    public static int parseInt(String input) throws NumberInvalidException
    {
        try
        {
            return Integer.parseInt(input);
        }
        catch (NumberFormatException numberFormatException)
        {
            throw new NumberInvalidException("commands.generic.num.invalid", input);
        }
    }

    public static int parseInt(String input, int min) throws NumberInvalidException
    {
        return parseInt(input, min, Integer.MAX_VALUE);
    }

    public static int parseInt(String input, int min, int max) throws NumberInvalidException
    {
        int replacements = parseInt(input);

        if (replacements < min)
        {
            throw new NumberInvalidException("commands.generic.num.tooSmall", replacements, min);
        }
        else if (replacements > max)
        {
            throw new NumberInvalidException("commands.generic.num.tooBig", replacements, max);
        }
        else
        {
            return replacements;
        }
    }

    public static long parseLong(String input) throws NumberInvalidException
    {
        try
        {
            return Long.parseLong(input);
        }
        catch (NumberFormatException numberFormatException)
        {
            throw new NumberInvalidException("commands.generic.num.invalid", input);
        }
    }

    public static long parseLong(String input, long min, long max) throws NumberInvalidException
    {
        long replacements = parseLong(input);

        if (replacements < min)
        {
            throw new NumberInvalidException("commands.generic.num.tooSmall", replacements, min);
        }
        else if (replacements > max)
        {
            throw new NumberInvalidException("commands.generic.num.tooBig", replacements, max);
        }
        else
        {
            return replacements;
        }
    }

    public static BlockPos parseBlockPos(ICommandSender sender, String[] args, int startIndex, boolean centerBlock) throws NumberInvalidException
    {
        BlockPos position = sender.getPosition();
        return new BlockPos(
                   parseDouble(position.getX(), args[startIndex], -30000000, 30000000, centerBlock),
                   parseDouble(position.getY(), args[startIndex + 1], 0, 256, false),
                   parseDouble(position.getZ(), args[startIndex + 2], -30000000, 30000000, centerBlock)
               );
    }

    public static double parseDouble(String input) throws NumberInvalidException
    {
        try
        {
            double parsedValue = Double.parseDouble(input);

            if (!Doubles.isFinite(parsedValue))
            {
                throw new NumberInvalidException("commands.generic.num.invalid", input);
            }
            else
            {
                return parsedValue;
            }
        }
        catch (NumberFormatException numberFormatException)
        {
            throw new NumberInvalidException("commands.generic.num.invalid", input);
        }
    }

    public static double parseDouble(String input, double min) throws NumberInvalidException
    {
        return parseDouble(input, min, Double.MAX_VALUE);
    }

    public static double parseDouble(String input, double min, double max) throws NumberInvalidException
    {
        double replacements = parseDouble(input);

        if (replacements < min)
        {
            throw new NumberInvalidException("commands.generic.double.tooSmall", replacements, min);
        }
        else if (replacements > max)
        {
            throw new NumberInvalidException("commands.generic.double.tooBig", replacements, max);
        }
        else
        {
            return replacements;
        }
    }

    public static boolean parseBoolean(String input) throws CommandException
    {
        if (input.equals("true") || input.equals("1"))
        {
            return true;
        }
        else if (!input.equals("false") && !input.equals("0"))
        {
            throw new CommandException("commands.generic.boolean.invalid", input);
        }
        else
        {
            return false;
        }
    }

    public static EntityPlayerMP getCommandSenderAsPlayer(ICommandSender sender) throws PlayerNotFoundException
    {
        if (sender instanceof EntityPlayerMP)
        {
            return (EntityPlayerMP)sender;
        }
        else
        {
            throw new PlayerNotFoundException("You must specify which player you wish to perform this action on.");
        }
    }

    public static EntityPlayerMP getPlayer(ICommandSender sender, String username) throws PlayerNotFoundException
    {
        EntityPlayerMP entityPlayerMP = PlayerSelector.matchOnePlayer(sender, username);

        if (entityPlayerMP == null)
        {
            try
            {
                entityPlayerMP = MinecraftServer.getServer().getConfigurationManager().getPlayerByUUID(UUID.fromString(username));
            }
            catch (IllegalArgumentException illegalArgumentException)
            {
            }
        }

        if (entityPlayerMP == null)
        {
            entityPlayerMP = MinecraftServer.getServer().getConfigurationManager().getPlayerByUsername(username);
        }

        if (entityPlayerMP == null)
        {
            throw new PlayerNotFoundException();
        }
        else
        {
            return entityPlayerMP;
        }
    }

    public static Entity getEntity(ICommandSender commandSender, String string) throws EntityNotFoundException
    {
        return getEntity(commandSender, string, Entity.class);
    }

    public static <T extends Entity> T getEntity(ICommandSender commandSender, String token, Class<? extends T> targetClass) throws EntityNotFoundException
    {
        Entity entity = PlayerSelector.matchOneEntity(commandSender, token, targetClass);
        MinecraftServer server = MinecraftServer.getServer();

        if (entity == null)
        {
            entity = server.getConfigurationManager().getPlayerByUsername(token);
        }

        if (entity == null)
        {
            try
            {
                UUID uuid = UUID.fromString(token);
                entity = server.getEntityFromUuid(uuid);

                if (entity == null)
                {
                    entity = server.getConfigurationManager().getPlayerByUUID(uuid);
                }
            }
            catch (IllegalArgumentException illegalArgumentException)
            {
                throw new EntityNotFoundException("commands.generic.entity.invalidUuid");
            }
        }

        if (entity != null && targetClass.isAssignableFrom(entity.getClass()))
        {
            return (T)entity;
        }
        else
        {
            throw new EntityNotFoundException();
        }
    }

    public static List<Entity> getEntityList(ICommandSender commandSender, String selectorStr) throws EntityNotFoundException
    {
        return PlayerSelector.hasArguments(selectorStr)
               ? PlayerSelector.matchEntities(commandSender, selectorStr, Entity.class)
               : Lists.newArrayList(getEntity(commandSender, selectorStr));
    }

    public static String getPlayerName(ICommandSender sender, String query) throws PlayerNotFoundException
    {
        try
        {
            return getPlayer(sender, query).getName();
        }
        catch (PlayerNotFoundException playerNotFoundException)
        {
            if (PlayerSelector.hasArguments(query))
            {
                throw playerNotFoundException;
            }
            else
            {
                return query;
            }
        }
    }

    public static String getEntityName(ICommandSender commandSender, String username) throws EntityNotFoundException
    {
        try
        {
            return getPlayer(commandSender, username).getName();
        }
        catch (PlayerNotFoundException playerNotFoundException)
        {
            try
            {
                return getEntity(commandSender, username).getUniqueID().toString();
            }
            catch (EntityNotFoundException entityNotFoundException)
            {
                if (PlayerSelector.hasArguments(username))
                {
                    throw entityNotFoundException;
                }
                else
                {
                    return username;
                }
            }
        }
    }

    public static IChatComponent getChatComponentFromNthArg(ICommandSender sender, String[] args, int index) throws CommandException, PlayerNotFoundException
    {
        return getChatComponentFromNthArg(sender, args, index, false);
    }

    public static IChatComponent getChatComponentFromNthArg(ICommandSender sender, String[] args, int index, boolean resolveSelectors) throws PlayerNotFoundException
    {
        IChatComponent chatComponent = new ChatComponentText("");

        for (int argIndex = index; argIndex < args.length; argIndex++)
        {
            if (argIndex > index)
            {
                chatComponent.appendText(" ");
            }

            IChatComponent argComponent = new ChatComponentText(args[argIndex]);

            if (resolveSelectors)
            {
                IChatComponent selectorComponent = PlayerSelector.matchEntitiesToChatComponent(sender, args[argIndex]);

                if (selectorComponent == null)
                {
                    if (PlayerSelector.hasArguments(args[argIndex]))
                    {
                        throw new PlayerNotFoundException();
                    }
                }
                else
                {
                    argComponent = selectorComponent;
                }
            }

            chatComponent.appendSibling(argComponent);
        }

        return chatComponent;
    }

    public static String buildString(String[] args, int startPos)
    {
        StringBuilder stringBuilder = new StringBuilder();

        for (int index = startPos; index < args.length; index++)
        {
            if (index > startPos)
            {
                stringBuilder.append(" ");
            }

            String string = args[index];
            stringBuilder.append(string);
        }

        return stringBuilder.toString();
    }

    public static CommandBase.CoordinateArg parseCoordinate(double base, String selectorArg, boolean centerBlock) throws NumberInvalidException
    {
        return parseCoordinate(base, selectorArg, -30000000, 30000000, centerBlock);
    }

    public static CommandBase.CoordinateArg parseCoordinate(double base, String selectorArg, int min, int max, boolean centerBlock) throws NumberInvalidException
    {
        boolean relative = selectorArg.startsWith("~");

        if (relative && Double.isNaN(base))
        {
            throw new NumberInvalidException("commands.generic.num.invalid", base);
        }

        double replacements = 0.0;

        if (!relative || selectorArg.length() > 1)
        {
            boolean hasDecimal = selectorArg.contains(".");

            if (relative)
            {
                selectorArg = selectorArg.substring(1);
            }

            replacements += parseDouble(selectorArg);

            if (!hasDecimal && !relative && centerBlock)
            {
                replacements += 0.5;
            }
        }

        if (min != 0 || max != 0)
        {
            if (replacements < min)
            {
                throw new NumberInvalidException("commands.generic.double.tooSmall", replacements, min);
            }

            if (replacements > max)
            {
                throw new NumberInvalidException("commands.generic.double.tooBig", replacements, max);
            }
        }

        return new CommandBase.CoordinateArg(replacements + (relative ? base : 0.0), replacements, relative);
    }

    public static double parseDouble(double base, String input, boolean centerBlock) throws NumberInvalidException
    {
        return parseDouble(base, input, -30000000, 30000000, centerBlock);
    }

    public static double parseDouble(double base, String input, int min, int max, boolean centerBlock) throws NumberInvalidException
    {
        boolean isRelative = input.startsWith("~");

        if (isRelative && Double.isNaN(base))
        {
            throw new NumberInvalidException("commands.generic.num.invalid", base);
        }

        double replacements = isRelative ? base : 0.0;

        if (!isRelative || input.length() > 1)
        {
            boolean hasDecimal = input.contains(".");

            if (isRelative)
            {
                input = input.substring(1);
            }

            replacements += parseDouble(input);

            if (!hasDecimal && !isRelative && centerBlock)
            {
                replacements += 0.5;
            }
        }

        if (min != 0 || max != 0)
        {
            if (replacements < min)
            {
                throw new NumberInvalidException("commands.generic.double.tooSmall", replacements, min);
            }

            if (replacements > max)
            {
                throw new NumberInvalidException("commands.generic.double.tooBig", replacements, max);
            }
        }

        return replacements;
    }

    public static Item getItemByText(ICommandSender sender, String id) throws NumberInvalidException
    {
        ResourceLocation resourceLocation = new ResourceLocation(id);
        Item object = Item.itemRegistry.getObject(resourceLocation);

        if (object == null)
        {
            throw new NumberInvalidException("commands.give.item.notFound", resourceLocation);
        }
        else
        {
            return object;
        }
    }

    public static Block getBlockByText(ICommandSender sender, String id) throws NumberInvalidException
    {
        ResourceLocation resourceLocation = new ResourceLocation(id);

        if (!Block.blockRegistry.containsKey(resourceLocation))
        {
            throw new NumberInvalidException("commands.give.block.notFound", resourceLocation);
        }
        else
        {
            Block object = Block.blockRegistry.getObject(resourceLocation);

            if (object == null)
            {
                throw new NumberInvalidException("commands.give.block.notFound", resourceLocation);
            }
            else
            {
                return object;
            }
        }
    }

    public static String joinNiceString(Object[] elements)
    {
        StringBuilder stringBuilder = new StringBuilder();

        for (int index = 0; index < elements.length; index++)
        {
            String string = elements[index].toString();

            if (index > 0)
            {
                if (index == elements.length - 1)
                {
                    stringBuilder.append(" and ");
                }
                else
                {
                    stringBuilder.append(", ");
                }
            }

            stringBuilder.append(string);
        }

        return stringBuilder.toString();
    }

    public static IChatComponent join(List<IChatComponent> components)
    {
        IChatComponent chatComponent = new ChatComponentText("");

        for (int index = 0; index < components.size(); index++)
        {
            if (index > 0)
            {
                if (index == components.size() - 1)
                {
                    chatComponent.appendText(" and ");
                }
                else if (index > 0)
                {
                    chatComponent.appendText(", ");
                }
            }

            chatComponent.appendSibling(components.get(index));
        }

        return chatComponent;
    }

    public static String joinNiceStringFromCollection(Collection<String> strings)
    {
        return joinNiceString(strings.toArray(new String[strings.size()]));
    }

    public static List<String> getTabCompletionCoordinate(String[] inputArgs, int index, BlockPos pos)
    {
        if (pos == null)
        {
            return null;
        }

        int lastArgIndex = inputArgs.length - 1;
        String string;

        if (lastArgIndex == index)
        {
            string = Integer.toString(pos.getX());
        }
        else if (lastArgIndex == index + 1)
        {
            string = Integer.toString(pos.getY());
        }
        else
        {
            if (lastArgIndex != index + 2)
            {
                return null;
            }

            string = Integer.toString(pos.getZ());
        }

        return Lists.newArrayList(string);
    }

    public static List<String> getTabCompletionCoordinateXZ(String[] inputArgs, int index, BlockPos lookedPos)
    {
        if (lookedPos == null)
        {
            return null;
        }

        int lastArgIndex = inputArgs.length - 1;
        String string;

        if (lastArgIndex == index)
        {
            string = Integer.toString(lookedPos.getX());
        }
        else
        {
            if (lastArgIndex != index + 1)
            {
                return null;
            }

            string = Integer.toString(lookedPos.getZ());
        }

        return Lists.newArrayList(string);
    }

    public static boolean doesStringStartWith(String original, String region)
    {
        return region.regionMatches(true, 0, original, 0, original.length());
    }

    public static List<String> getListOfStringsMatchingLastWord(String[] args, String... possibilities)
    {
        return getListOfStringsMatchingLastWord(args, Arrays.asList(possibilities));
    }

    public static List<String> getListOfStringsMatchingLastWord(String[] inputArgs, Collection<?> possibleCompletions)
    {
        String original = inputArgs[inputArgs.length - 1];
        List<String> list = Lists.newArrayList();

        if (!possibleCompletions.isEmpty())
        {
            for (String region : Iterables.transform((Iterable<Object>)possibleCompletions, Functions.toStringFunction()))
            {
                if (doesStringStartWith(original, region))
                {
                    list.add(region);
                }
            }

            if (list.isEmpty())
            {
                for (Object object : possibleCompletions)
                {
                    if (object instanceof ResourceLocation && doesStringStartWith(original, ((ResourceLocation)object).getResourcePath()))
                    {
                        list.add(String.valueOf(object));
                    }
                }
            }
        }

        return list;
    }

    @Override
    public boolean isUsernameIndex(String[] args, int index)
    {
        return false;
    }

    public static void notifyOperators(ICommandSender sender, ICommand command, String msgFormat, Object... msgParams)
    {
        notifyOperators(sender, command, 0, msgFormat, msgParams);
    }

    public static void notifyOperators(ICommandSender sender, ICommand command, int flags, String msgFormat, Object... msgParams)
    {
        if (theAdmin != null)
        {
            theAdmin.notifyOperators(sender, command, flags, msgFormat, msgParams);
        }
    }

    public static void setAdminCommander(IAdminCommand command)
    {
        theAdmin = command;
    }

    public int compareTo(ICommand p_compareTo_1_)
    {
        return this.getCommandName().compareTo(p_compareTo_1_.getCommandName());
    }

    public static class CoordinateArg
    {
        private final double result;
        private final double amount;
        private final boolean isRelative;

        protected CoordinateArg(double resultIn, double amountIn, boolean relative)
        {
            this.result = resultIn;
            this.amount = amountIn;
            this.isRelative = relative;
        }

        public double getResult()
        {
            return this.result;
        }

        public double getAmount()
        {
            return this.amount;
        }

        public boolean isRelative()
        {
            return this.isRelative;
        }
    }
}
