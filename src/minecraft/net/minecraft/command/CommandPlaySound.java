package net.minecraft.command;

import java.util.List;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.play.server.S29PacketSoundEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;
import net.minecraft.util.Vec3;

public class CommandPlaySound extends CommandBase
{
    @Override
    public String getCommandName()
    {
        return "playsound";
    }

    @Override
    public int getRequiredPermissionLevel()
    {
        return 2;
    }

    @Override
    public String getCommandUsage(ICommandSender sender)
    {
        return "commands.playsound.usage";
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) throws CommandException
    {
        if (args.length < 2)
        {
            throw new WrongUsageException(this.getCommandUsage(sender));
        }

        int argIndex = 0;
        String soundNameIn = args[argIndex++];
        EntityPlayerMP player = getPlayer(sender, args[argIndex++]);
        Vec3 vec3 = sender.getPositionVector();
        double xCoord = vec3.xCoord;

        if (args.length > argIndex)
        {
            xCoord = parseDouble(xCoord, args[argIndex++], true);
        }

        double yCoord = vec3.yCoord;

        if (args.length > argIndex)
        {
            yCoord = parseDouble(yCoord, args[argIndex++], 0, 0, false);
        }

        double zCoord = vec3.zCoord;

        if (args.length > argIndex)
        {
            zCoord = parseDouble(zCoord, args[argIndex++], true);
        }

        double volume = 1.0;

        if (args.length > argIndex)
        {
            volume = parseDouble(args[argIndex++], 0.0, Float.MAX_VALUE);
        }

        double pitch = 1.0;

        if (args.length > argIndex)
        {
            pitch = parseDouble(args[argIndex++], 0.0, 2.0);
        }

        double minimumVolume = 0.0;

        if (args.length > argIndex)
        {
            minimumVolume = parseDouble(args[argIndex], 0.0, 1.0);
        }

        double audibleRange = volume > 1.0 ? volume * 16.0 : 16.0;
        double distance = player.getDistance(xCoord, yCoord, zCoord);

        if (distance > audibleRange)
        {
            if (minimumVolume <= 0.0)
            {
                throw new CommandException("commands.playsound.playerTooFar", player.getName());
            }

            double deltaX = xCoord - player.posX;
            double deltaY = yCoord - player.posY;
            double deltaZ = zCoord - player.posZ;
            double deltaLength = Math.sqrt(deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ);

            if (deltaLength > 0.0)
            {
                xCoord = player.posX + deltaX / deltaLength * 2.0;
                yCoord = player.posY + deltaY / deltaLength * 2.0;
                zCoord = player.posZ + deltaZ / deltaLength * 2.0;
            }

            volume = minimumVolume;
        }

        player.playerNetServerHandler.sendPacket(new S29PacketSoundEffect(soundNameIn, xCoord, yCoord, zCoord, (float)volume, (float)pitch));
        notifyOperators(sender, this, "commands.playsound.success", soundNameIn, player.getName());
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args, BlockPos pos)
    {
        if (args.length == 2)
        {
            return getListOfStringsMatchingLastWord(args, MinecraftServer.getServer().getAllUsernames());
        }
        else
        {
            return args.length > 2 && args.length <= 5 ? getTabCompletionCoordinate(args, 2, pos) : null;
        }
    }

    @Override
    public boolean isUsernameIndex(String[] args, int index)
    {
        return index == 1;
    }
}
