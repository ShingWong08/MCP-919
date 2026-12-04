package net.minecraft.network.play.server;

import java.io.IOException;
import java.util.List;
import net.minecraft.network.Packet;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.INetHandlerPlayClient;
import net.minecraft.world.chunk.Chunk;

public class S26PacketMapChunkBulk implements Packet<INetHandlerPlayClient>
{
    private int[] xPositions;
    private int[] zPositions;
    private S21PacketChunkData.Extracted[] chunksData;
    private boolean isOverworld;

    public S26PacketMapChunkBulk()
    {
    }

    public S26PacketMapChunkBulk(List<Chunk> chunks)
    {
        int size = chunks.size();
        this.xPositions = new int[size];
        this.zPositions = new int[size];
        this.chunksData = new S21PacketChunkData.Extracted[size];
        this.isOverworld = !chunks.get(0).getWorld().provider.getHasNoSky();

        for (int index = 0; index < size; index++)
        {
            Chunk chunk = chunks.get(index);
            S21PacketChunkData.Extracted s21packetchunkdata$extracted = S21PacketChunkData.getExtractedData(chunk, true, this.isOverworld, 65535);
            this.xPositions[index] = chunk.xPosition;
            this.zPositions[index] = chunk.zPosition;
            this.chunksData[index] = s21packetchunkdata$extracted;
        }
    }

    @Override
    public void readPacketData(PacketBuffer buf) throws IOException
    {
        this.isOverworld = buf.readBoolean();
        int chunkCount = buf.readVarIntFromBuffer();
        this.xPositions = new int[chunkCount];
        this.zPositions = new int[chunkCount];
        this.chunksData = new S21PacketChunkData.Extracted[chunkCount];

        for (int index = 0; index < chunkCount; index++)
        {
            this.xPositions[index] = buf.readInt();
            this.zPositions[index] = buf.readInt();
            this.chunksData[index] = new S21PacketChunkData.Extracted();
            this.chunksData[index].dataSize = buf.readShort() & 65535;
            this.chunksData[index].data = new byte[S21PacketChunkData.calculateDataSize(
                    Integer.bitCount(this.chunksData[index].dataSize), this.isOverworld, true
                )];
        }

        for (int chunkIndex = 0; chunkIndex < chunkCount; chunkIndex++)
        {
            buf.readBytes(this.chunksData[chunkIndex].data);
        }
    }

    @Override
    public void writePacketData(PacketBuffer buf) throws IOException
    {
        buf.writeBoolean(this.isOverworld);
        buf.writeVarIntToBuffer(this.chunksData.length);

        for (int index = 0; index < this.xPositions.length; index++)
        {
            buf.writeInt(this.xPositions[index]);
            buf.writeInt(this.zPositions[index]);
            buf.writeShort((short)(this.chunksData[index].dataSize & 65535));
        }

        for (int chunkIndex = 0; chunkIndex < this.xPositions.length; chunkIndex++)
        {
            buf.writeBytes(this.chunksData[chunkIndex].data);
        }
    }

    public void processPacket(INetHandlerPlayClient handler)
    {
        handler.handleMapChunkBulk(this);
    }

    public int getChunkX(int chunkIndex)
    {
        return this.xPositions[chunkIndex];
    }

    public int getChunkZ(int chunkIndex)
    {
        return this.zPositions[chunkIndex];
    }

    public int getChunkCount()
    {
        return this.xPositions.length;
    }

    public byte[] getChunkBytes(int chunkIndex)
    {
        return this.chunksData[chunkIndex].data;
    }

    public int getChunkSize(int chunkIndex)
    {
        return this.chunksData[chunkIndex].dataSize;
    }
}
