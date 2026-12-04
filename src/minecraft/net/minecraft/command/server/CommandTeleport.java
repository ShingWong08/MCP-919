package net.minecraft.command.server;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.play.server.S08PacketPlayerPosLook;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;

public class CommandTeleport extends CommandBase
{
    @Override
    public String getCommandName()
    {
        return "tp";
    }

    @Override
    public int getRequiredPermissionLevel()
    {
        return 2;
    }

    @Override
    public String getCommandUsage(ICommandSender sender)
    {
        return "commands.tp.usage";
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) throws CommandException
    {
        if (args.length < 1)
        {
            throw new WrongUsageException("commands.tp.usage");
        }

        int firstCoordIndex = 0;
        Entity entity;

        if (args.length != 2 && args.length != 4 && args.length != 6)
        {
            entity = getCommandSenderAsPlayer(sender);
        }
        else
        {
            entity = getEntity(sender, args[0]);
            firstCoordIndex = 1;
        }

        if (args.length == 1 || args.length == 2)
        {
            Entity destinationEntity = getEntity(sender, args[args.length - 1]);

            if (destinationEntity.worldObj != entity.worldObj)
            {
                throw new CommandException("commands.tp.notSameDimension");
            }

            entity.mountEntity(null);

            if (entity instanceof EntityPlayerMP)
            {
                ((EntityPlayerMP)entity)
                .playerNetServerHandler
                .setPlayerLocation(destinationEntity.posX, destinationEntity.posY, destinationEntity.posZ, destinationEntity.rotationYaw, destinationEntity.rotationPitch);
            }
            else
            {
                entity.setLocationAndAngles(destinationEntity.posX, destinationEntity.posY, destinationEntity.posZ, destinationEntity.rotationYaw, destinationEntity.rotationPitch);
            }

            notifyOperators(sender, this, "commands.tp.success", entity.getName(), destinationEntity.getName());
        }
        else
        {
            if (args.length < firstCoordIndex + 3)
            {
                throw new WrongUsageException("commands.tp.usage");
            }

            if (entity.worldObj != null)
            {
                int argIndex = firstCoordIndex;
                CommandBase.CoordinateArg commandbase$coordinatearg = parseCoordinate(entity.posX, args[argIndex++], true);
                CommandBase.CoordinateArg commandbase$coordinatearg1 = parseCoordinate(entity.posY, args[argIndex++], 0, 0, false);
                CommandBase.CoordinateArg commandbase$coordinatearg2 = parseCoordinate(entity.posZ, args[argIndex++], true);
                CommandBase.CoordinateArg commandbase$coordinatearg3 = parseCoordinate(entity.rotationYaw, args.length > argIndex ? args[argIndex++] : "~", false);
                CommandBase.CoordinateArg commandbase$coordinatearg4 = parseCoordinate(entity.rotationPitch, args.length > argIndex ? args[argIndex] : "~", false);

                if (entity instanceof EntityPlayerMP)
                {
                    Set<S08PacketPlayerPosLook.EnumFlags> set = EnumSet.noneOf(S08PacketPlayerPosLook.EnumFlags.class);

                    if (commandbase$coordinatearg.isRelative())
                    {
                        set.add(S08PacketPlayerPosLook.EnumFlags.X);
                    }

                    if (commandbase$coordinatearg1.isRelative())
                    {
                        set.add(S08PacketPlayerPosLook.EnumFlags.Y);
                    }

                    if (commandbase$coordinatearg2.isRelative())
                    {
                        set.add(S08PacketPlayerPosLook.EnumFlags.Z);
                    }

                    if (commandbase$coordinatearg4.isRelative())
                    {
                        set.add(S08PacketPlayerPosLook.EnumFlags.X_ROT);
                    }

                    if (commandbase$coordinatearg3.isRelative())
                    {
                        set.add(S08PacketPlayerPosLook.EnumFlags.Y_ROT);
                    }

                    float amount = (float)commandbase$coordinatearg3.getAmount();

                    if (!commandbase$coordinatearg3.isRelative())
                    {
                        amount = MathHelper.wrapAngleTo180_float(amount);
                    }

                    float newPitch = (float)commandbase$coordinatearg4.getAmount();

                    if (!commandbase$coordinatearg4.isRelative())
                    {
                        newPitch = MathHelper.wrapAngleTo180_float(newPitch);
                    }

                    if (newPitch > 90.0F || newPitch < -90.0F)
                    {
                        newPitch = MathHelper.wrapAngleTo180_float(180.0F - newPitch);
                        amount = MathHelper.wrapAngleTo180_float(amount + 180.0F);
                    }

                    entity.mountEntity(null);
                    ((EntityPlayerMP)entity)
                    .playerNetServerHandler
                    .setPlayerLocation(
                        commandbase$coordinatearg.getAmount(),
                        commandbase$coordinatearg1.getAmount(),
                        commandbase$coordinatearg2.getAmount(),
                        amount,
                        newPitch,
                        set
                    );
                    entity.setRotationYawHead(amount);
                }
                else
                {
                    float yaw = (float)MathHelper.wrapAngleTo180_double(commandbase$coordinatearg3.getResult());
                    float pitch = (float)MathHelper.wrapAngleTo180_double(commandbase$coordinatearg4.getResult());

                    if (pitch > 90.0F || pitch < -90.0F)
                    {
                        pitch = MathHelper.wrapAngleTo180_float(180.0F - pitch);
                        yaw = MathHelper.wrapAngleTo180_float(yaw + 180.0F);
                    }

                    entity.setLocationAndAngles(
                        commandbase$coordinatearg.getResult(), commandbase$coordinatearg1.getResult(), commandbase$coordinatearg2.getResult(), yaw, pitch
                    );
                    entity.setRotationYawHead(yaw);
                }

                notifyOperators(
                    sender,
                    this,
                    "commands.tp.success.coordinates",
                    entity.getName(),
                    commandbase$coordinatearg.getResult(),
                    commandbase$coordinatearg1.getResult(),
                    commandbase$coordinatearg2.getResult()
                );
            }
        }
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args, BlockPos pos)
    {
        return args.length != 1 && args.length != 2 ? null : getListOfStringsMatchingLastWord(args, MinecraftServer.getServer().getAllUsernames());
    }

    @Override
    public boolean isUsernameIndex(String[] args, int index)
    {
        return index == 0;
    }
}
