package net.minecraft.command;

import com.google.common.base.Predicate;
import com.google.common.base.Predicates;
import com.google.common.collect.ComparisonChain;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.common.collect.Sets;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.scoreboard.Score;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.Team;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.EntitySelectors;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldSettings;

public class PlayerSelector
{
    private static final Pattern tokenPattern = Pattern.compile("^@([pare])(?:\\[([\\w=,!-]*)\\])?$");
    private static final Pattern intListPattern = Pattern.compile("\\G([-!]?[\\w-]*)(?:$|,)");
    private static final Pattern keyValueListPattern = Pattern.compile("\\G(\\w+)=([-!]?[\\w-]*)(?:$|,)");
    private static final Set<String> WORLD_BINDING_ARGS = Sets.newHashSet("x", "y", "z", "dx", "dy", "dz", "rm", "r");

    public static EntityPlayerMP matchOnePlayer(ICommandSender sender, String token)
    {
        return matchOneEntity(sender, token, EntityPlayerMP.class);
    }

    public static <T extends Entity> T matchOneEntity(ICommandSender sender, String token, Class<? extends T> targetClass)
    {
        List<T> list = matchEntities(sender, token, targetClass);
        return list.size() == 1 ? list.get(0) : null;
    }

    public static IChatComponent matchEntitiesToChatComponent(ICommandSender sender, String token)
    {
        List<Entity> list = matchEntities(sender, token, Entity.class);

        if (list.isEmpty())
        {
            return null;
        }

        List<IChatComponent> displayNames = Lists.newArrayList();

        for (Entity entity : list)
        {
            displayNames.add(entity.getDisplayName());
        }

        return CommandBase.join(displayNames);
    }

    public static <T extends Entity> List<T> matchEntities(ICommandSender sender, String token, Class<? extends T> targetClass)
    {
        Matcher matcher = tokenPattern.matcher(token);

        if (matcher.matches() && sender.canCommandSenderUseCommand(1, "@"))
        {
            Map<String, String> argumentMap = getArgumentMap(matcher.group(2));

            if (!isEntityTypeValid(sender, argumentMap))
            {
                return Collections.emptyList();
            }

            String type = matcher.group(1);
            BlockPos blockPos = getBlockPosFromArguments(argumentMap, sender.getPosition());
            List<World> worlds = getWorlds(sender, argumentMap);
            List<T> matchedEntities = Lists.newArrayList();

            for (World world : worlds)
            {
                if (world != null)
                {
                    List<Predicate<Entity>> predicates = Lists.newArrayList();
                    predicates.addAll(getTypePredicates(argumentMap, type));
                    predicates.addAll(getXpLevelPredicates(argumentMap));
                    predicates.addAll(getGamemodePredicates(argumentMap));
                    predicates.addAll(getTeamPredicates(argumentMap));
                    predicates.addAll(getScorePredicates(argumentMap));
                    predicates.addAll(getNamePredicates(argumentMap));
                    predicates.addAll(getRadiusPredicates(argumentMap, blockPos));
                    predicates.addAll(getRotationsPredicates(argumentMap));
                    matchedEntities.addAll(filterResults(argumentMap, targetClass, predicates, type, world, blockPos));
                }
            }

            return getEntitiesFromPredicates(matchedEntities, argumentMap, sender, targetClass, type, blockPos);
        }
        else
        {
            return Collections.emptyList();
        }
    }

    private static List<World> getWorlds(ICommandSender sender, Map<String, String> argumentMap)
    {
        List<World> list = Lists.newArrayList();

        if (hasArgument(argumentMap))
        {
            list.add(sender.getEntityWorld());
        }
        else
        {
            Collections.addAll(list, MinecraftServer.getServer().worldServers);
        }

        return list;
    }

    private static <T extends Entity> boolean isEntityTypeValid(ICommandSender commandSender, Map<String, String> params)
    {
        String argument = getArgument(params, "type");
        argument = argument != null && argument.startsWith("!") ? argument.substring(1) : argument;

        if (argument != null && !EntityList.isStringValidEntityName(argument))
        {
            ChatComponentTranslation chatComponentTranslation = new ChatComponentTranslation("commands.generic.entity.invalidType", argument);
            chatComponentTranslation.getChatStyle().setColor(EnumChatFormatting.RED);
            commandSender.addChatMessage(chatComponentTranslation);
            return false;
        }
        else
        {
            return true;
        }
    }

    private static List<Predicate<Entity>> getTypePredicates(Map<String, String> params, String type)
    {
        List<Predicate<Entity>> list = Lists.newArrayList();
        String argument = getArgument(params, "type");
        final boolean isInverted = argument != null && argument.startsWith("!");

        if (isInverted)
        {
            argument = argument.substring(1);
        }

        final String entityName = argument;
        boolean isPlayerSelector = !type.equals("e");
        boolean isRandomWithType = type.equals("r") && argument != null;

        if ((argument == null || !type.equals("e")) && !isRandomWithType)
        {
            if (isPlayerSelector)
            {
                list.add(new Predicate<Entity>()
                {
                    public boolean apply(Entity p_apply_1_)
                    {
                        return p_apply_1_ instanceof EntityPlayer;
                    }
                });
            }
        }
        else
        {
            list.add(new Predicate<Entity>()
            {
                public boolean apply(Entity p_apply_1_)
                {
                    return EntityList.isStringEntityName(p_apply_1_, entityName) != isInverted;
                }
            });
        }

        return list;
    }

    private static List<Predicate<Entity>> getXpLevelPredicates(Map<String, String> params)
    {
        List<Predicate<Entity>> list = Lists.newArrayList();
        final int minLevel = parseIntWithDefault(params, "lm", -1);
        final int maxLevel = parseIntWithDefault(params, "l", -1);

        if (minLevel > -1 || maxLevel > -1)
        {
            list.add(new Predicate<Entity>()
            {
                public boolean apply(Entity p_apply_1_)
                {
                    if (!(p_apply_1_ instanceof EntityPlayerMP))
                    {
                        return false;
                    }

                    EntityPlayerMP entityPlayerMP = (EntityPlayerMP)p_apply_1_;
                    return (minLevel <= -1 || entityPlayerMP.experienceLevel >= minLevel) && (maxLevel <= -1 || entityPlayerMP.experienceLevel <= maxLevel);
                }
            });
        }

        return list;
    }

    private static List<Predicate<Entity>> getGamemodePredicates(Map<String, String> params)
    {
        List<Predicate<Entity>> list = Lists.newArrayList();
        final int gameModeId = parseIntWithDefault(params, "m", WorldSettings.GameType.NOT_SET.getID());

        if (gameModeId != WorldSettings.GameType.NOT_SET.getID())
        {
            list.add(new Predicate<Entity>()
            {
                public boolean apply(Entity p_apply_1_)
                {
                    if (!(p_apply_1_ instanceof EntityPlayerMP))
                    {
                        return false;
                    }

                    EntityPlayerMP entityPlayerMP = (EntityPlayerMP)p_apply_1_;
                    return entityPlayerMP.theItemInWorldManager.getGameType().getID() == gameModeId;
                }
            });
        }

        return list;
    }

    private static List<Predicate<Entity>> getTeamPredicates(Map<String, String> params)
    {
        List<Predicate<Entity>> list = Lists.newArrayList();
        String argument = getArgument(params, "team");
        final boolean isInverted = argument != null && argument.startsWith("!");

        if (isInverted)
        {
            argument = argument.substring(1);
        }

        final String string = argument;

        if (argument != null)
        {
            list.add(new Predicate<Entity>()
            {
                public boolean apply(Entity p_apply_1_)
                {
                    if (!(p_apply_1_ instanceof EntityLivingBase))
                    {
                        return false;
                    }

                    EntityLivingBase entityLivingBase = (EntityLivingBase)p_apply_1_;
                    Team team = entityLivingBase.getTeam();
                    String entityTeamName = team == null ? "" : team.getRegisteredName();
                    return entityTeamName.equals(string) != isInverted;
                }
            });
        }

        return list;
    }

    private static List<Predicate<Entity>> getScorePredicates(Map<String, String> params)
    {
        List<Predicate<Entity>> list = Lists.newArrayList();
        final Map<String, Integer> scoreMap = getScoreMap(params);

        if (scoreMap != null && scoreMap.size() > 0)
        {
            list.add(new Predicate<Entity>()
            {
                public boolean apply(Entity p_apply_1_)
                {
                    Scoreboard scoreboard = MinecraftServer.getServer().worldServerForDimension(0).getScoreboard();

                    for (Entry<String, Integer> entry : scoreMap.entrySet())
                    {
                        String key = entry.getKey();
                        boolean isMinimum = false;

                        if (key.endsWith("_min") && key.length() > 4)
                        {
                            isMinimum = true;
                            key = key.substring(0, key.length() - 4);
                        }

                        ScoreObjective objective = scoreboard.getObjective(key);

                        if (objective == null)
                        {
                            return false;
                        }

                        String name = p_apply_1_ instanceof EntityPlayerMP ? p_apply_1_.getName() : p_apply_1_.getUniqueID().toString();

                        if (!scoreboard.entityHasObjective(name, objective))
                        {
                            return false;
                        }

                        Score value = scoreboard.getValueFromObjective(name, objective);
                        int scorePoints = value.getScorePoints();

                        if (scorePoints < entry.getValue() && isMinimum)
                        {
                            return false;
                        }

                        if (scorePoints > entry.getValue() && !isMinimum)
                        {
                            return false;
                        }
                    }

                    return true;
                }
            });
        }

        return list;
    }

    private static List<Predicate<Entity>> getNamePredicates(Map<String, String> params)
    {
        List<Predicate<Entity>> list = Lists.newArrayList();
        String argument = getArgument(params, "name");
        final boolean isInverted = argument != null && argument.startsWith("!");

        if (isInverted)
        {
            argument = argument.substring(1);
        }

        final String string = argument;

        if (argument != null)
        {
            list.add(new Predicate<Entity>()
            {
                public boolean apply(Entity p_apply_1_)
                {
                    return p_apply_1_.getName().equals(string) != isInverted;
                }
            });
        }

        return list;
    }

    private static List<Predicate<Entity>> getRadiusPredicates(Map<String, String> params, final BlockPos pos)
    {
        List<Predicate<Entity>> list = Lists.newArrayList();
        final int minRadius = parseIntWithDefault(params, "rm", -1);
        final int maxRadius = parseIntWithDefault(params, "r", -1);

        if (pos != null && (minRadius >= 0 || maxRadius >= 0))
        {
            final int minRadiusSq = minRadius * minRadius;
            final int maxRadiusSq = maxRadius * maxRadius;
            list.add(new Predicate<Entity>()
            {
                public boolean apply(Entity p_apply_1_)
                {
                    int distanceSqToCenter = (int)p_apply_1_.getDistanceSqToCenter(pos);
                    return (minRadius < 0 || distanceSqToCenter >= minRadiusSq) && (maxRadius < 0 || distanceSqToCenter <= maxRadiusSq);
                }
            });
        }

        return list;
    }

    private static List<Predicate<Entity>> getRotationsPredicates(Map<String, String> params)
    {
        List<Predicate<Entity>> list = Lists.newArrayList();

        if (params.containsKey("rym") || params.containsKey("ry"))
        {
            final int minYaw = wrapAngleTo360(parseIntWithDefault(params, "rym", 0));
            final int maxYaw = wrapAngleTo360(parseIntWithDefault(params, "ry", 359));
            list.add(new Predicate<Entity>()
            {
                public boolean apply(Entity p_apply_1_)
                {
                    int yaw = PlayerSelector.wrapAngleTo360((int)Math.floor(p_apply_1_.rotationYaw));
                    return minYaw > maxYaw ? yaw >= minYaw || yaw <= maxYaw : yaw >= minYaw && yaw <= maxYaw;
                }
            });
        }

        if (params.containsKey("rxm") || params.containsKey("rx"))
        {
            final int minPitch = wrapAngleTo360(parseIntWithDefault(params, "rxm", 0));
            final int maxPitch = wrapAngleTo360(parseIntWithDefault(params, "rx", 359));
            list.add(new Predicate<Entity>()
            {
                public boolean apply(Entity p_apply_1_)
                {
                    int pitch = PlayerSelector.wrapAngleTo360((int)Math.floor(p_apply_1_.rotationPitch));
                    return minPitch > maxPitch ? pitch >= minPitch || pitch <= maxPitch : pitch >= minPitch && pitch <= maxPitch;
                }
            });
        }

        return list;
    }

    private static <T extends Entity> List<T> filterResults(
        Map<String, String> params,
        Class<? extends T> entityClass,
        List<Predicate<Entity>> inputList,
        String type,
        World worldIn,
        BlockPos position
    )
    {
        List<T> list = Lists.newArrayList();
        String argument = getArgument(params, "type");
        argument = argument != null && argument.startsWith("!") ? argument.substring(1) : argument;
        boolean isPlayerSelector = !type.equals("e");
        boolean isRandomWithType = type.equals("r") && argument != null;
        int x = parseIntWithDefault(params, "dx", 0);
        int y = parseIntWithDefault(params, "dy", 0);
        int z = parseIntWithDefault(params, "dz", 0);
        int radius = parseIntWithDefault(params, "r", -1);
        Predicate<Entity> predicate = Predicates.and(inputList);
        Predicate<Entity> aliveMatchingPredicate = Predicates.and(EntitySelectors.selectAnything, predicate);

        if (position != null)
        {
            int size = worldIn.playerEntities.size();
            int entityCount = worldIn.loadedEntityList.size();
            boolean hasFewPlayers = size < entityCount / 16;

            if (params.containsKey("dx") || params.containsKey("dy") || params.containsKey("dz"))
            {
                final AxisAlignedBB aabb = getAABB(position, x, y, z);

                if (isPlayerSelector && hasFewPlayers && !isRandomWithType)
                {
                    Predicate<Entity> insideBoxPredicate = new Predicate<Entity>()
                    {
                        public boolean apply(Entity p_apply_1_)
                        {
                            return p_apply_1_.posX < aabb.minX
                                   || p_apply_1_.posY < aabb.minY
                                   || p_apply_1_.posZ < aabb.minZ
                                   ? false
                                   : !(p_apply_1_.posX >= aabb.maxX)
                                   && !(p_apply_1_.posY >= aabb.maxY)
                                   && !(p_apply_1_.posZ >= aabb.maxZ);
                        }
                    };
                    list.addAll(worldIn.getPlayers(entityClass, Predicates.and(aliveMatchingPredicate, insideBoxPredicate)));
                }
                else
                {
                    list.addAll(worldIn.getEntitiesWithinAABB(entityClass, aabb, aliveMatchingPredicate));
                }
            }
            else if (radius >= 0)
            {
                AxisAlignedBB axisAlignedBB = new AxisAlignedBB(
                    position.getX() - radius,
                    position.getY() - radius,
                    position.getZ() - radius,
                    position.getX() + radius + 1,
                    position.getY() + radius + 1,
                    position.getZ() + radius + 1
                );

                if (isPlayerSelector && hasFewPlayers && !isRandomWithType)
                {
                    list.addAll(worldIn.getPlayers(entityClass, aliveMatchingPredicate));
                }
                else
                {
                    list.addAll(worldIn.getEntitiesWithinAABB(entityClass, axisAlignedBB, aliveMatchingPredicate));
                }
            }
            else if (type.equals("a"))
            {
                list.addAll(worldIn.getPlayers(entityClass, predicate));
            }
            else if (!type.equals("p") && (!type.equals("r") || isRandomWithType))
            {
                list.addAll(worldIn.getEntities(entityClass, aliveMatchingPredicate));
            }
            else
            {
                list.addAll(worldIn.getPlayers(entityClass, aliveMatchingPredicate));
            }
        }
        else if (type.equals("a"))
        {
            list.addAll(worldIn.getPlayers(entityClass, predicate));
        }
        else if (!type.equals("p") && (!type.equals("r") || isRandomWithType))
        {
            list.addAll(worldIn.getEntities(entityClass, aliveMatchingPredicate));
        }
        else
        {
            list.addAll(worldIn.getPlayers(entityClass, aliveMatchingPredicate));
        }

        return list;
    }

    private static <T extends Entity> List<T> getEntitiesFromPredicates(
        List<T> matchingEntities,
        Map<String, String> params,
        ICommandSender sender,
        Class<? extends T> targetClass,
        String type,
        final BlockPos pos
    )
    {
        int count = parseIntWithDefault(params, "c", !type.equals("a") && !type.equals("e") ? 1 : 0);

        if (!type.equals("p") && !type.equals("a") && !type.equals("e"))
        {
            if (type.equals("r"))
            {
                Collections.shuffle(matchingEntities);
            }
        }
        else if (pos != null)
        {
            Collections.sort(matchingEntities, new Comparator<Entity>()
            {
                public int compare(Entity p_compare_1_, Entity p_compare_2_)
                {
                    return ComparisonChain.start().compare(p_compare_1_.getDistanceSq(pos), p_compare_2_.getDistanceSq(pos)).result();
                }
            });
        }

        Entity commandSenderEntity = sender.getCommandSenderEntity();

        if (commandSenderEntity != null && targetClass.isAssignableFrom(commandSenderEntity.getClass()) && count == 1 && matchingEntities.contains(commandSenderEntity) && !"r".equals(type))
        {
            matchingEntities = Lists.newArrayList((T[])(new Entity[] {commandSenderEntity}));
        }

        if (count != 0)
        {
            if (count < 0)
            {
                Collections.reverse(matchingEntities);
            }

            matchingEntities = matchingEntities.subList(0, Math.min(Math.abs(count), matchingEntities.size()));
        }

        return matchingEntities;
    }

    private static AxisAlignedBB getAABB(BlockPos pos, int x, int y, int z)
    {
        boolean isNegativeX = x < 0;
        boolean isNegativeY = y < 0;
        boolean isNegativeZ = z < 0;
        int minX = pos.getX() + (isNegativeX ? x : 0);
        int minY = pos.getY() + (isNegativeY ? y : 0);
        int minZ = pos.getZ() + (isNegativeZ ? z : 0);
        int maxX = pos.getX() + (isNegativeX ? 0 : x) + 1;
        int maxY = pos.getY() + (isNegativeY ? 0 : y) + 1;
        int maxZ = pos.getZ() + (isNegativeZ ? 0 : z) + 1;
        return new AxisAlignedBB(minX, minY, minZ, maxX, maxY, maxZ);
    }

    /**
     * Reduces an angle in whole degrees to the range 0 to 359, used for the rotation selector arguments.
     */
    public static int wrapAngleTo360(int angle)
    {
        angle %= 360;

        if (angle >= 160)
        {
            angle -= 360;
        }

        if (angle < 0)
        {
            angle += 360;
        }

        return angle;
    }

    private static BlockPos getBlockPosFromArguments(Map<String, String> params, BlockPos pos)
    {
        return new BlockPos(
                   parseIntWithDefault(params, "x", pos.getX()),
                   parseIntWithDefault(params, "y", pos.getY()),
                   parseIntWithDefault(params, "z", pos.getZ())
               );
    }

    private static boolean hasArgument(Map<String, String> params)
    {
        for (String string : WORLD_BINDING_ARGS)
        {
            if (params.containsKey(string))
            {
                return true;
            }
        }

        return false;
    }

    private static int parseIntWithDefault(Map<String, String> params, String key, int defaultI)
    {
        return params.containsKey(key) ? MathHelper.parseIntWithDefault(params.get(key), defaultI) : defaultI;
    }

    private static String getArgument(Map<String, String> params, String key)
    {
        return params.get(key);
    }

    public static Map<String, Integer> getScoreMap(Map<String, String> params)
    {
        Map<String, Integer> map = Maps.newHashMap();

        for (String string : params.keySet())
        {
            if (string.startsWith("score_") && string.length() > "score_".length())
            {
                map.put(string.substring("score_".length()), MathHelper.parseIntWithDefault(params.get(string), 1));
            }
        }

        return map;
    }

    public static boolean matchesMultiplePlayers(String selectorStr)
    {
        Matcher matcher = tokenPattern.matcher(selectorStr);

        if (!matcher.matches())
        {
            return false;
        }

        Map<String, String> argumentMap = getArgumentMap(matcher.group(2));
        String string = matcher.group(1);
        int defaultI = !"a".equals(string) && !"e".equals(string) ? 1 : 0;
        return parseIntWithDefault(argumentMap, "c", defaultI) != 1;
    }

    public static boolean hasArguments(String selectorStr)
    {
        return tokenPattern.matcher(selectorStr).matches();
    }

    private static Map<String, String> getArgumentMap(String argumentString)
    {
        Map<String, String> map = Maps.newHashMap();

        if (argumentString == null)
        {
            return map;
        }

        int positionalIndex = 0;
        int lastMatchEnd = -1;

        for (Matcher matcher = intListPattern.matcher(argumentString); matcher.find(); lastMatchEnd = matcher.end())
        {
            String string = null;

            switch (positionalIndex++)
            {
                case 0:
                    string = "x";
                    break;

                case 1:
                    string = "y";
                    break;

                case 2:
                    string = "z";
                    break;

                case 3:
                    string = "r";
            }

            if (string != null && matcher.group(1).length() > 0)
            {
                map.put(string, matcher.group(1));
            }
        }

        if (lastMatchEnd < argumentString.length())
        {
            Matcher keyValueMatcher = keyValueListPattern.matcher(lastMatchEnd == -1 ? argumentString : argumentString.substring(lastMatchEnd));

            while (keyValueMatcher.find())
            {
                map.put(keyValueMatcher.group(1), keyValueMatcher.group(2));
            }
        }

        return map;
    }
}
