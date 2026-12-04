package net.minecraft.command.server;

import java.util.List;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.nbt.JsonToNBT;
import net.minecraft.nbt.NBTException;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.BlockPos;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

public class CommandSummon extends CommandBase
{
    @Override
    public String getCommandName()
    {
        return "summon";
    }

    @Override
    public int getRequiredPermissionLevel()
    {
        return 2;
    }

    @Override
    public String getCommandUsage(ICommandSender sender)
    {
        return "commands.summon.usage";
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) throws CommandException
    {
        if (args.length < 1)
        {
            throw new WrongUsageException("commands.summon.usage");
        }

        String value = args[0];
        BlockPos position = sender.getPosition();
        Vec3 vec3 = sender.getPositionVector();
        double xCoord = vec3.xCoord;
        double yCoord = vec3.yCoord;
        double zCoord = vec3.zCoord;

        if (args.length >= 4)
        {
            xCoord = parseDouble(xCoord, args[1], true);
            yCoord = parseDouble(yCoord, args[2], false);
            zCoord = parseDouble(zCoord, args[3], true);
            position = new BlockPos(xCoord, yCoord, zCoord);
        }

        World entityWorld = sender.getEntityWorld();

        if (!entityWorld.isBlockLoaded(position))
        {
            throw new CommandException("commands.summon.outOfWorld");
        }

        if ("LightningBolt".equals(value))
        {
            entityWorld.addWeatherEffect(new EntityLightningBolt(entityWorld, xCoord, yCoord, zCoord));
            notifyOperators(sender, this, "commands.summon.success");
        }
        else
        {
            NBTTagCompound nbtTagCompound = new NBTTagCompound();
            boolean hasCustomTag = false;

            if (args.length >= 5)
            {
                IChatComponent chatComponent = getChatComponentFromNthArg(sender, args, 4);

                try
                {
                    nbtTagCompound = JsonToNBT.getTagFromJson(chatComponent.getUnformattedText());
                    hasCustomTag = true;
                }
                catch (NBTException nbtException)
                {
                    throw new CommandException("commands.summon.tagError", nbtException.getMessage());
                }
            }

            nbtTagCompound.setString("id", value);
            Entity summonedEntity;

            try
            {
                summonedEntity = EntityList.createEntityFromNBT(nbtTagCompound, entityWorld);
            }
            catch (RuntimeException runtimeException)
            {
                throw new CommandException("commands.summon.failed");
            }

            if (summonedEntity == null)
            {
                throw new CommandException("commands.summon.failed");
            }

            summonedEntity.setLocationAndAngles(xCoord, yCoord, zCoord, summonedEntity.rotationYaw, summonedEntity.rotationPitch);

            if (!hasCustomTag && summonedEntity instanceof EntityLiving)
            {
                ((EntityLiving)summonedEntity).onInitialSpawn(entityWorld.getDifficultyForLocation(new BlockPos(summonedEntity)), null);
            }

            entityWorld.spawnEntityInWorld(summonedEntity);
            Entity entity = summonedEntity;

            for (NBTTagCompound currentEntityTag = nbtTagCompound;
                    entity != null && currentEntityTag.hasKey("Riding", 10);
                    currentEntityTag = currentEntityTag.getCompoundTag("Riding")
                )
            {
                Entity vehicle = EntityList.createEntityFromNBT(currentEntityTag.getCompoundTag("Riding"), entityWorld);

                if (vehicle != null)
                {
                    vehicle.setLocationAndAngles(xCoord, yCoord, zCoord, vehicle.rotationYaw, vehicle.rotationPitch);
                    entityWorld.spawnEntityInWorld(vehicle);
                    entity.mountEntity(vehicle);
                }

                entity = vehicle;
            }

            notifyOperators(sender, this, "commands.summon.success");
        }
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args, BlockPos pos)
    {
        if (args.length == 1)
        {
            return getListOfStringsMatchingLastWord(args, EntityList.getEntityNameList());
        }
        else
        {
            return args.length > 1 && args.length <= 4 ? getTabCompletionCoordinate(args, 1, pos) : null;
        }
    }
}
