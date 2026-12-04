package net.minecraft.command.server;

import com.google.common.collect.Lists;
import com.mojang.authlib.GameProfile;
import java.util.List;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;

public class CommandOp extends CommandBase
{
    @Override
    public String getCommandName()
    {
        return "op";
    }

    @Override
    public int getRequiredPermissionLevel()
    {
        return 3;
    }

    @Override
    public String getCommandUsage(ICommandSender sender)
    {
        return "commands.op.usage";
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) throws CommandException
    {
        if (args.length == 1 && args[0].length() > 0)
        {
            MinecraftServer server = MinecraftServer.getServer();
            GameProfile gameProfile = server.getPlayerProfileCache().getGameProfileForUsername(args[0]);

            if (gameProfile == null)
            {
                throw new CommandException("commands.op.failed", args[0]);
            }

            server.getConfigurationManager().addOp(gameProfile);
            notifyOperators(sender, this, "commands.op.success", args[0]);
        }
        else
        {
            throw new WrongUsageException("commands.op.usage");
        }
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args, BlockPos pos)
    {
        if (args.length == 1)
        {
            String original = args[args.length - 1];
            List<String> list = Lists.newArrayList();

            for (GameProfile gameProfile : MinecraftServer.getServer().getGameProfiles())
            {
                if (!MinecraftServer.getServer().getConfigurationManager().canSendCommands(gameProfile) && doesStringStartWith(original, gameProfile.name()))
                {
                    list.add(gameProfile.name());
                }
            }

            return list;
        }
        else
        {
            return null;
        }
    }
}
