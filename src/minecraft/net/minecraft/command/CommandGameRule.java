package net.minecraft.command;

import java.util.List;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.play.server.S19PacketEntityStatus;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ChatComponentText;
import net.minecraft.world.GameRules;

public class CommandGameRule extends CommandBase
{
    @Override
    public String getCommandName()
    {
        return "gamerule";
    }

    @Override
    public int getRequiredPermissionLevel()
    {
        return 2;
    }

    @Override
    public String getCommandUsage(ICommandSender sender)
    {
        return "commands.gamerule.usage";
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) throws CommandException
    {
        GameRules gameRules = this.getGameRules();
        String name = args.length > 0 ? args[0] : "";
        String objects = args.length > 1 ? buildString(args, 1) : "";

        switch (args.length)
        {
            case 0:
                sender.addChatMessage(new ChatComponentText(joinNiceString(gameRules.getRules())));
                break;

            case 1:
                if (!gameRules.hasRule(name))
                {
                    throw new CommandException("commands.gamerule.norule", name);
                }

                String string = gameRules.getString(name);
                sender.addChatMessage(new ChatComponentText(name).appendText(" = ").appendText(string));
                sender.setCommandStat(CommandResultStats.Type.QUERY_RESULT, gameRules.getInt(name));
                break;

            default:
                if (gameRules.areSameType(name, GameRules.ValueType.BOOLEAN_VALUE) && !"true".equals(objects) && !"false".equals(objects))
                {
                    throw new CommandException("commands.generic.boolean.invalid", objects);
                }

                gameRules.setOrCreateGameRule(name, objects);
                notifyGameRuleChanged(gameRules, name);
                notifyOperators(sender, this, "commands.gamerule.success");
        }
    }

    /**
     * Applies side effects of a changed game rule, sending the reduced debug info status to every player.
     */
    public static void notifyGameRuleChanged(GameRules rules, String name)
    {
        if ("reducedDebugInfo".equals(name))
        {
            byte opCodeIn = (byte)(rules.getBoolean(name) ? 22 : 23);

            for (EntityPlayerMP entityPlayerMP : MinecraftServer.getServer().getConfigurationManager().getPlayerList())
            {
                entityPlayerMP.playerNetServerHandler.sendPacket(new S19PacketEntityStatus(entityPlayerMP, opCodeIn));
            }
        }
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args, BlockPos pos)
    {
        if (args.length == 1)
        {
            return getListOfStringsMatchingLastWord(args, this.getGameRules().getRules());
        }

        if (args.length == 2)
        {
            GameRules gameRules = this.getGameRules();

            if (gameRules.areSameType(args[0], GameRules.ValueType.BOOLEAN_VALUE))
            {
                return getListOfStringsMatchingLastWord(args, "true", "false");
            }
        }

        return null;
    }

    private GameRules getGameRules()
    {
        return MinecraftServer.getServer().worldServerForDimension(0).getGameRules();
    }
}
