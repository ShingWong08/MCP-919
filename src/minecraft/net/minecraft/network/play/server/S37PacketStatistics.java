package net.minecraft.network.play.server;

import com.google.common.collect.Maps;
import java.io.IOException;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.network.Packet;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.INetHandlerPlayClient;
import net.minecraft.stats.StatBase;
import net.minecraft.stats.StatList;

public class S37PacketStatistics implements Packet<INetHandlerPlayClient>
{
    private Map<StatBase, Integer> statisticMap;

    public S37PacketStatistics()
    {
    }

    public S37PacketStatistics(Map<StatBase, Integer> map)
    {
        this.statisticMap = map;
    }

    public void processPacket(INetHandlerPlayClient handler)
    {
        handler.handleStatistics(this);
    }

    @Override
    public void readPacketData(PacketBuffer buf) throws IOException
    {
        int statCount = buf.readVarIntFromBuffer();
        this.statisticMap = Maps.newHashMap();

        for (int index = 0; index < statCount; index++)
        {
            StatBase oneShotStat = StatList.getOneShotStat(buf.readStringFromBuffer(32767));
            int statValue = buf.readVarIntFromBuffer();

            if (oneShotStat != null)
            {
                this.statisticMap.put(oneShotStat, statValue);
            }
        }
    }

    @Override
    public void writePacketData(PacketBuffer buf) throws IOException
    {
        buf.writeVarIntToBuffer(this.statisticMap.size());

        for (Entry<StatBase, Integer> entry : this.statisticMap.entrySet())
        {
            buf.writeString(entry.getKey().statId);
            buf.writeVarIntToBuffer(entry.getValue());
        }
    }

    public Map<StatBase, Integer> getStatisticMap()
    {
        return this.statisticMap;
    }
}
