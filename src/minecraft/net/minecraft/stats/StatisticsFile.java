package net.minecraft.stats;

import com.google.common.collect.Maps;
import com.google.common.collect.Sets;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.Constructor;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.play.server.S37PacketStatistics;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IJsonSerializable;
import net.minecraft.util.TupleIntJsonSerializable;
import org.apache.commons.io.FileUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class StatisticsFile extends StatFileWriter
{
    private static final Logger logger = LogManager.getLogger();
    private final MinecraftServer mcServer;
    private final File statsFile;
    private final Set<StatBase> dirty = Sets.newHashSet();
    private int lastStatRequest = -300;

    /**
     * True when an achievement was granted or taken since the last stat sync, so the stats are sent to the client right
     * away.
     */
    private boolean achievementChanged = false;

    public StatisticsFile(MinecraftServer serverIn, File statsFileIn)
    {
        this.mcServer = serverIn;
        this.statsFile = statsFileIn;
    }

    public void readStatFile()
    {
        if (this.statsFile.isFile())
        {
            try
            {
                this.statsData.clear();
                this.statsData.putAll(this.parseJson(FileUtils.readFileToString(this.statsFile)));
            }
            catch (IOException ioException)
            {
                logger.error("Couldn't read statistics file " + this.statsFile, ioException);
            }
            catch (JsonParseException jsonParseException)
            {
                logger.error("Couldn't parse statistics file " + this.statsFile, jsonParseException);
            }
        }
    }

    public void saveStatFile()
    {
        try
        {
            FileUtils.writeStringToFile(this.statsFile, dumpJson(this.statsData));
        }
        catch (IOException ioException)
        {
            logger.error("Couldn't save stats", ioException);
        }
    }

    @Override
    public void unlockAchievement(EntityPlayer playerIn, StatBase statIn, int statValue)
    {
        int previousValue = statIn.isAchievement() ? this.readStat(statIn) : 0;
        super.unlockAchievement(playerIn, statIn, statValue);
        this.dirty.add(statIn);

        if (statIn.isAchievement() && previousValue == 0 && statValue > 0)
        {
            this.achievementChanged = true;

            if (this.mcServer.isAnnouncingPlayerAchievements())
            {
                this.mcServer
                .getConfigurationManager()
                .sendChatMsg(new ChatComponentTranslation("chat.type.achievement", playerIn.getDisplayName(), statIn.createChatComponent()));
            }
        }

        if (statIn.isAchievement() && previousValue > 0 && statValue == 0)
        {
            this.achievementChanged = true;

            if (this.mcServer.isAnnouncingPlayerAchievements())
            {
                this.mcServer
                .getConfigurationManager()
                .sendChatMsg(new ChatComponentTranslation("chat.type.achievement.taken", playerIn.getDisplayName(), statIn.createChatComponent()));
            }
        }
    }

    public Set<StatBase> getDirty()
    {
        Set<StatBase> set = Sets.newHashSet(this.dirty);
        this.dirty.clear();
        this.achievementChanged = false;
        return set;
    }

    public Map<StatBase, TupleIntJsonSerializable> parseJson(String string)
    {
        JsonElement jsonElement = new JsonParser().parse(string);

        if (!jsonElement.isJsonObject())
        {
            return Maps.newHashMap();
        }

        JsonObject asJsonObject = jsonElement.getAsJsonObject();
        Map<StatBase, TupleIntJsonSerializable> map = Maps.newHashMap();

        for (Entry<String, JsonElement> entry : asJsonObject.entrySet())
        {
            StatBase oneShotStat = StatList.getOneShotStat(entry.getKey());

            if (oneShotStat != null)
            {
                TupleIntJsonSerializable tupleIntJsonSerializable = new TupleIntJsonSerializable();

                if (entry.getValue().isJsonPrimitive() && entry.getValue().getAsJsonPrimitive().isNumber())
                {
                    tupleIntJsonSerializable.setIntegerValue(entry.getValue().getAsInt());
                }
                else if (entry.getValue().isJsonObject())
                {
                    JsonObject statObject = entry.getValue().getAsJsonObject();

                    if (statObject.has("value") && statObject.get("value").isJsonPrimitive() && statObject.get("value").getAsJsonPrimitive().isNumber())
                    {
                        tupleIntJsonSerializable.setIntegerValue(statObject.getAsJsonPrimitive("value").getAsInt());
                    }

                    if (statObject.has("progress") && oneShotStat.getSerializableClazz() != null)
                    {
                        try
                        {
                            Constructor<? extends IJsonSerializable> constructor = oneShotStat.getSerializableClazz().getConstructor();
                            IJsonSerializable jsonSerializable = constructor.newInstance();
                            jsonSerializable.fromJson(statObject.get("progress"));
                            tupleIntJsonSerializable.setJsonSerializableValue(jsonSerializable);
                        }
                        catch (Throwable throwable)
                        {
                            logger.warn("Invalid statistic progress in " + this.statsFile, throwable);
                        }
                    }
                }

                map.put(oneShotStat, tupleIntJsonSerializable);
            }
            else
            {
                logger.warn("Invalid statistic in " + this.statsFile + ": Don't know what " + entry.getKey() + " is");
            }
        }

        return map;
    }

    public static String dumpJson(Map<StatBase, TupleIntJsonSerializable> map)
    {
        JsonObject jsonObject = new JsonObject();

        for (Entry<StatBase, TupleIntJsonSerializable> entry : map.entrySet())
        {
            if (entry.getValue().getJsonSerializableValue() != null)
            {
                JsonObject statObject = new JsonObject();
                statObject.addProperty("value", entry.getValue().getIntegerValue());

                try
                {
                    statObject.add("progress", entry.getValue().<IJsonSerializable>getJsonSerializableValue().getSerializableElement());
                }
                catch (Throwable throwable)
                {
                    logger.warn("Couldn't save statistic " + entry.getKey().getStatName() + ": error serializing progress", throwable);
                }

                jsonObject.add(entry.getKey().statId, statObject);
            }
            else
            {
                jsonObject.addProperty(entry.getKey().statId, entry.getValue().getIntegerValue());
            }
        }

        return jsonObject.toString();
    }

    public void markAllDirty()
    {
        for (StatBase statBase : this.statsData.keySet())
        {
            this.dirty.add(statBase);
        }
    }

    public void sendStats(EntityPlayerMP player)
    {
        int tickCounter = this.mcServer.getTickCounter();
        Map<StatBase, Integer> map = Maps.newHashMap();

        if (this.achievementChanged || tickCounter - this.lastStatRequest > 300)
        {
            this.lastStatRequest = tickCounter;

            for (StatBase statBase : this.getDirty())
            {
                map.put(statBase, this.readStat(statBase));
            }
        }

        player.playerNetServerHandler.sendPacket(new S37PacketStatistics(map));
    }

    public void sendAchievements(EntityPlayerMP player)
    {
        Map<StatBase, Integer> map = Maps.newHashMap();

        for (Achievement achievement : AchievementList.achievementList)
        {
            if (this.hasAchievementUnlocked(achievement))
            {
                map.put(achievement, this.readStat(achievement));
                this.dirty.remove(achievement);
            }
        }

        player.playerNetServerHandler.sendPacket(new S37PacketStatistics(map));
    }

    /**
     * Returns whether an achievement was granted or taken since the last stat sync, meaning the stats should be sent
     * now.
     */
    public boolean hasAchievementChanged()
    {
        return this.achievementChanged;
    }
}
