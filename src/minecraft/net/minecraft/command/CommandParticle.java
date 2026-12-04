package net.minecraft.command;

import java.util.List;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

public class CommandParticle extends CommandBase
{
    @Override
    public String getCommandName()
    {
        return "particle";
    }

    @Override
    public int getRequiredPermissionLevel()
    {
        return 2;
    }

    @Override
    public String getCommandUsage(ICommandSender sender)
    {
        return "commands.particle.usage";
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) throws CommandException
    {
        if (args.length < 8)
        {
            throw new WrongUsageException("commands.particle.usage");
        }

        boolean isKnownParticle = false;
        EnumParticleTypes particleTypes = null;

        for (EnumParticleTypes candidateType : EnumParticleTypes.values())
        {
            if (candidateType.hasArguments())
            {
                if (args[0].startsWith(candidateType.getParticleName()))
                {
                    isKnownParticle = true;
                    particleTypes = candidateType;
                    break;
                }
            }
            else if (args[0].equals(candidateType.getParticleName()))
            {
                isKnownParticle = true;
                particleTypes = candidateType;
                break;
            }
        }

        if (!isKnownParticle)
        {
            throw new CommandException("commands.particle.notFound", args[0]);
        }

        String msgParams = args[0];
        Vec3 vec3 = sender.getPositionVector();
        double xCoord = (float)parseDouble(vec3.xCoord, args[1], true);
        double yCoord = (float)parseDouble(vec3.yCoord, args[2], true);
        double zCoord = (float)parseDouble(vec3.zCoord, args[3], true);
        double xOffset = (float)parseDouble(args[4]);
        double yOffset = (float)parseDouble(args[5]);
        double zOffset = (float)parseDouble(args[6]);
        double particleSpeed = (float)parseDouble(args[7]);
        int numberOfParticles = 0;

        if (args.length > 8)
        {
            numberOfParticles = parseInt(args[8], 0);
        }

        boolean longDistance = false;

        if (args.length > 9 && "force".equals(args[9]))
        {
            longDistance = true;
        }

        World entityWorld = sender.getEntityWorld();

        if (entityWorld instanceof WorldServer)
        {
            WorldServer worldServer = (WorldServer)entityWorld;
            int[] ints = new int[particleTypes.getArgumentCount()];

            if (particleTypes.hasArguments())
            {
                String[] strings = args[0].split("_", 3);

                for (int index = 1; index < strings.length; index++)
                {
                    try
                    {
                        ints[index - 1] = Integer.parseInt(strings[index]);
                    }
                    catch (NumberFormatException numberFormatException)
                    {
                        throw new CommandException("commands.particle.notFound", args[0]);
                    }
                }
            }

            worldServer.spawnParticle(particleTypes, longDistance, xCoord, yCoord, zCoord, numberOfParticles, xOffset, yOffset, zOffset, particleSpeed, ints);
            notifyOperators(sender, this, "commands.particle.success", msgParams, Math.max(numberOfParticles, 1));
        }
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args, BlockPos pos)
    {
        if (args.length == 1)
        {
            return getListOfStringsMatchingLastWord(args, EnumParticleTypes.getParticleNames());
        }
        else if (args.length > 1 && args.length <= 4)
        {
            return getTabCompletionCoordinate(args, 1, pos);
        }
        else
        {
            return args.length == 10 ? getListOfStringsMatchingLastWord(args, "normal", "force") : null;
        }
    }
}
