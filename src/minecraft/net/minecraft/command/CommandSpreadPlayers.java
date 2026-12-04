package net.minecraft.command;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.common.collect.Sets;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.scoreboard.Team;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

public class CommandSpreadPlayers extends CommandBase
{
    @Override
    public String getCommandName()
    {
        return "spreadplayers";
    }

    @Override
    public int getRequiredPermissionLevel()
    {
        return 2;
    }

    @Override
    public String getCommandUsage(ICommandSender sender)
    {
        return "commands.spreadplayers.usage";
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) throws CommandException
    {
        if (args.length < 6)
        {
            throw new WrongUsageException("commands.spreadplayers.usage");
        }

        int argIndex = 0;
        BlockPos position = sender.getPosition();
        double centerX = parseDouble(position.getX(), args[argIndex++], true);
        double centerZ = parseDouble(position.getZ(), args[argIndex++], true);
        double spreadDistance = parseDouble(args[argIndex++], 0.0);
        double maxRange = parseDouble(args[argIndex++], spreadDistance + 1.0);
        boolean respectTeams = parseBoolean(args[argIndex++]);
        List<Entity> list = Lists.newArrayList();

        while (argIndex < args.length)
        {
            String selectorStr = args[argIndex++];

            if (PlayerSelector.hasArguments(selectorStr))
            {
                List<Entity> selectedEntities = PlayerSelector.matchEntities(sender, selectorStr, Entity.class);

                if (selectedEntities.size() == 0)
                {
                    throw new EntityNotFoundException();
                }

                list.addAll(selectedEntities);
            }
            else
            {
                EntityPlayer player = MinecraftServer.getServer().getConfigurationManager().getPlayerByUsername(selectorStr);

                if (player == null)
                {
                    throw new PlayerNotFoundException();
                }

                list.add(player);
            }
        }

        sender.setCommandStat(CommandResultStats.Type.AFFECTED_ENTITIES, list.size());

        if (list.isEmpty())
        {
            throw new EntityNotFoundException();
        }

        sender.addChatMessage(new ChatComponentTranslation("commands.spreadplayers.spreading." + (respectTeams ? "teams" : "players"), list.size(), maxRange, centerX, centerZ, spreadDistance));
        this.spread(sender, list, new CommandSpreadPlayers.Position(centerX, centerZ), spreadDistance, maxRange, list.get(0).worldObj, respectTeams);
    }

    private void spread(
        ICommandSender sender,
        List<Entity> list,
        CommandSpreadPlayers.Position pos,
        double spreadDistance,
        double maxRange,
        World worldIn,
        boolean respectTeams
    ) throws CommandException
    {
        Random random = new Random();
        double minX = pos.x - maxRange;
        double minZ = pos.z - maxRange;
        double maxX = pos.x + maxRange;
        double maxZ = pos.z + maxRange;
        CommandSpreadPlayers.Position[] acommandspreadplayers$position = this.createInitialPositions(
                random, respectTeams ? this.getNumberOfTeams(list) : list.size(), minX, minZ, maxX, maxZ
            );
        int args = this.spreadPositions(pos, spreadDistance, worldIn, random, minX, minZ, maxX, maxZ, acommandspreadplayers$position, respectTeams);
        double averageDistance = this.setPlayerPositions(list, worldIn, acommandspreadplayers$position, respectTeams);
        notifyOperators(
            sender,
            this,
            "commands.spreadplayers.success." + (respectTeams ? "teams" : "players"),
            acommandspreadplayers$position.length,
            pos.x,
            pos.z
        );

        if (acommandspreadplayers$position.length > 1)
        {
            sender.addChatMessage(
                new ChatComponentTranslation("commands.spreadplayers.info." + (respectTeams ? "teams" : "players"), String.format("%.2f", averageDistance), args)
            );
        }
    }

    private int getNumberOfTeams(List<Entity> list)
    {
        Set<Team> set = Sets.newHashSet();

        for (Entity entity : list)
        {
            if (entity instanceof EntityPlayer)
            {
                set.add(((EntityPlayer)entity).getTeam());
            }
            else
            {
                set.add(null);
            }
        }

        return set.size();
    }

    private int spreadPositions(
        CommandSpreadPlayers.Position position,
        double spreadDistance,
        World worldIn,
        Random random,
        double minX,
        double minZ,
        double maxX,
        double maxZ,
        CommandSpreadPlayers.Position[] positions,
        boolean respectTeams
    ) throws CommandException
    {
        boolean positionsChanged = true;
        double minDistance = Float.MAX_VALUE;
        int iteration;

        for (iteration = 0; iteration < 10000 && positionsChanged; iteration++)
        {
            positionsChanged = false;
            minDistance = Float.MAX_VALUE;

            for (int index = 0; index < positions.length; index++)
            {
                CommandSpreadPlayers.Position commandspreadplayers$position = positions[index];
                int tooCloseCount = 0;
                CommandSpreadPlayers.Position commandspreadplayers$position1 = new CommandSpreadPlayers.Position();

                for (int otherIndex = 0; otherIndex < positions.length; otherIndex++)
                {
                    if (index != otherIndex)
                    {
                        CommandSpreadPlayers.Position commandspreadplayers$position2 = positions[otherIndex];
                        double distance = commandspreadplayers$position.dist(commandspreadplayers$position2);
                        minDistance = Math.min(distance, minDistance);

                        if (distance < spreadDistance)
                        {
                            tooCloseCount++;
                            commandspreadplayers$position1.x = commandspreadplayers$position1.x
                                + (commandspreadplayers$position2.x - commandspreadplayers$position.x);
                            commandspreadplayers$position1.z = commandspreadplayers$position1.z
                                + (commandspreadplayers$position2.z - commandspreadplayers$position.z);
                        }
                    }
                }

                if (tooCloseCount > 0)
                {
                    commandspreadplayers$position1.x /= tooCloseCount;
                    commandspreadplayers$position1.z /= tooCloseCount;
                    double length = commandspreadplayers$position1.getLength();

                    if (length > 0.0)
                    {
                        commandspreadplayers$position1.normalize();
                        commandspreadplayers$position.moveAway(commandspreadplayers$position1);
                    }
                    else
                    {
                        commandspreadplayers$position.randomize(random, minX, minZ, maxX, maxZ);
                    }

                    positionsChanged = true;
                }

                if (commandspreadplayers$position.clamp(minX, minZ, maxX, maxZ))
                {
                    positionsChanged = true;
                }
            }

            if (!positionsChanged)
            {
                for (CommandSpreadPlayers.Position commandspreadplayers$position3 : positions)
                {
                    if (!commandspreadplayers$position3.isSafe(worldIn))
                    {
                        commandspreadplayers$position3.randomize(random, minX, minZ, maxX, maxZ);
                        positionsChanged = true;
                    }
                }
            }
        }

        if (iteration >= 10000)
        {
            throw new CommandException(
                "commands.spreadplayers.failure." + (respectTeams ? "teams" : "players"),
                positions.length,
                position.x,
                position.z,
                String.format("%.2f", minDistance)
            );
        }
        else
        {
            return iteration;
        }
    }

    private double setPlayerPositions(List<Entity> list, World worldIn, CommandSpreadPlayers.Position[] positions, boolean respectTeams)
    {
        double distanceSum = 0.0;
        int nextPositionIndex = 0;
        Map<Team, CommandSpreadPlayers.Position> map = Maps.newHashMap();

        for (int index = 0; index < list.size(); index++)
        {
            Entity entity = list.get(index);
            CommandSpreadPlayers.Position commandspreadplayers$position;

            if (respectTeams)
            {
                Team team = entity instanceof EntityPlayer ? ((EntityPlayer)entity).getTeam() : null;

                if (!map.containsKey(team))
                {
                    map.put(team, positions[nextPositionIndex++]);
                }

                commandspreadplayers$position = map.get(team);
            }
            else
            {
                commandspreadplayers$position = positions[nextPositionIndex++];
            }

            entity.setPositionAndUpdate(
                MathHelper.floor_double(commandspreadplayers$position.x) + 0.5F,
                commandspreadplayers$position.getSpawnY(worldIn),
                MathHelper.floor_double(commandspreadplayers$position.z) + 0.5
            );
            double nearestDistance = Double.MAX_VALUE;

            for (int otherIndex = 0; otherIndex < positions.length; otherIndex++)
            {
                if (commandspreadplayers$position != positions[otherIndex])
                {
                    double distance = commandspreadplayers$position.dist(positions[otherIndex]);
                    nearestDistance = Math.min(distance, nearestDistance);
                }
            }

            distanceSum += nearestDistance;
        }

        return distanceSum / list.size();
    }

    private CommandSpreadPlayers.Position[] createInitialPositions(
        Random random, int positionCount, double minX, double minZ, double maxX, double maxZ
    )
    {
        CommandSpreadPlayers.Position[] acommandspreadplayers$position = new CommandSpreadPlayers.Position[positionCount];

        for (int index = 0; index < acommandspreadplayers$position.length; index++)
        {
            CommandSpreadPlayers.Position commandspreadplayers$position = new CommandSpreadPlayers.Position();
            commandspreadplayers$position.randomize(random, minX, minZ, maxX, maxZ);
            acommandspreadplayers$position[index] = commandspreadplayers$position;
        }

        return acommandspreadplayers$position;
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args, BlockPos pos)
    {
        return args.length >= 1 && args.length <= 2 ? getTabCompletionCoordinateXZ(args, 0, pos) : null;
    }

    static class Position
    {
        double x;
        double z;

        Position()
        {
        }

        Position(double xIn, double zIn)
        {
            this.x = xIn;
            this.z = zIn;
        }

        double dist(CommandSpreadPlayers.Position pos)
        {
            double deltaX = this.x - pos.x;
            double deltaZ = this.z - pos.z;
            return Math.sqrt(deltaX * deltaX + deltaZ * deltaZ);
        }

        void normalize()
        {
            double length = this.getLength();
            this.x /= length;
            this.z /= length;
        }

        float getLength()
        {
            return MathHelper.sqrt_double(this.x * this.x + this.z * this.z);
        }

        public void moveAway(CommandSpreadPlayers.Position pos)
        {
            this.x = this.x - pos.x;
            this.z = this.z - pos.z;
        }

        public boolean clamp(double x, double z, double maxX, double maxZ)
        {
            boolean wasClamped = false;

            if (this.x < x)
            {
                this.x = x;
                wasClamped = true;
            }
            else if (this.x > maxX)
            {
                this.x = maxX;
                wasClamped = true;
            }

            if (this.z < z)
            {
                this.z = z;
                wasClamped = true;
            }
            else if (this.z > maxZ)
            {
                this.z = maxZ;
                wasClamped = true;
            }

            return wasClamped;
        }

        public int getSpawnY(World worldIn)
        {
            BlockPos blockPos = new BlockPos(this.x, 256.0, this.z);

            while (blockPos.getY() > 0)
            {
                blockPos = blockPos.down();

                if (worldIn.getBlockState(blockPos).getBlock().getMaterial() != Material.air)
                {
                    return blockPos.getY() + 1;
                }
            }

            return 257;
        }

        public boolean isSafe(World worldIn)
        {
            BlockPos blockPos = new BlockPos(this.x, 256.0, this.z);

            while (blockPos.getY() > 0)
            {
                blockPos = blockPos.down();
                Material material = worldIn.getBlockState(blockPos).getBlock().getMaterial();

                if (material != Material.air)
                {
                    return !material.isLiquid() && material != Material.fire;
                }
            }

            return false;
        }

        public void randomize(Random rand, double minX, double minZ, double maxX, double maxZ)
        {
            this.x = MathHelper.getRandomDoubleInRange(rand, minX, maxX);
            this.z = MathHelper.getRandomDoubleInRange(rand, minZ, maxZ);
        }
    }
}
